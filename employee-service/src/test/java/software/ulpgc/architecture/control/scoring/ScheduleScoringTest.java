package software.ulpgc.architecture.control.scoring;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.domain.control.scoring.WorkPlan;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.ScoreReport;
import software.ulpgc.architecture.model.ScoreReport.Status;
import software.ulpgc.architecture.model.schedule.Assignee;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;
import software.ulpgc.architecture.model.schedule.Shift;
import software.ulpgc.architecture.model.schedule.TimeSlot;

import java.time.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Points with split shifts (8-14 and 16-19), night shifts (22-06) and rotations. +10 on time, +5 exit, 10 per hour. */
class ScheduleScoringTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);

    private final ScoreCalculator calculator = ScoreCalculator.standard(ScoringPolicy.standard(), ZoneOffset.UTC);
    private final Employee employee = new Employee("E1", "Ana", "", "", null, null, MONDAY, true);
    private final Shift split = new Shift("P", "", List.of(slot(8, 14), slot(16, 19)));
    private final Shift night = new Shift("N", "", List.of(slot(22, 6)));
    private final Shift morning = new Shift("M", "", List.of(slot(6, 14)));

    @Test
    void partido_completo_puntua_como_un_dia() {
        ScoreReport report = score(split, MONDAY.atTime(20, 0), stay("02T08:00", "02T14:00"), stay("02T16:00", "02T19:00"));
        assertEquals(15, report.points());
        assertEquals(0, report.stats().overtimeMinutes());
        assertEquals(LocalTime.of(19, 0), report.days().getFirst().exit());
    }

    @Test
    void trabajar_en_el_descanso_no_son_horas_extra() {
        assertEquals(15, score(split, MONDAY.atTime(20, 0), stay("02T08:00", "02T19:00")).points());
    }

    @Test
    void volver_tarde_del_descanso_resta_por_minuto() {
        ScoreReport report = score(split, MONDAY.atTime(23, 0), stay("02T08:00", "02T14:00"), stay("02T16:30", "02T19:00"));
        assertEquals(10, report.points());  // 15 - 5
        assertEquals(Status.INCOMPLETE, report.days().getFirst().status());
        assertEquals(15, score(split, MONDAY.atTime(23, 0), stay("02T08:00", "02T14:00"), stay("02T16:05", "02T19:00")).points());
    }

    @Test
    void no_volver_por_la_tarde_solo_descuenta_las_horas_del_tramo() {
        ScoreReport report = score(split, MONDAY.atTime(20, 0), stay("02T08:00", "02T14:00"));
        assertEquals(1, report.stats().earlyExits());
        assertTrue(report.days().getFirst().events().contains("Salida anticipada (3 h antes) (-30)"));
    }

    @Test
    void durante_el_descanso_y_la_tarde_la_salida_sigue_pendiente() {
        for (ScoreReport report : List.of(
                score(split, MONDAY.atTime(15, 0), stay("02T08:00", "02T14:00")),
                score(split, MONDAY.atTime(17, 0), stay("02T08:00", "02T14:00"), stay("02T16:00", null)))) {
            assertEquals(10, report.points());
            assertEquals(0, report.stats().earlyExits());
        }
    }

    @Test
    void no_fichar_la_salida_al_descanso_penaliza_como_una_salida_sin_fichar() {
        ScoreReport report = score(split, MONDAY.atTime(20, 0), stay("02T08:00", null), stay("02T16:00", "02T19:00"));
        assertEquals(15 - 3, report.points());
        assertEquals(1, report.stats().missingExits());
    }

    @Test
    void el_turno_de_noche_se_puntua_en_el_dia_en_que_empieza() {
        ScoreReport report = score(night, TUESDAY.atTime(12, 0), stay("02T21:58", "03T06:00"));
        ScoreReport.Day monday = report.days().getLast();
        assertEquals(MONDAY, monday.date());
        assertEquals(15, monday.points());
        assertEquals(LocalTime.of(6, 0), monday.exit());
        assertEquals(0, report.stats().absences());
        assertEquals(Status.PENDING, report.days().getFirst().status());  // tonight
    }

    @Test
    void entrar_pasada_la_medianoche_es_un_retraso_del_turno_de_ayer() {
        ScoreReport report = score(night, TUESDAY.atTime(12, 0), stay("03T00:30", "03T07:00"));
        ScoreReport.Day monday = report.days().getLast();
        assertEquals(MONDAY, monday.date());
        assertEquals(List.of("Retraso de 2 h 30 min (-25)", "Salida a su hora (+5)", "Horas extra después de las 06:00: 1 h (+10)"), monday.events());
    }

    @Test
    void el_turno_de_noche_no_es_falta_hasta_que_termina() {
        assertEquals(0, score(night, TUESDAY.atTime(5, 0)).stats().absences());
        assertEquals(1, score(night, TUESDAY.atTime(6, 1)).stats().absences());
    }

    @Test
    void en_una_rotacion_los_dias_libres_no_son_falta_y_trabajarlos_es_extraordinario() {
        Schedule rotation = new Schedule("R", "R", Schedule.Type.ROTATING, List.of(morning, night), List.of("M", "N", "-", "-"));
        ScoreReport report = calculator.calculate(employee, planWith(rotation),
                List.of(stay("02T06:00", "02T14:00"), stay("03T22:00", "04T06:00"), stay("05T10:00", "05T11:00"), stay("06T05:50", "06T14:00")),
                MONDAY.plusDays(4).atTime(20, 0));
        assertEquals(0, report.stats().absences());
        assertEquals(List.of(6, 5, 3, 2), report.days().stream().map(d -> d.date().getDayOfMonth()).toList());
        assertEquals(Status.EXTRAORDINARY, report.days().get(1).status());
        assertEquals(3, report.currentStreak());
    }

    @Test
    void entrar_justo_antes_de_medianoche_cuenta_para_el_turno_que_empieza_a_las_cero() {
        Shift midnight = new Shift("Z", "", List.of(slot(0, 8)));
        ScoreReport report = score(midnight, TUESDAY.atTime(12, 0), stay("02T00:00", "02T08:00"), stay("02T23:55", "03T08:00"));
        assertEquals(2, report.stats().onTime());
        assertEquals(0, report.stats().absences());
    }

    private ScoreReport score(Shift everyDay, LocalDateTime now, Attendance... attendances) {
        Schedule schedule = new Schedule("H", "H", Schedule.Type.ROTATING, List.of(everyDay), List.of(everyDay.code()));
        return calculator.calculate(employee, planWith(schedule), List.of(attendances), now);
    }

    private WorkPlan planWith(Schedule schedule) {
        ScheduleAssignment assignment = new ScheduleAssignment("1", schedule.id(), Assignee.employee("E1"), MONDAY, null);
        return new WorkPlan(employee, new WeekdayCalendar(), List.of(assignment), List.of(schedule), List.of());
    }

    private static TimeSlot slot(int start, int end) {
        return new TimeSlot(LocalTime.of(start, 0), LocalTime.of(end, 0));
    }

    /** Attendance in November 2026, from "ddTHH:mm" to "ddTHH:mm" (or null if there is no exit). */
    private static Attendance stay(String in, String out) {
        return new Attendance(record(in, AttendanceRecord.Type.IN), out == null ? null : record(out, AttendanceRecord.Type.OUT));
    }

    private static AttendanceRecord record(String moment, AttendanceRecord.Type type) {
        return new AttendanceRecord("E1", "B1", "", Instant.parse("2026-11-" + moment + ":00Z"), type);
    }
}
