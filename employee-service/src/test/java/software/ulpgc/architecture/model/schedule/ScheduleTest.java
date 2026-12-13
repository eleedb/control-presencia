package software.ulpgc.architecture.model.schedule;

import org.junit.jupiter.api.Test;
import software.ulpgc.common.error.InvalidDataException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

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
    void la_asignacion_fija_el_primer_dia_de_la_rotacion_y_su_periodo() {
        ScheduleAssignment teamA = assignment(Assignee.group("A"), MONDAY, MONDAY.plusDays(9));
        ScheduleAssignment ana = assignment(Assignee.employee("E1"), MONDAY.plusDays(1), null);

        assertEquals(morning, teamA.shiftOn(MONDAY, rotation).orElseThrow());
        assertEquals(night, teamA.shiftOn(MONDAY.plusDays(2), rotation).orElseThrow());
        assertTrue(teamA.shiftOn(MONDAY.plusDays(3), rotation).isEmpty());
        assertEquals(morning, teamA.shiftOn(MONDAY.plusDays(5), rotation).orElseThrow());
        assertFalse(teamA.includes(MONDAY.minusDays(1)));
        assertFalse(teamA.includes(MONDAY.plusDays(10)));
        assertEquals(morning, ana.shiftOn(MONDAY.plusDays(1), rotation).orElseThrow());
        assertEquals(morning, ana.shiftOn(MONDAY.plusDays(501), rotation).orElseThrow());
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

    @Test
    void guardias_incidencias_y_grupos() {
        LocalDateTime saturday = MONDAY.plusDays(5).atTime(8, 0);
        OnCallDuty duty = new OnCallDuty("G1", "E1", OnCallDuty.Type.REACHABLE, saturday, saturday.plusDays(2));
        assertEquals(Duration.ofHours(48), duty.duration());

        Incident doctor = new Incident("I1", "E1", Incident.Type.PERMIT, true, MONDAY.atTime(10, 0), MONDAY.atTime(12, 0), null);
        assertTrue(doctor.affects(morning.on(MONDAY).getFirst()));
        assertFalse(doctor.affects(afternoon.on(MONDAY).getFirst()));
        assertInvalid(() -> new Incident("I1", "E1", null, true, saturday, saturday.plusDays(1), ""));

        assertTrue(new EmployeeGroup("A", "Equipo A", Set.of("E1")).includes("E1"));
        assertInvalid(() -> assignment(Assignee.employee("E1"), MONDAY, MONDAY.minusDays(1)));
    }

    private Schedule schedule(Schedule.Type type, List<String> days) {
        return new Schedule("R", "R", type, List.of(morning, night), days);
    }

    private static ScheduleAssignment assignment(Assignee assignee, LocalDate from, LocalDate to) {
        return new ScheduleAssignment("A1", "R", assignee, from, to);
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
