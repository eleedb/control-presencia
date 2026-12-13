package software.ulpgc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.domain.control.WorkPlanner;
import software.ulpgc.architecture.domain.control.AssignmentCatalog;
import software.ulpgc.architecture.domain.control.AttendanceHistory;
import software.ulpgc.architecture.domain.control.AttendanceRegistry;
import software.ulpgc.architecture.domain.control.ChangeLog;
import software.ulpgc.architecture.domain.control.EmployeeAuthenticator;
import software.ulpgc.architecture.domain.control.EmployeeDirectory;
import software.ulpgc.architecture.domain.control.PinCredentials;
import software.ulpgc.architecture.domain.control.GroupCatalog;
import software.ulpgc.architecture.domain.control.IncidentCatalog;
import software.ulpgc.architecture.domain.control.ScoreBoard;
import software.ulpgc.architecture.domain.control.ScheduleCatalog;
import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.EmployeeDetails;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.EmployeeGroupRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.architecture.ports.IncidentRepository;
import software.ulpgc.architecture.ports.ScheduleAssignmentRepository;
import software.ulpgc.architecture.ports.ScheduleRepository;
import software.ulpgc.common.config.ConfigurationLoader;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.common.persistence.Database;
import software.ulpgc.infrastructure.EmployeeServiceConfiguration;
import software.ulpgc.infrastructure.SampleEmployees;
import software.ulpgc.infrastructure.SampleSchedules;
import software.ulpgc.infrastructure.crypto.Sha256PinHasher;
import software.ulpgc.infrastructure.http.EmployeeApi;
import software.ulpgc.infrastructure.http.ScheduleApi;
import software.ulpgc.infrastructure.messaging.ActiveMQAttendanceListener;
import software.ulpgc.infrastructure.messaging.AttendanceMessageHandler;
import software.ulpgc.infrastructure.persistence.EmployeeSchema;
import software.ulpgc.infrastructure.persistence.SqliteAttendanceRepository;
import software.ulpgc.infrastructure.persistence.SqliteChangeRepository;
import software.ulpgc.infrastructure.persistence.SqliteCredentialRepository;
import software.ulpgc.infrastructure.persistence.SqliteEmployeeGroupRepository;
import software.ulpgc.infrastructure.persistence.SqliteEmployeeRepository;
import software.ulpgc.infrastructure.persistence.SqliteIncidentRepository;
import software.ulpgc.infrastructure.persistence.SqliteScheduleAssignmentRepository;
import software.ulpgc.infrastructure.persistence.SqliteScheduleRepository;

import javax.jms.JMSException;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * employee-service: employee REST API + consumer of ActiveMQ attendance records + points system.
 * This class only creates the objects and wires them together; settings live in {@code configuration.json}.
 */
public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        EmployeeServiceConfiguration config = ConfigurationLoader.load("employee-service", EmployeeServiceConfiguration.class);
        Clock clock = Clock.systemDefaultZone();
        ScoringPolicy policy = ScoringPolicy.standard();

        Database database = EmployeeSchema.open(config.databaseFile());
        EmployeeRepository employees = new SqliteEmployeeRepository(database);
        AttendanceRepository attendance = new SqliteAttendanceRepository(database);
        ScheduleRepository schedules = new SqliteScheduleRepository(database);
        EmployeeGroupRepository groups = new SqliteEmployeeGroupRepository(database);
        ScheduleAssignmentRepository assignments = new SqliteScheduleAssignmentRepository(database);
        IncidentRepository incidents = new SqliteIncidentRepository(database);
        ChangeLog changes = new ChangeLog(new SqliteChangeRepository(database), clock);
        PinCredentials pins = new PinCredentials(new SqliteCredentialRepository(database), new Sha256PinHasher());
        EmployeeDirectory directory = new EmployeeDirectory(employees, pins, attendance, changes, clock);
        EmployeeAuthenticator authenticator = new EmployeeAuthenticator(employees, pins);
        WorkPlanner planner = new WorkPlanner(assignments, schedules, groups, incidents, new WeekdayCalendar());
        ScoreCalculator calculator = ScoreCalculator.standard(policy, ZoneId.systemDefault());
        AttendanceRegistry registry = new AttendanceRegistry(employees, attendance, planner, clock);
        AttendanceHistory history = new AttendanceHistory(employees, attendance);
        ScoreBoard scoreBoard = new ScoreBoard(employees, attendance, planner, calculator, clock);
        ScheduleCatalog scheduleCatalog = new ScheduleCatalog(schedules, assignments, changes);
        GroupCatalog groupCatalog = new GroupCatalog(groups, employees, assignments, changes);
        AssignmentCatalog assignmentCatalog = new AssignmentCatalog(assignments, schedules, employees, groups, changes);
        IncidentCatalog incidentCatalog = new IncidentCatalog(incidents, employees);

        createSampleEmployee(directory);
        SampleSchedules.create(scheduleCatalog);
        new SampleEmployees(directory, scheduleCatalog, assignmentCatalog).create(LocalDate.now(clock));

        RestServer server = startServer(config,
                new EmployeeApi(directory, authenticator, history, registry, scoreBoard, changes, policy),
                new ScheduleApi(scheduleCatalog, groupCatalog, assignmentCatalog, incidentCatalog));
        ActiveMQAttendanceListener listener = listenForAttendance(config, registry);
        closeOnShutdown(listener, server);
    }

    private static RestServer startServer(EmployeeServiceConfiguration config, EmployeeApi employeeApi,
                                          ScheduleApi scheduleApi) throws IOException {
        RestServer server = new RestServer(config.port());
        employeeApi.register(server);
        scheduleApi.register(server);
        server.start();
        log.info("employee-service escuchando en http://localhost:{}/employees", config.port());
        return server;
    }

    private static ActiveMQAttendanceListener listenForAttendance(EmployeeServiceConfiguration config,
                                                                  AttendanceRegistry registry) {
        ActiveMQAttendanceListener listener = new ActiveMQAttendanceListener(config.brokerUrl(),
                config.brokerEntriesQueue(), config.brokerExitsQueue(),
                new AttendanceMessageHandler(registry));
        Thread.ofVirtual().start(() -> startListener(listener)); // with failover it waits until the broker is available
        return listener;
    }

    private static void closeOnShutdown(ActiveMQAttendanceListener listener, RestServer server) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            closeListener(listener);
            server.stop();
        }));
    }

    private static void createSampleEmployee(EmployeeDirectory directory) {
        if (!directory.list().isEmpty()) return;
        directory.create(new EmployeeDetails("E001", "Elena", "García", "Desarrolladora",
                Employee.DEFAULT_START, Employee.DEFAULT_END, true), "1234");
        log.info("Creado empleado de ejemplo: id=E001 pin=1234");
    }

    private static void startListener(ActiveMQAttendanceListener listener) {
        try {
            listener.start();
        } catch (JMSException e) {
            log.error("No se pudo conectar a ActiveMQ", e);
        }
    }

    private static void closeListener(ActiveMQAttendanceListener listener) {
        try {
            listener.close();
        } catch (JMSException e) {
            log.warn("Error cerrando la conexión con ActiveMQ", e);
        }
    }
}
