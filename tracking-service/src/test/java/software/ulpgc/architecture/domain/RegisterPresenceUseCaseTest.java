package software.ulpgc.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.model.*;
import software.ulpgc.architecture.ports.out.BuildingDirectory;
import software.ulpgc.architecture.ports.out.EmployeeDirectory;
import software.ulpgc.architecture.ports.out.EventPublisher;
import software.ulpgc.infrastructure.session.InMemoryFormSessionRepository;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RegisterPresenceUseCaseTest {
    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-30T08:59:00Z"));
    private final AttendanceCodeGenerator codes = new AttendanceCodeGenerator("secreto", Duration.ofSeconds(30));
    private final List<TrackingEvent> published = new ArrayList<>();
    private boolean brokerDown;
    private String rejection;

    private final BuildingDirectory buildings = new BuildingDirectory() {
        public Optional<Building> validate(String id) {
            return id.equals("B1") ? Optional.of(new Building("B1", "Informática")) : Optional.empty();
        }

        public List<Building> activeBuildings() {
            return List.of(new Building("B1", "Informática"));
        }
    };
    private final EmployeeDirectory employees = new EmployeeDirectory() {
        public Optional<Employee> authenticate(String id, String pin) {
            return id.equals("E001") && pin.equals("1234") ? Optional.of(new Employee("E001", "Elena", "García")) : Optional.empty();
        }

        public Optional<String> rejectionOf(TrackingEvent event) {
            return Optional.ofNullable(rejection);
        }
    };
    private final EventPublisher publisher = event -> {
        if (brokerDown) throw new EventPublisher.PublicationException("broker caído", null);
        published.add(event);
    };
    private final AtomicInteger tokenCounter = new AtomicInteger();

    private final FormSessions sessions = new FormSessions(new InMemoryFormSessionRepository(), clock);
    private final OpenFormUseCase openForm = new OpenFormUseCase(codes, buildings, sessions,
            () -> "token-" + tokenCounter.incrementAndGet(), Duration.ofMinutes(3), clock);
    private final RegisterPresenceUseCase registerPresence = new RegisterPresenceUseCase(
            employees, publisher, sessions, clock);

    @Test
    void codigos_distintos_para_entrada_salida_y_cambian_con_el_tiempo() {
        String in = codeNow(TrackingEvent.Type.IN);
        String out = codeNow(TrackingEvent.Type.OUT);
        String later = codes.current("B1", TrackingEvent.Type.IN, clock.instant().plusSeconds(30)).code();
        assertNotEquals(in, out);
        assertNotEquals(in, later);
        assertTrue(in.matches("\\d{6}"));
    }

    @Test
    void fichaje_correcto_publica_evento_aunque_el_qr_ya_haya_cambiado() {
        FormSession session = openForm.openForm("B1", TrackingEvent.Type.IN, codeNow(TrackingEvent.Type.IN));
        clock.advance(Duration.ofMinutes(1));
        TrackingEvent event = registerPresence.register(session.token(), " E001 ", "1234");
        assertEquals("E001", event.employee().id());
        assertEquals(TrackingEvent.Type.IN, event.type());
        assertEquals(List.of(event), published);
    }

    @Test
    void se_acepta_el_codigo_del_periodo_anterior_pero_no_uno_mas_antiguo() {
        String code = codeNow(TrackingEvent.Type.IN);
        clock.advance(Duration.ofSeconds(31));
        assertDoesNotThrow(() -> openForm.openForm("B1", TrackingEvent.Type.IN, code));
        clock.advance(Duration.ofSeconds(30));
        assertThrows(RegistrationException.class, () -> openForm.openForm("B1", TrackingEvent.Type.IN, code));
    }

    @Test
    void codigo_de_entrada_no_sirve_para_salida_ni_para_otro_edificio() {
        String code = codeNow(TrackingEvent.Type.IN);
        assertThrows(RegistrationException.class, () -> openForm.openForm("B1", TrackingEvent.Type.OUT, code));
        assertThrows(RegistrationException.class, () -> openForm.openForm("B2", TrackingEvent.Type.IN, code));
    }

    @Test
    void edificio_no_valido_se_rechaza() {
        String code = codes.current("B9", TrackingEvent.Type.IN, clock.instant()).code();
        assertThrows(RegistrationException.class, () -> openForm.openForm("B9", TrackingEvent.Type.IN, code));
    }

    @Test
    void pin_incorrecto_permite_reintentar_y_el_formulario_solo_se_usa_una_vez() {
        FormSession session = openForm.openForm("B1", TrackingEvent.Type.OUT, codeNow(TrackingEvent.Type.OUT));
        RegistrationException wrong = assertThrows(RegistrationException.class,
                () -> registerPresence.register(session.token(), "E001", "0000"));
        assertTrue(wrong.retryable());
        registerPresence.register(session.token(), "E001", "1234");
        assertThrows(RegistrationException.class, () -> registerPresence.register(session.token(), "E001", "1234"));
        assertEquals(1, published.size());
    }

    @Test
    void tras_cinco_pines_incorrectos_la_sesion_se_invalida() {
        FormSession session = openForm.openForm("B1", TrackingEvent.Type.IN, codeNow(TrackingEvent.Type.IN));
        for (int i = 1; i < RegisterPresenceUseCase.MAX_FAILED_ATTEMPTS; i++) {
            RegistrationException e = assertThrows(RegistrationException.class, () -> registerPresence.register(session.token(), "E001", "0000"));
            assertTrue(e.retryable());
        }
        RegistrationException last = assertThrows(RegistrationException.class, () -> registerPresence.register(session.token(), "E001", "0000"));
        assertFalse(last.retryable());
        assertThrows(RegistrationException.class, () -> registerPresence.register(session.token(), "E001", "1234"));
        assertTrue(published.isEmpty());
    }

    @Test
    void si_el_broker_falla_se_puede_reintentar_con_el_mismo_formulario() {
        FormSession session = openForm.openForm("B1", TrackingEvent.Type.IN, codeNow(TrackingEvent.Type.IN));
        brokerDown = true;
        RegistrationException e = assertThrows(RegistrationException.class, () -> registerPresence.register(session.token(), "E001", "1234"));
        assertTrue(e.retryable());
        brokerDown = false;
        registerPresence.register(session.token(), "E001", "1234");
        assertEquals(1, published.size());
    }

    @Test
    void un_fichaje_rechazado_no_se_publica_y_explica_el_motivo() {
        FormSession session = openForm.openForm("B1", TrackingEvent.Type.IN, codeNow(TrackingEvent.Type.IN));
        rejection = "Ya tienes una entrada abierta";
        RegistrationException e = assertThrows(RegistrationException.class, () -> registerPresence.register(session.token(), "E001", "1234"));
        assertEquals("Ya tienes una entrada abierta", e.getMessage());
        assertFalse(e.retryable());
        assertTrue(published.isEmpty());
    }

    @Test
    void datos_vacios_permiten_reintentar() {
        FormSession session = openForm.openForm("B1", TrackingEvent.Type.IN, codeNow(TrackingEvent.Type.IN));
        assertTrue(assertThrows(RegistrationException.class, () -> registerPresence.register(session.token(), "", "1234")).retryable());
    }

    @Test
    void formulario_caduca() {
        FormSession session = openForm.openForm("B1", TrackingEvent.Type.IN, codeNow(TrackingEvent.Type.IN));
        clock.advance(Duration.ofMinutes(4));
        assertThrows(RegistrationException.class, () -> registerPresence.register(session.token(), "E001", "1234"));
        assertThrows(RegistrationException.class, () -> sessions.find(null));
    }

    private String codeNow(TrackingEvent.Type type) {
        return codes.current("B1", type, clock.instant()).code();
    }

    static class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        public Clock withZone(ZoneId zone) {
            return this;
        }

        public Instant instant() {
            return now;
        }
    }
}
