package software.ulpgc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.domain.AttendanceCodeGenerator;
import software.ulpgc.architecture.domain.FormSessions;
import software.ulpgc.architecture.domain.OpenFormUseCase;
import software.ulpgc.architecture.domain.RegisterPresenceUseCase;
import software.ulpgc.architecture.ports.out.BuildingDirectory;
import software.ulpgc.common.config.ConfigurationLoader;
import software.ulpgc.infrastructure.TrackingConfiguration;
import software.ulpgc.infrastructure.gui.QrTerminalWindow;
import software.ulpgc.infrastructure.http.HttpBuildingDirectory;
import software.ulpgc.infrastructure.http.HttpEmployeeDirectory;
import software.ulpgc.infrastructure.messaging.ActiveMQEventPublisher;
import software.ulpgc.infrastructure.session.InMemoryFormSessionRepository;
import software.ulpgc.infrastructure.session.SecureTokenGenerator;
import software.ulpgc.infrastructure.web.LocalAddress;
import software.ulpgc.infrastructure.web.WebFormServer;

import java.io.IOException;
import java.time.Clock;

/**
 * tracking-service:
 * <ul>
 * <li>Shows in a window the entry and exit QR codes, which change every few seconds.</li>
 * <li>Serves the web form opened by the QR (port 8080 by default).</li>
 * <li>Validates the building (building-service) and the employee (employee-service) and publishes the record to ActiveMQ.</li>
 * </ul>
 * This class only creates the objects and wires them together; settings live in {@code configuration.json}.
 */
public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        TrackingConfiguration config = ConfigurationLoader.load("tracking-service", TrackingConfiguration.class);
        Clock clock = Clock.systemUTC();

        AttendanceCodeGenerator codes = new AttendanceCodeGenerator(config.codeSecret(), config.codePeriod());
        BuildingDirectory buildings = new HttpBuildingDirectory(config.buildingServiceUrl());
        FormSessions sessions = new FormSessions(new InMemoryFormSessionRepository(), clock);

        startServer(new WebFormServer(
                openForm(config, codes, buildings, sessions, clock),
                registerPresence(config, sessions, clock),
                sessions, config.port(), clock));
        showWindow(config, codes, buildings, clock);
    }

    private static OpenFormUseCase openForm(TrackingConfiguration config, AttendanceCodeGenerator codes,
                                            BuildingDirectory buildings, FormSessions sessions, Clock clock) {
        return new OpenFormUseCase(codes, buildings, sessions,
                new SecureTokenGenerator(), config.formDuration(), clock);
    }

    private static RegisterPresenceUseCase registerPresence(TrackingConfiguration config, FormSessions sessions,
                                                            Clock clock) {
        return new RegisterPresenceUseCase(
                new HttpEmployeeDirectory(config.employeeServiceUrl()),
                new ActiveMQEventPublisher(config.brokerUrl(), config.brokerEntriesQueue(), config.brokerExitsQueue()),
                sessions, clock);
    }

    private static void startServer(WebFormServer server) throws IOException {
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
    }

    private static void showWindow(TrackingConfiguration config, AttendanceCodeGenerator codes,
                                   BuildingDirectory buildings, Clock clock) {
        String formUrl = publicUrl(config) + WebFormServer.PATH;
        log.info("Formulario de fichaje en {}", formUrl);
        new QrTerminalWindow(codes, buildings, formUrl, config.buildingId(), clock).show();
    }

    private static String publicUrl(TrackingConfiguration config) {
        return config.publicUrl().isBlank() ? "http://" + LocalAddress.detect() + ":" + config.port() : config.publicUrl();
    }
}
