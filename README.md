# Control de Presencia

Sistema de **control de presencia con horarios**. Se define qué horario tiene cada empleado (turno corrido, partido,
rotatorio o de noche), cada uno ficha su entrada y su salida con el móvil, y el sistema compara lo trabajado con lo
esperado: quién estuvo presente, quién faltó, quién llegó tarde y cuántas horas hizo. Está dividido en servicios que se
comunican por HTTP y por ActiveMQ (ver [Arquitectura](#arquitectura)).

| Módulo | Qué hace |
|---|---|
| **building-service** | API REST de edificios (SQLite `buildings.db`). Le dice al tracking-service si un edificio es válido (existe y está activo). |
| **building-admin** | Aplicación Swing del administrador para crear, editar, activar/desactivar y borrar edificios. |
| **employee-service** | API REST de empleados (SQLite `employees.db`), valida id + PIN, gestiona **horarios, grupos, asignaciones e incidencias**, **consume los fichajes de ActiveMQ**, guarda el historial y calcula la **presencia**, las horas trabajadas y esperadas, los puntos y el ranking. |
| **employee-admin** | Aplicación Swing del administrador/jefe, con una pestaña para cada cosa: **empleados, horarios, grupos, asignaciones, incidencias, presencia, ranking y cambios**. |
| **employee-console** | Aplicación Swing del empleado: inicia sesión con id + PIN y ve sus puntos, su nivel, sus días, sus fichajes, el ranking y las reglas de puntuación. |
| **tracking-service** | Muestra una ventana con dos QR (entrada y salida) que **cambian cada 30 s**. Al escanearlo se abre un formulario web en el móvil; el empleado pone su id y su PIN, se comprueba que el fichaje es válido y se publica en ActiveMQ. |
| **common** | Librería compartida: servidor y cliente REST/JSON, errores de negocio, carga de configuración, SQLite con migraciones, contrato del mensaje de ActiveMQ y utilidades de Swing. |
| **employee-client** | Librería compartida por employee-admin y employee-console: modelo, puertos, adaptadores HTTP del employee-service y panel de puntuación. |

## Capturas

Hechas con los [datos de ejemplo](#horarios-y-empleados-de-ejemplo) y unos días de fichajes de prueba.

**Registro de asistencia.** Ventana con los QR de entrada y salida:

![Ventana con los códigos QR de entrada y salida](docs/captura-qr.png)

Formulario que se abre al escanearlo, fichaje aceptado y fichaje rechazado con su motivo:

![Formulario web: fichar entrada, entrada registrada y entrada duplicada](docs/captura-formulario.png)

**Consulta de presencia** de un empleado en un periodo (pestaña *Presencia*):

![Pestaña Presencia con los días de un empleado](docs/captura-presencia.png)

**Definición de horarios** (pestaña *Horarios*) y a quién se aplican (pestaña *Asignaciones*):

![Pestaña Horarios](docs/captura-horarios.png)

![Pestaña Asignaciones](docs/captura-asignaciones.png)

## Arquitectura

La arquitectura se explica en dos niveles: primero cómo se reparten y se comunican las piezas del sistema, y
después cómo está organizado por dentro cada servicio.

### Arquitectura de sistemas

```
 FRONTENDS                  BACKEND                                  BASES DE DATOS

 building-admin ───[1]───► building-service (:8081) ──────────────► buildings.db (SQLite)
 (Swing)                          ▲
                                  │ [1] GET /buildings/{id}/validate
                                  │
 formulario web ───[3]───► tracking-service (:8080)
 (móvil, HTML)             (ventana con QR de ENTRADA y SALIDA)
                             │                   │
   [2] POST .../authenticate │                   │ [4] publica AttendanceMessage
   POST .../attendance/check │                   ▼
                             │            ActiveMQ
                             │            ├─ attendance.entries
                             │            └─ attendance.exits
                             ▼                   │
 employee-admin ───[2]───► employee-service ◄────┘ [4] consume
 employee-console ─[2]───► (:8082)        ────────────────────────► employees.db (SQLite)
 (Swing)
```

| Flecha | Protocolo | Contrato |
|---|---|---|
| [1] → building-service | HTTP, REST/JSON | Endpoints de `/buildings` ([API REST](#api-rest), [Ejemplos JSON](#ejemplos-json)) |
| [2] → employee-service | HTTP, REST/JSON | Endpoints de `/employees`, `/schedules`, `/groups`, `/assignments`, `/incidents`, `/ranking`, `/scoring`, `/changes` ([API REST](#api-rest), [Ejemplos JSON](#ejemplos-json)). Errores siempre como `{"error": "..."}` con 400/404/409/500 |
| [3] móvil → tracking-service | HTTP, formulario HTML | El QR abre una URL con un código que cambia cada 30 s ([Cómo funcionan los QR](#cómo-funcionan-los-qr)) |
| [4] tracking-service → ActiveMQ → employee-service | JMS (ActiveMQ), JSON | `AttendanceMessage` (`common/contract`): `ts`, `building {id, name}`, `employee {id, name, surname}`, `type` (`IN`/`OUT`). Las entradas van a `attendance.entries` y las salidas a `attendance.exits` |

Cada servicio es dueño de su base de datos: nadie más la lee. Si el tracking-service necesita saber algo de un
edificio o de un empleado, lo pregunta por HTTP al servicio que lo guarda. Los contratos compartidos
(`AttendanceMessage`, errores de negocio, cliente/servidor REST) están en el módulo `common`.

### Arquitectura interna

Cada servicio sigue una **arquitectura hexagonal (puertos y adaptadores)**:

- `architecture/model`: entidades y objetos de valor (records inmutables que se validan al construirse).
- `architecture/control` o `architecture/domain`: casos de uso. Solo dependen de interfaces (`ports`).
- `architecture/ports`: lo que el dominio necesita del exterior (repositorios, otros servicios, mensajería...).
- `infrastructure`: adaptadores, es decir, implementaciones de los puertos (SQLite, HTTP, ActiveMQ, Swing).
- `Main`: crea los objetos y los conecta (inyección de dependencias manual). No contiene lógica.

![Arquitectura interna (hexagonal) de los servicios](docs/arquitectura.png)

**Puertos de entrada y de salida.** Los puertos de salida son las interfaces de `ports` que el dominio necesita
(repositorios, otros servicios, publicar eventos). Como puertos de entrada se usan directamente los casos de uso
(por ejemplo `EmployeeDirectory`, `AttendanceRegistry` o `RegisterPresenceUseCase`): los adaptadores de entrada
(la API REST, el listener de ActiveMQ o el formulario web) reciben la petición, la traducen y llaman al caso de uso,
sin lógica de negocio.

Adaptadores concretos de cada servicio:

| Servicio | Casos de uso | Adaptadores de entrada | Puertos de salida → adaptadores |
|---|---|---|---|
| building-service | `BuildingCatalog` | `BuildingApi` (REST) | `BuildingRepository` → `SqliteBuildingRepository` |
| employee-service | `EmployeeDirectory`, `EmployeeAuthenticator`, `AttendanceRegistry`, `AttendanceHistory`, `ScoreBoard`, `ScheduleCatalog`, `GroupCatalog`, `AssignmentCatalog`, `IncidentCatalog`, `ChangeLog`... | `EmployeeApi`, `ScheduleApi` (REST); `ActiveMQAttendanceListener` + `AttendanceMessageHandler` (ActiveMQ) | `EmployeeRepository` → `SqliteEmployeeRepository`, `AttendanceRepository` → `SqliteAttendanceRepository`, `ScheduleRepository` → `SqliteScheduleRepository` (y el resto de repositorios SQLite); `PinHasher` → `Sha256PinHasher` |
| tracking-service | `OpenFormUseCase`, `RegisterPresenceUseCase`, `AttendanceCodeGenerator` | `WebFormServer` + `FormController` (formulario web), `QrTerminalWindow` (Swing) | `EmployeeDirectory` → `HttpEmployeeDirectory`, `BuildingDirectory` → `HttpBuildingDirectory`, `EventPublisher` → `ActiveMQEventPublisher`, `FormSessionRepository` → `InMemoryFormSessionRepository`, `TokenGenerator` → `SecureTokenGenerator` |

**Frontends.** Las aplicaciones Swing también separan la interfaz de la comunicación. `employee-client` define
los puertos `EmployeeManagement`, `EmployeeAuthentication`, `AttendanceQueries` y `Management<T>`, y los
implementan los adaptadores HTTP `HttpEmployeeClient` y `HttpManagementClient`. Las ventanas de employee-admin y
employee-console solo conocen los puertos, así que el adaptador de comunicación se puede sustituir sin tocar la
interfaz (solo `Main` crea el adaptador HTTP). building-admin hace lo mismo con el puerto `BuildingService` y el
adaptador `HttpBuildingService`.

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
- **Composición en vez de herencia en las pestañas de gestión** de employee-admin: `ManagementTab<T>` es una
  clase concreta con la tabla y los botones Nuevo, Editar, Eliminar y Recargar. Lo que cambia en cada pestaña
  (columnas, cómo se ve una fila y qué formulario se abre) lo da un objeto de la interfaz `TabContent<T>`,
  que implementan `SchedulesTab`, `GroupsTab`, `AssignmentsTab` e `IncidentsTab`.
- **Logs con SLF4J** (`slf4j-simple`) en lugar de `System.out`.

Convención de idioma: el código (clases, métodos, enums) y los comentarios están en **inglés**; los textos que
ve el usuario, en **español**.

## Requisitos y dependencias

| Herramienta | Versión | Para qué |
|---|---|---|
| JDK | **25** | Compilar y ejecutar (`maven.compiler.release` en el `pom.xml`) |
| Maven | 3.9 (sirve el que trae IntelliJ) | Compilar los módulos y pasar los tests |
| Docker Desktop | Con `docker compose` | Arrancar ActiveMQ (`apache/activemq-classic:5.18.3`) |

Maven descarga solo las librerías. Las versiones están en el `pom.xml` raíz:

| Librería | Versión | Para qué |
|---|---|---|
| Gson | 2.15.0 | JSON |
| sqlite-jdbc | 3.50.3.0 | Bases de datos SQLite |
| activemq-client | 5.18.3 | Publicar y consumir los fichajes |
| ZXing `core` | 3.5.3 | Generar los QR |
| SLF4J | 2.0.16 | Logs |
| JUnit | 5.11.4 | Tests |

El servidor y el cliente HTTP, y las ventanas (Swing), son los del propio JDK.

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

## Idea propia

El control de presencia de un empleado con su horario es la base. A eso se le suman dos ideas propias:

**1. Puntos, niveles y ranking.** Cada día suma o resta puntos según se cumpla el horario, y el empleado ve en su consola
sus puntos, su nivel y su racha.

- *Por qué encaja*: un control de asistencia normalmente solo sirve para señalar lo que se hace mal. Aquí también se
  reconoce ser puntual, y el empleado tiene un motivo para fichar bien y mirar sus datos.
- *Cómo se integra*: no hay que introducir nada más. Los puntos salen de los mismos fichajes, horarios e incidencias que
  la presencia, así que respetan el turno de cada uno (partido, rotatorio o de noche) y no penalizan una ausencia justificada.

**2. QR que cambian cada 30 segundos, firmados con HMAC.** Se ficha con el propio móvil, sin tarjetas ni lectores.

- *Por qué encaja*: un registro de presencia solo vale si demuestra que la persona estaba allí. Un QR fijo se puede
  fotografiar y usar desde casa; este caduca enseguida y no se puede calcular el siguiente sin el secreto.
- *Cómo se integra*: el QR acredita el lugar y el momento, y el id con el PIN acreditan a la persona.

Los detalles están en los dos apartados siguientes.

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
asignaciones.

**Por qué no existe el error "horario no asignado"**: no puede darse. Todo empleado tiene una hora de entrada y de salida
obligatorias (por defecto 08:00-14:00) que forman su horario base, y el paso 3 lo aplica siempre que no haya asignación o
haya caducado. Así cualquier fichaje tiene un horario con el que compararse, y el caso se resuelve sin rechazar a nadie.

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
  asignaciones, con el valor anterior y el nuevo. El PIN nunca se escribe.

## Errores de fichaje

Antes de publicar, el tracking-service pregunta al employee-service (`POST /employees/{id}/attendance/check`) y, si el
fichaje no es válido, el empleado ve el motivo en el móvil. `AttendanceRegistry` lo vuelve a comprobar al recibirlo.

| Error | Cuándo |
|---|---|
| Entrada duplicada | Ya hay una entrada abierta. Si es de un turno de un día anterior se considera una salida olvidada y sí deja entrar. |
| Salida sin entrada | No hay ninguna entrada abierta. |
| Fecha fuera de periodo | El fichaje es anterior a la fecha de alta o futuro. También se aplica a incidencias, asignaciones y consultas. |
| Persona inexistente | No hay ningún empleado con ese id. En el móvil se responde *"Identificador o PIN incorrectos"*, igual que con un PIN erróneo, para no revelar qué identificadores existen. |

El error "horario no asignado" no aparece porque [no puede darse](#horarios): siempre queda el horario base.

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

### Ejemplos JSON

Las fechas van como `2026-12-14`, las horas como `08:00` y los instantes en UTC (`2026-12-13T15:24:31Z`).

**Crear un horario**: `POST /schedules` → `201` con el mismo horario. En `days` va el código del turno de cada día, o `-`
si es libre. `type` es `WEEKLY` o `ROTATING`.

```json
{
  "id": "TIENDA",
  "name": "Tienda (turno partido)",
  "type": "WEEKLY",
  "shifts": [
    {"code": "P", "name": "Partido", "slots": [
      {"start": "10:00", "end": "14:00"},
      {"start": "17:00", "end": "20:00"}
    ]}
  ],
  "days": ["P", "P", "P", "P", "P", "-", "-"]
}
```

Si se repite, responde `409`:

```json
{"error": "Ya existe un horario con id TIENDA"}
```

**Crear una asignación**: `POST /assignments`. `assignee.type` es `EMPLOYEE` o `GROUP`, y sin `to` no tiene fecha de fin.

```json
{
  "scheduleId": "TIENDA",
  "assignee": {"type": "EMPLOYEE", "id": "E001"},
  "from": "2026-12-14",
  "to": "2026-12-31"
}
```

Respuesta `201`, con el id generado (`409` si ya tiene un horario en esas fechas):

```json
{
  "id": "a572473b-49e5-498f-8fe6-c5cc0882b3d9",
  "scheduleId": "TIENDA",
  "assignee": {"type": "EMPLOYEE", "id": "E001"},
  "from": "2026-12-14",
  "to": "2026-12-31"
}
```

**Comprobar un fichaje**: `POST /employees/HOS2/attendance/check`. No guarda nada. `type` es `IN` o `OUT`.

```json
{"type": "IN", "ts": "2026-12-13T15:24:31Z"}
```

Respuesta `200`. Si es válido, `accepted` es `true` y `message` está vacío:

```json
{
  "accepted": false,
  "message": "Ya tienes una entrada abierta desde las 15:24 del 13/12/2026. Ficha la salida antes de volver a entrar."
}
```

**Consultar la presencia**: `GET /employees/OFI1/presence?from=2026-12-03&to=2026-12-03`, sin cuerpo. Respuesta `200`:

```json
{
  "fullName": "Carlos Pérez",
  "present": 1,
  "absent": 0,
  "pendingExit": 0,
  "workedMinutes": 378,
  "expectedMinutes": 420,
  "days": [
    {
      "date": "2026-12-03",
      "entry": "08:47",
      "exit": "15:05",
      "status": "LATE",
      "points": -2,
      "events": [
        "Retraso de 47 min (-8)",
        "Salida a su hora (+5)",
        "Horas extra después de las 15:00: 5 min (+1)"
      ],
      "presence": "PRESENT",
      "workedMinutes": 378,
      "expectedMinutes": 420
    }
  ]
}
```

`presence` es `PRESENT`, `ABSENT` o `PENDING_EXIT`. Si no hay entrada o salida, ese campo no aparece.

**Crear una incidencia**: `POST /incidents`. `type` es `HOLIDAYS`, `SICK_LEAVE`, `PERMIT`, `MISSING_RECORD` u `OTHER`. Para
días completos va de medianoche a medianoche; este ejemplo es el día 7 entero.

```json
{
  "employeeId": "OFI1",
  "type": "HOLIDAYS",
  "justified": true,
  "start": "2026-12-07T00:00",
  "end": "2026-12-08T00:00",
  "notes": "Día de asuntos propios"
}
```

Respuesta `201` con los mismos datos y su `id`. Si el empleado no existe, `400`:

```json
{"error": "No existe el empleado NADIE"}
```

## Verificación

### Comprobaciones manuales

Hechas el 13/12/2026 con los servicios y ActiveMQ en marcha, enviando el formulario web que abre el QR. `HOS2` tenía ese día
turno de 15:00 a 22:00.

| Comprobación | Qué se hace | Resultado |
|---|---|---|
| Fichaje correcto | Entrada y después salida de `E001` | *"Entrada registrada"* y *"Salida registrada"*. Los dos fichajes aparecen en su historial. |
| Retraso visible en Presencia | Entrada de `HOS2` a las 15:24 | En *Presencia*, el día sale como *Presente* con el detalle *"Retraso de 24 min (-4)"*. |
| Entrada duplicada | Otra entrada de `HOS2` sin haber salido | *"Ya tienes una entrada abierta desde las 15:24 del 13/12/2026. Ficha la salida antes de volver a entrar."* |
| Salida sin entrada | Salida de `E001` cuando ya había salido | *"No tienes ninguna entrada abierta. Ficha primero la entrada."* |
| Persona inexistente | Entrada con el id `NADIE` | *"Identificador o PIN incorrectos."* La API (`attendance/check`) responde *"No existe el empleado NADIE."* |
| PIN incorrecto | Entrada de `HOS2` con el PIN 0000 | *"Identificador o PIN incorrectos."* |
| Fecha fuera de periodo | `attendance/check` con una fecha anterior al alta | *"La fecha del fichaje está fuera de periodo: tu alta es del 13/12/2026."* |
| Persistencia | Parar el employee-service y volver a arrancarlo con una entrada abierta | Empleados, horarios, grupos, asignaciones, incidencias, cambios, ranking, presencia y fichajes son idénticos, y la salida pendiente se puede fichar después. |

### Tests automáticos

`mvn test` desde la raíz ejecuta los 134 tests:

| Módulo | Qué se prueba |
|---|---|
| common | Servidor y cliente REST (rutas, traducción de errores), JSON, migraciones de SQLite, configuración |
| employee-service | Reglas de puntos, casos de uso de empleados y asistencia (incluido el emparejamiento de cada salida con su entrada), repositorios SQLite (incluida la migración de una base de datos antigua), mensajes de ActiveMQ, modelo de horarios, API completa |
| building-service | Casos de uso, repositorio SQLite y API completa |
| tracking-service | Códigos QR, caso de uso de fichar, sesiones, contrato del mensaje y formulario web por HTTP |
| employee-admin | Formularios de horarios, grupos, asignaciones e incidencias |
| employee-client | El cliente entiende el JSON del employee-service; la pantalla de reglas refleja los valores recibidos |

## Límites conocidos

- **Guardias**: `OnCallDuty` solo existe en el modelo. No se guardan, no tienen pantalla ni afectan a la presencia o a los
  puntos. El trabajo de 24 horas se cubre con [turnos rotatorios](#el-caso-del-hospital).
- **Cambios sin autor**: el registro de cambios dice qué cambió y cuándo, pero no quién lo hizo, porque employee-admin no
  tiene inicio de sesión.
- **Seguridad**: las APIs no piden autenticación y usan HTTP sin cifrar, `/authenticate` no limita los intentos (el
  formulario web sí, a 5), el PIN se guarda con un hash rápido (SHA-256) y el secreto de los QR está en `configuration.json`.
  Está pensado para una red local de confianza.
- **Fichajes olvidados**: no se puede añadir ni corregir un fichaje a mano. Se deja constancia con una incidencia de tipo
  *Fichaje olvidado*.
- **Festivos**: no hay un calendario de festivos. Se registran como incidencia justificada de cada empleado.
