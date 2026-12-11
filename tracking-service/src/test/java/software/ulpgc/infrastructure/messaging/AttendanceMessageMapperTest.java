package software.ulpgc.infrastructure.messaging;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.common.contract.AttendanceMessage;
import software.ulpgc.common.contract.AttendanceType;
import software.ulpgc.common.json.Json;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What the tracking-service publishes can be read with the contract used by the employee-service. */
class AttendanceMessageMapperTest {
    @Test
    void el_json_publicado_cumple_el_contrato() {
        TrackingEvent event = new TrackingEvent(Instant.parse("2026-11-30T08:00:00Z"), new Building("B1", "Informática"),
                new Employee("E001", "Elena", "García"), TrackingEvent.Type.OUT);
        AttendanceMessage message = Json.<AttendanceMessage>read(AttendanceMessageMapper.toJson(event), AttendanceMessage.class)
                .requireComplete();
        assertEquals(event.ts(), message.ts());
        assertEquals("B1", message.building().id());
        assertEquals("E001", message.employee().id());
        assertEquals(AttendanceType.OUT, message.type());
    }
}
