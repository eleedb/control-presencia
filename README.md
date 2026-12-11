# Control de asistencia

Sistema de control de presencia por códigos QR, dividido en servicios.

```
 building-admin ──HTTP──► building-service (:8081) ◄──HTTP── ┐
                                                              │
 employee-admin ──HTTP──► employee-service (:8082) ◄──HTTP── tracking-service (:8080)
 employee-console ─HTTP─►        ▲                            │   ├─ ventana con QR de ENTRADA y SALIDA
                                 │                            │   └─ formulario web que abre el QR
                                 └── ActiveMQ (attendance.entries / attendance.exits) ◄┘
```

| Módulo | Qué hace |
|---|---|
| **building-service** | API REST de edificios (SQLite `buildings.db`). Le dice al tracking-service si un edificio es válido (existe y está activo). |
| **building-admin** | Aplicación Swing del administrador para crear, editar, activar/desactivar y borrar edificios. |
| **employee-service** | API REST de empleados (SQLite `employees.db`), valida id + PIN, **consume los fichajes de ActiveMQ**, guarda el historial y calcula **puntos, niveles y ranking**. |
| **employee-admin** | Aplicación Swing del administrador/jefe: alta, edición y baja de empleados, ranking y detalle de asistencia de cada uno. |
| **employee-console** | Aplicación Swing del empleado: inicia sesión con id + PIN y ve sus puntos, su nivel, sus días, sus fichajes, el ranking y las reglas de puntuación. |
| **tracking-service** | Muestra una ventana con dos QR (entrada y salida) que **cambian cada 30 s**. Al escanearlo se abre un formulario web en el móvil; el empleado pone su id y su PIN y el fichaje se publica en ActiveMQ. |
| **common** | Librería compartida: servidor y cliente REST/JSON, errores de negocio, carga de configuración, SQLite con migraciones, contrato del mensaje de ActiveMQ y utilidades de Swing. |
| **employee-client** | Librería compartida por employee-admin y employee-console: modelo, puertos, adaptador HTTP del employee-service y panel de puntuación. |

## Arquitectura

Cada módulo sigue una **arquitectura hexagonal (puertos y adaptadores)**:

- `architecture/model`: entidades y objetos de valor (records inmutables que se validan al construirse).
- `architecture/control` o `architecture/domain`: casos de uso. Solo dependen de interfaces (`ports`).
- `architecture/ports`: lo que el dominio necesita del exterior (repositorios, otros servicios, mensajería...).
- `infrastructure`: implementaciones de los puertos (SQLite, HTTP, ActiveMQ, Swing).
- `Main`: crea los objetos y los conecta (inyección de dependencias manual). No contiene lógica.

Decisiones principales:

- **Errores de negocio tipados** (`NotFoundException`, `InvalidDataException`, `ConflictException` en `common`).
  El dominio no sabe nada de HTTP: `RestServer` los traduce a 404/400/409 (en `ErrorResponses`) y `RestClient` los vuelve a convertir
  en la misma excepción en el cliente.
- **Contrato de mensajería único** (`AttendanceMessage` en `common`): el tracking-service y el employee-service
  usan la misma clase, así que un cambio en el formato no compila si no se adapta en los dos lados.
- **Reglas de puntos extensibles** (abierto/cerrado): cada regla es una clase `ScoringRule` y los días laborables
  los decide un `WorkCalendar`. Para añadir una regla o festivos no hay que tocar `ScoreCalculator`.
- **Reglas publicadas** (`GET /scoring`): la consola del empleado genera la pantalla "Cómo se puntúa" a partir de
  ellas, en vez de tener el texto copiado.
- **Tiempo inyectado** (`Clock`) en todos los casos de uso, para poder probarlos con fechas fijas.
- **Entrada, proceso y salida**: cada caso de uso primero lee lo que necesita (parámetros, reloj, repositorios y
  otros servicios), después decide sin efectos secundarios y al final escribe o publica. En el código cada fase
  está marcada con un comentario `// Input`, `// Process` y `// Output`.
- **Migraciones de esquema** versionadas (`PRAGMA user_version`): una base de datos antigua se actualiza sola al
  arrancar. Nunca se modifica una migración publicada; los cambios se añaden al final.
- **Entradas y salidas en dos streams**: el tracking-service publica las entradas en `attendance.entries` y las
  salidas en `attendance.exits`, y el employee-service las guarda en dos tablas (`entries` y `exits`). Antes de
  registrar un fichaje se comprueba que el empleado existe. Cada salida se enlaza (`entry_id`) con la última
  entrada del empleado, que tiene que estar abierta, y una asistencia se reconstruye con su entrada y su salida.
  Una salida sin entrada abierta no se guarda: ActiveMQ la reintenta (por si su entrada aún no ha llegado) y al
  final la deja en `ActiveMQ.DLQ`.
- **Logs con SLF4J** (`slf4j-simple`) en lugar de `System.out`.

Convención de idioma: el código (clases, métodos, enums) y los comentarios están en **inglés**; los textos que
ve el usuario, en **español**.

## Cómo arrancarlo

1. **ActiveMQ** (con Docker Desktop abierto): `docker compose up -d`
   (consola web en http://localhost:8161, usuario y contraseña admin/admin).
2. Abre la carpeta raíz en IntelliJ como proyecto Maven (o *Reload* en el panel Maven) y ejecuta los `Main`
   en este orden:
   1. `building-service`: crea el edificio de ejemplo **B1**.
   2. `employee-service`: crea el empleado de ejemplo **E001 / PIN 1234**.
   3. `tracking-service`: abre la ventana de los QR.
   4. `building-admin`, `employee-admin` y `employee-console` cuando los necesites.
3. Escanea un QR con el móvil (conectado **a la misma red Wi-Fi** que el ordenador) o pulsa
   *"Abrir en este equipo"* debajo del QR para probarlo en el navegador del PC.

Desde la terminal: `mvn install` en la raíz y después, por ejemplo,
`mvn -pl employee-service exec:java -Dexec.mainClass=software.ulpgc.Main`.

> Si el móvil no carga la página, seguramente es el firewall de Windows: permite Java en redes privadas
> o abre el puerto 8080. Si la IP que se detecta no es la correcta, rellena `public-url` en
> `tracking-service/configuration.json`, por ejemplo `"http://192.168.1.50:8080"`.

### Configuración

Cada módulo lee su `configuration.json`: primero en el directorio de trabajo y, si no está, en la carpeta del
módulo. Cualquier campo que falte toma su valor por defecto.

| Módulo | Opciones |
|---|---|
| building-service | `port`, `database-file` |
| employee-service | `port`, `database-file`, `broker-url`, `broker-entries-queue`, `broker-exits-queue` |
| tracking-service | `broker-url`, `broker-entries-queue`, `broker-exits-queue`, `employee-service-url`, `building-service-url`, `port`, `public-url`, `code-secret`, `code-period-seconds`, `form-minutes`, `building-id` |
| building-admin, employee-admin, employee-console | `building-service-url` / `employee-service-url` |

Las bases de datos `.db` se crean en el directorio de trabajo con el que se lanza cada servicio.

## Cómo funcionan los QR

- Cada código es `HMAC-SHA256(secreto, edificio | tipo | periodo)` reducido a 6 dígitos, al estilo de las
  apps de doble factor. Sin el secreto (`code-secret`) no se puede generar el siguiente código.
- Hay un código distinto para **entrada** y otro para **salida**, y uno distinto para cada edificio.
- El QR contiene `http://<ip>:8080/fichar?b=B1&t=IN&c=123456`. Se acepta el código del periodo actual y el del
  anterior, por si cambió justo al escanearlo.
- Al abrir el formulario con un código válido se crea una sesión de un solo uso que dura 3 minutos
  (`form-minutes`), así el empleado tiene tiempo de escribir aunque el QR ya haya cambiado. Tras 5 PIN
  incorrectos la sesión se invalida.

## Sistema de puntos

Los puntos se **recalculan siempre a partir del historial** (`ScoreCalculator`), así que si cambias las reglas
(`scoring/rules`) o los valores (`ScoringPolicy`) también se aplican al pasado. El horario laboral es de
**8:00 a 14:00, de lunes a viernes** (se puede cambiar por empleado en employee-admin). Se cuenta desde la
fecha de alta del empleado.

El tiempo se puntúa **por minutos, de forma proporcional**. Una hora de retraso resta lo mismo que suma una hora
fuera del horario.

| Situación | Puntos | Regla |
|---|---|---|
| Entrada puntual (hasta 5 min tarde) | +10 | `PunctualityRule` |
| Retraso (más de 5 min) | −10 por hora (contando desde las 8:00) | `PunctualityRule` |
| Salida a las 14:00 o más tarde | +5 | `ExitRule` |
| Salida anticipada | −10 por hora | `ExitRule` |
| No fichar la salida | −3 | `ExitRule` |
| **Horas extra** en día laborable (entrar antes de las 8:00 o salir después de las 14:00) | +10 por hora | `OvertimeRule` |
| **Jornada extraordinaria** (trabajar en día no laborable) | +20 por hora | `ExtraordinaryShiftRule` |
| Falta (día laborable sin entrada) | −20 | `AbsenceRule` |
| Cada 5 días puntuales seguidos (racha) | +20 | `StreakBonusRule` |

Ejemplo: entrar a las 9:00 y salir a las 15:00 da −10 (1 h de retraso) + 10 (1 h extra) + 5 (salida a su hora) = **+5**.
Una jornada extraordinaria sin fichaje de salida no puntúa, y los días no laborables nunca cuentan como falta ni
rompen la racha.

La puntuación nunca baja de 0. Niveles: **Bronce** (0) → **Plata** (100) → **Oro** (250) → **Platino** (500) → **Diamante** (1000).

## API REST

**building-service** `:8081`: `GET/POST /buildings`, `GET/PUT/DELETE /buildings/{id}`, `GET /buildings/{id}/validate`

**employee-service** `:8082`: `GET/POST /employees`, `GET/PUT/DELETE /employees/{id}`,
`POST /employees/{id}/authenticate` (`{"pin": "1234"}`), `GET /employees/{id}/attendance`,
`GET /employees/{id}/score`, `GET /ranking`, `GET /scoring`

Los errores se responden como `{"error": "mensaje"}` con 400 (datos no válidos), 404 (no existe),
409 (conflicto, p. ej. id repetido) o 500 (error inesperado, que se registra en el log).

## Tests

`mvn test` desde la raíz ejecuta los 83 tests:

| Módulo | Qué se prueba |
|---|---|
| common | Servidor y cliente REST (rutas, traducción de errores), JSON, migraciones de SQLite, configuración |
| employee-service | Reglas de puntos, casos de uso de empleados y asistencia (incluido el emparejamiento de cada salida con su entrada), repositorios SQLite (incluida la migración de una base de datos antigua), mensajes de ActiveMQ, API completa |
| building-service | Casos de uso, repositorio SQLite y API completa |
| tracking-service | Códigos QR, caso de uso de fichar, sesiones, contrato del mensaje y formulario web por HTTP |
| employee-client | El cliente entiende el JSON del employee-service; la pantalla de reglas refleja los valores recibidos |

Pendiente (fuera del alcance de esta revisión): la seguridad de las APIs (autenticación entre servicios,
límite de intentos en `/authenticate`, hash lento para el PIN y HTTPS).
