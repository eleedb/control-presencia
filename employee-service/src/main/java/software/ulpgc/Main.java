package software.ulpgc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.domain.control.AttendanceHistory;
import software.ulpgc.architecture.domain.control.AttendanceRegistry;
import software.ulpgc.architecture.domain.control.EmployeeAuthenticator;
import software.ulpgc.architecture.domain.control.EmployeeDirectory;
import software.ulpgc.architecture.domain.control.PinCredentials;
import software.ulpgc.architecture.domain.control.ScoreBoard;
import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.EmployeeDetails;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.common.config.ConfigurationLoader;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.common.persistence.Database;
import software.ulpgc.infrastructure.EmployeeServiceConfiguration;
import software.ulpgc.infrastructure.crypto.Sha256PinHasher;
import software.ulpgc.infrastructure.http.EmployeeApi;
import software.ulpgc.infrastructure.messaging.ActiveMQAttendanceListener;
import software.ulpgc.infrastructure.messaging.AttendanceMessageHandler;
import software.ulpgc.infrastructure.persistence.EmployeeSchema;
import software.ulpgc.infrastructure.persistence.SqliteAttendanceRepository;
import software.ulpgc.infrastructure.persistence.SqliteCredentialRepository;
import software.ulpgc.infrastructure.persistence.SqliteEmployeeRepository;

import javax.jms.JMSException;
import java.time.Clock;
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
        PinCredentials pins = new PinCredentials(new SqliteCredentialRepository(database), new Sha256PinHasher());
        EmployeeDirectory directory = new EmployeeDirectory(employees, pins, attendance, clock);
        EmployeeAuthenticator authenticator = new EmployeeAuthenticator(employees, pins);
        ScoreCalculator calculator = ScoreCalculator.standard(policy, new WeekdayCalendar(), ZoneId.systemDefault());
        AttendanceRegistry registry = new AttendanceRegistry(employees, attendance);
        AttendanceHistory history = new AttendanceHistory(employees, attendance);
        ScoreBoard scoreBoard = new ScoreBoard(employees, attendance, calculator, clock);

        createSampleEmployee(directory);

        RestServer server = new RestServer(config.port());
        new EmployeeApi(directory, authenticator, history, scoreBoard, policy).register(server);
        server.start();
        log.info("employee-service escuchando en http://localhost:{}/employees", config.port());

        ActiveMQAttendanceListener listener = new ActiveMQAttendanceListener(config.brokerUrl(),
                config.brokerEntriesQueue(), config.brokerExitsQueue(),
                new AttendanceMessageHandler(registry));
        Thread.ofVirtual().start(() -> startListener(listener)); // with failover it waits until the broker is available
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
