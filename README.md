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

![Diagrama UML de la arquitectura del sistema](docs/arquitectura.png)

Clases principales del modelo:

![Diagrama UML del modelo](docs/modelo.png)

Decisiones principales:

- **Errores de negocio tipados** (`NotFoundException`, `InvalidDataException`, `ConflictException` en `common`).
  El dominio no sabe nada de HTTP: `RestServer` los traduce a 404/400/409 (en `ErrorResponses`) y `RestClient` los vuelve a convertir
  en la misma excepción en el cliente.
- **Contrato de mensajería único** (`AttendanceMessage` en `common`): el tracking-service y el employee-service
  usan la misma clase, así que un cambio en el formato no compila si no se adapta en los dos lados.
- **Reglas de puntos extensibles** (abierto/cerrado): cada regla es una clase `ScoringRule` y lo que hay que trabajar cada
  día lo decide un `WorkPlan`. Para añadir una regla o festivos no hay que tocar `ScoreCalculator`.
- **Reglas publicadas** (`GET /scoring`): la consola del empleado genera la pantalla "Cómo se puntúa" a partir de
  ellas, en vez de tener el texto copiado.
- **Tiempo inyectado** (`Clock`) en todos los casos de uso, para poder probarlos con fechas fijas.
- **Entrada, proceso y salida**: cada caso de uso primero lee lo que necesita (parámetros, reloj, repositorios y
  otros servicios), después decide sin efectos secundarios y al final escribe o publica.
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
   2. `employee-service`: crea el empleado de ejemplo **E001 / PIN 1234** y los
      [horarios y empleados de ejemplo](#horarios-y-empleados-de-ejemplo).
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
(`scoring/rules`) o los valores (`ScoringPolicy`) también se aplican al pasado, igual que si cambias un horario o una
asignación. Sin un horario asignado, el horario laboral es de **8:00 a 14:00, de lunes a viernes** (se puede cambiar
por empleado en employee-admin). Se cuenta desde la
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
| Horario partido: salir antes al descanso o volver tarde (más de 5 min) | −10 por hora | `BreakRule` |
| Falta (día laborable sin entrada) | −20 | `AbsenceRule` |
| Cada 5 días puntuales seguidos (racha) | +20 | `StreakBonusRule` |

Ejemplo: entrar a las 9:00 y salir a las 15:00 da −10 (1 h de retraso) + 10 (1 h extra) + 5 (salida a su hora) = **+5**.
Un turno partido puntúa como un solo día y trabajar durante el descanso no suma horas extra. Un turno que pasa de
medianoche puntúa en el día en que empieza, y los fichajes de la madrugada se asignan a él (`AttendanceTimeline`).
Una jornada extraordinaria sin fichaje de salida no puntúa, y los días no laborables nunca cuentan como falta ni
rompen la racha.

La puntuación nunca baja de 0. Niveles: **Bronce** (0) → **Plata** (100) → **Oro** (250) → **Platino** (500) → **Diamante** (1000).

## Horarios

El modelo está en `employee-service`, en `architecture/model/schedule`:

| Entidad | Clase | Qué representa |
|---|---|---|
| Tramo | `TimeSlot` | Periodo continuo de trabajo. Si la hora de fin es anterior a la de inicio, termina al día siguiente (22:00-06:00). |
| Turno | `Shift` | Trabajo de un día: un tramo (corrido) o varios (partido). |
| Horario | `Schedule` | Sus turnos y el ciclo de días que se repite: `WEEKLY` (lunes a domingo) o `ROTATING` (de 1 a 84 días). |
| Asignación | `ScheduleAssignment` | Un horario para un empleado o un grupo (`Assignee`, `EmployeeGroup`) desde una fecha hasta otra. En los rotatorios, la fecha de inicio es el día 1 del ciclo. |
| Guardia | `OnCallDuty` | Guardia presencial o localizada de un empleado, con fecha y hora de inicio y fin. |
| Incidencia | `Incident` | Vacaciones, baja, permiso, fichaje olvidado... de un empleado, por días u horas. |

Los horarios se definen en la pestaña **Horarios** de employee-admin, los grupos en **Grupos** y quién
tiene cada horario en **Asignaciones**. Para cada día se aplica (`WorkPlan`):

1. la asignación del propio empleado;
2. si no tiene, la de su grupo (si varios grupos tienen una, la que empezó más tarde);
3. si no hay ninguna, su hora de entrada y salida de lunes a viernes.

Un empleado o grupo no puede tener dos asignaciones el mismo día, y no se puede borrar un horario o un grupo con
asignaciones. Como siempre queda el horario base, ningún empleado puede quedarse sin horario. Las guardias de momento
solo existen en el dominio: no se guardan ni afectan a los puntos.

### El caso del hospital

Un hospital trabaja las 24 horas, y eso se cubre con los **horarios rotatorios con turnos de noche**:

- **Rotación**: un horario `ROTATING` repite un ciclo de mañanas, tardes, noches y descansos que no tiene por qué durar
  una semana. Con el horario de ejemplo `HOSPITAL`, cuatro grupos asignados con dos días de diferencia en la fecha de
  inicio cubren las 24 horas: cada día hay uno de mañana, uno de tarde, uno de noche y uno descansando.
- **Noches**: un turno de 22:00 a 08:00 empieza un día y termina al siguiente. Puntúa entero en el día en que empieza.
- **Descanso**: no se puede crear un horario en el que una noche se solape con el turno del día siguiente.

### Horarios y empleados de ejemplo

El employee-service los crea al arrancar si todavía no hay ningún horario (`SampleSchedules`):

| Id | Caso | Turnos | Ciclo |
|---|---|---|---|
| `OFICINA` | Oficina, turno corrido | M 08:00-15:00 | Semanal, de lunes a viernes: `M M M M M - -` |
| `RESTAURANTE` | Restaurante, turno partido | P 12:00-16:00 y 20:00-00:00 | Semanal, de miércoles a domingo: `- - P P P P P` |
| `HOSPITAL` | Hospital, turnos de mañana, tarde y noche | M 08:00-15:00, T 15:00-22:00, N 22:00-08:00 | Rotatorio de 8 días: `M M T T N N - -` |
| `HOSPITAL-NOCHES` | Hospital, solo turno nocturno | N 22:00-08:00 | Rotatorio de 4 días: `N N - -` |

También crea estos empleados si solo existe E001 (`SampleEmployees`), todos con el **PIN 1234** y su horario ya asignado:

| Id | Empleado | Puesto | Horario |
|---|---|---|---|
| `OFI1` | Carlos Pérez | Administrativo | `OFICINA` |
| `RES1` | Lucía Martín | Camarera | `RESTAURANTE` |
| `HOS1`, `HOS2`, `HOS3`, `HOS4` | Marta Suárez, Javier Santana, Nuria Cabrera, Pablo Medina | Enfermería | `HOSPITAL`, cada uno con el ciclo empezado dos días antes que el anterior |
| `NOC1` | Irene Vega | Celadora | `HOSPITAL-NOCHES` |

E001 se queda sin asignación, como ejemplo de empleado con el horario base. Las asignaciones se pueden cambiar en la
pestaña **Asignaciones** de employee-admin.

## Incidencias, presencia y cambios

- **Incidencias** (`Incident`, pestaña *Incidencias*): justificadas o no. El tiempo justificado se quita de lo que había
  que trabajar (`WorkPlan`), así que no es falta ni retraso ni rompe la racha. Por días completos excusa los
  turnos que empiezan esos días; por horas, solo esas horas. Trabajar un día justificado cuenta como jornada extraordinaria.
- **Presencia** (`ScoreBoard`, pestaña *Presencia*): por persona y periodo, cada día es *presente*, *ausente* (con o sin
  justificar) o *salida pendiente* (terminó el turno y falta la salida), con las horas trabajadas y las esperadas. Una
  salida olvidada no suma horas y, en el día de hoy, las esperadas cuentan hasta el momento de la consulta.
- **Cambios** (`ChangeLog`, pestaña *Cambios*): altas, modificaciones y bajas de empleados, horarios, grupos y
  asignaciones, con el valor anterior y el nuevo. El PIN nunca se escribe. No consta quién hizo el cambio, porque
  employee-admin no tiene inicio de sesión.

## Errores de fichaje

Antes de publicar, el tracking-service pregunta al employee-service (`POST /employees/{id}/attendance/check`) y, si el
fichaje no es válido, el empleado ve el motivo en el móvil. `AttendanceRegistry` lo vuelve a comprobar al recibirlo.

| Error | Cuándo |
|---|---|
| Entrada duplicada | Ya hay una entrada abierta. Si es de un turno de un día anterior se considera una salida olvidada y sí deja entrar. |
| Salida sin entrada | No hay ninguna entrada abierta. |
| Fecha fuera de periodo | El fichaje es anterior a la fecha de alta o futuro. También se aplica a incidencias, asignaciones y consultas. |

## API REST

**building-service** `:8081`: `GET/POST /buildings`, `GET/PUT/DELETE /buildings/{id}`, `GET /buildings/{id}/validate`

**employee-service** `:8082`: `GET/POST /employees`, `GET/PUT/DELETE /employees/{id}`,
`POST /employees/{id}/authenticate` (`{"pin": "1234"}`), `GET /employees/{id}/attendance`,
`GET /employees/{id}/score`, `GET /ranking`, `GET /scoring`, `GET/POST /schedules`, `PUT/DELETE /schedules/{id}`,
`GET/POST /groups`, `PUT/DELETE /groups/{id}`, `GET/POST /assignments`, `PUT/DELETE /assignments/{id}`,
`GET/POST /incidents`, `PUT/DELETE /incidents/{id}`, `POST /employees/{id}/attendance/check`,
`GET /employees/{id}/presence?from=2026-12-01&to=2026-12-31`, `GET /changes`

Los errores se responden como `{"error": "mensaje"}` con 400 (datos no válidos), 404 (no existe),
409 (conflicto, p. ej. id repetido) o 500 (error inesperado, que se registra en el log).

## Tests

`mvn test` desde la raíz ejecuta los 134 tests:

| Módulo | Qué se prueba |
|---|---|
| common | Servidor y cliente REST (rutas, traducción de errores), JSON, migraciones de SQLite, configuración |
| employee-service | Reglas de puntos, casos de uso de empleados y asistencia (incluido el emparejamiento de cada salida con su entrada), repositorios SQLite (incluida la migración de una base de datos antigua), mensajes de ActiveMQ, modelo de horarios, API completa |
| building-service | Casos de uso, repositorio SQLite y API completa |
| tracking-service | Códigos QR, caso de uso de fichar, sesiones, contrato del mensaje y formulario web por HTTP |
| employee-admin | Formularios de horarios, grupos, asignaciones e incidencias |
| employee-client | El cliente entiende el JSON del employee-service; la pantalla de reglas refleja los valores recibidos |

Pendiente (fuera del alcance de esta revisión): la seguridad de las APIs (autenticación entre servicios,
límite de intentos en `/authenticate`, hash lento para el PIN y HTTPS).
