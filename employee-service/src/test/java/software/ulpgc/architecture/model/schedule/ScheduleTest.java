package software.ulpgc.architecture.model.schedule;

import org.junit.jupiter.api.Test;
import software.ulpgc.common.error.InvalidDataException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    private final Shift morning = shift("M", "06:00-14:00");
    private final Shift afternoon = shift("T", "14:00-22:00");
    private final Shift night = shift("N", "22:00-06:00");
    private final Schedule rotation = new Schedule("R", "Rotatorio", Schedule.Type.ROTATING,
            List.of(morning, afternoon, night), List.of("M", "T", "N", "-", "-"));

    @Test
    void horario_partido_de_lunes_a_viernes() {
        Shift split = shift("P", "08:00-14:00", "16:00-19:00");
        Schedule schedule = new Schedule("P", "Partido", Schedule.Type.WEEKLY, List.of(split),
                List.of("P", "P", "P", "P", "P", "-", "-"));

        assertEquals(Duration.ofHours(9), split.duration());
        assertEquals(List.of(period("2026-12-14T08:00", "2026-12-14T14:00"), period("2026-12-14T16:00", "2026-12-14T19:00")),
                schedule.shiftOn(MONDAY, null).orElseThrow().on(MONDAY));
        assertTrue(schedule.shiftOn(MONDAY.plusDays(5), null).isEmpty());
    }

    @Test
    void un_turno_de_noche_termina_al_dia_siguiente() {
        assertEquals(Duration.ofHours(8), night.duration());
        assertEquals(List.of(period("2026-12-14T22:00", "2026-12-15T06:00")), night.on(MONDAY));
        assertEquals(List.of(period("2026-12-14T22:00", "2026-12-15T02:00"), period("2026-12-15T03:00", "2026-12-15T06:00")),
                shift("N", "22:00-02:00", "03:00-06:00").on(MONDAY));
        assertEquals(List.of(period("2026-12-14T16:00", "2026-12-15T00:00")), shift("T", "16:00-00:00").on(MONDAY));
    }

    @Test
    void rechaza_tramos_y_turnos_incoherentes() {
        assertInvalid(() -> slot("08:00-08:00"));
        assertInvalid(() -> shift("X"));
        assertInvalid(() -> shift("-", "08:00-14:00"));
        assertInvalid(() -> shift("X", "08:00-14:00", "13:00-17:00"));
    }

    @Test
    void rechaza_horarios_incoherentes() {
        assertInvalid(() -> schedule(Schedule.Type.WEEKLY, List.of("M", "M")));
        assertInvalid(() -> schedule(Schedule.Type.ROTATING, List.of("-", "-")));
        assertInvalid(() -> schedule(Schedule.Type.ROTATING, List.of("Z")));
        assertInvalid(() -> new Schedule("R", "R", Schedule.Type.ROTATING, List.of(morning, morning), List.of("M")));
    }

    @Test
    void rechaza_un_turno_de_noche_que_pisa_el_del_dia_siguiente() {
        Shift longNight = shift("L", "22:00-07:00");
        List<Shift> shifts = List.of(longNight, morning);
        assertInvalid(() -> new Schedule("R", "R", Schedule.Type.ROTATING, shifts, List.of("L", "M", "-")));
        assertInvalid(() -> new Schedule("R", "R", Schedule.Type.ROTATING, shifts, List.of("M", "-", "L"))); // the cycle repeats
        assertDoesNotThrow(() -> new Schedule("R", "R", Schedule.Type.ROTATING, shifts, List.of("L", "-", "M")));
        assertDoesNotThrow(() -> schedule(Schedule.Type.ROTATING, List.of("N", "M"))); // ends just when the next one starts
    }

    private Schedule schedule(Schedule.Type type, List<String> days) {
        return new Schedule("R", "R", type, List.of(morning, night), days);
    }

    private static Shift shift(String code, String... slots) {
        return new Shift(code, null, java.util.Arrays.stream(slots).map(ScheduleTest::slot).toList());
    }

    private static TimeSlot slot(String text) {
        return new TimeSlot(LocalTime.parse(text.substring(0, 5)), LocalTime.parse(text.substring(6)));
    }

    private static WorkPeriod period(String start, String end) {
        return new WorkPeriod(LocalDateTime.parse(start), LocalDateTime.parse(end));
    }

    private static void assertInvalid(org.junit.jupiter.api.function.Executable action) {
        assertThrows(InvalidDataException.class, action);
    }
}
