package software.ulpgc.common.json;

import org.junit.jupiter.api.Test;
import software.ulpgc.common.contract.AttendanceMessage;
import software.ulpgc.common.contract.AttendanceType;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class JsonTest {
    record Sample(Instant ts, LocalDate date, LocalTime time, Duration duration, AttendanceType type) {
    }

    @Test
    void los_tipos_de_fecha_se_escriben_en_iso_8601_y_se_leen_igual() {
        Sample sample = new Sample(Instant.parse("2026-11-30T08:00:00Z"), LocalDate.of(2026, 11, 30),
                LocalTime.of(8, 0), Duration.ofMinutes(5), AttendanceType.IN);
        String json = Json.write(sample);
        assertTrue(json.contains("\"2026-11-30T08:00:00Z\""));
        assertTrue(json.contains("\"08:00\""));
        assertTrue(json.contains("\"PT5M\""));
        assertEquals(sample, Json.read(json, Sample.class));
    }

    @Test
    void los_nulos_se_conservan() {
        Sample sample = new Sample(null, null, null, null, null);
        assertEquals(sample, Json.read(Json.write(sample), Sample.class));
    }

    @Test
    void el_contrato_acepta_el_formato_antiguo_del_tipo_de_fichaje() {
        String legacy = """
                {"ts":"2026-11-30T08:00:00Z","building":{"id":"B1","name":"Informática"},
                 "employee":{"id":"E001","name":"Elena","surname":"García"},"type":"In"}""";
        AttendanceMessage message = Json.read(legacy, AttendanceMessage.class);
        assertEquals(AttendanceType.IN, message.type());
        assertEquals("E001", message.requireComplete().employee().id());
        assertTrue(Json.write(message).contains("\"IN\""));
    }
}
