package software.ulpgc.architecture.control.scoring;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.domain.control.scoring.ScoringRule;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.domain.control.scoring.WorkPlan;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.ScoreReport;
import software.ulpgc.architecture.model.ScoreReport.Status;

import java.time.*;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Schedule 8:00–14:00 Monday to Friday; 10 points per hour on working days and 20 on non-working days. */
class ScoreCalculatorTest {
    private static final ZoneId ZONE = ZoneId.of("Atlantic/Canary");
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);
    private static final LocalDate SATURDAY = MONDAY.plusDays(5);
    private final ScoreCalculator calculator = ScoreCalculator.standard(ScoringPolicy.standard(), ZONE);
    private final Employee employee = new Employee("E1", "Ana", "Pérez", "Dev",
            LocalTime.of(8, 0), LocalTime.of(14, 0), MONDAY, true);

    @Test
    void el_horario_por_defecto_es_de_8_a_14() {
        Employee e = new Employee("E2", "Luis", "", "", null, null, MONDAY, true);
        assertEquals(LocalTime.of(8, 0), e.startTime());
        assertEquals(LocalTime.of(14, 0), e.endTime());
    }

    @Test
    void puntual_y_jornada_completa_suma_15() {
        ScoreReport report = calculate(day(MONDAY, "08:03", "14:00"), MONDAY.atTime(20, 0));
        assertEquals(15, report.points());
        assertEquals(Status.ON_TIME, report.days().getFirst().status());
        assertEquals(1, report.stats().onTime());
        assertEquals(0, report.stats().overtimeMinutes());
    }

    @Test
    void entrar_antes_y_salir_despues_cuenta_como_horas_extra() {
        // +10 on time, +5 exit, +10 (1 h early) +5 (30 min later)
        ScoreReport report = calculate(day(MONDAY, "07:00", "14:30"), MONDAY.atTime(20, 0));
        assertEquals(30, report.points());
        assertEquals(90, report.stats().overtimeMinutes());
        assertEquals(Status.ON_TIME, report.days().getFirst().status());
    }

    @Test
    void una_hora_de_retraso_resta_lo_mismo_que_suma_una_hora_extra() {
        // Enters at 9 and leaves at 15: -10 for being late, +10 for the extra hour, +5 for leaving on time
        ScoreReport report = calculate(day(MONDAY, "09:00", "15:00"), MONDAY.atTime(20, 0));
        ScoreReport.Day day = report.days().getFirst();
        assertEquals(5, report.points());
        assertEquals(Status.LATE, day.status());
        assertEquals(1, report.stats().lateArrivals());
        assertEquals(60, report.stats().overtimeMinutes());
        assertTrue(day.events().stream().anyMatch(e -> e.startsWith("Retraso de 1 h") && e.endsWith("(-10)")));
        assertTrue(day.events().stream().anyMatch(e -> e.startsWith("Horas extra") && e.endsWith("(+10)")));
    }

    @Test
    void el_retraso_resta_en_proporcion_a_los_minutos() {
        List<Attendance> records = new ArrayList<>(day(MONDAY, "08:00", "14:00"));    // +15
        records.addAll(day(MONDAY.plusDays(1), "08:30", "14:00"));                         // -5 +5 = 15
        records.addAll(day(MONDAY.plusDays(2), "10:00", "14:00"));                         // -20 +5 = 0
        ScoreReport report = calculate(records, MONDAY.plusDays(2).atTime(20, 0));
        assertEquals(0, report.points());
        assertEquals(2, report.stats().lateArrivals());
        assertEquals(0, report.currentStreak());
    }

    @Test
    void la_tolerancia_de_5_minutos_no_cuenta_como_retraso() {
        ScoreReport report = calculate(day(MONDAY, "08:05", "14:00"), MONDAY.atTime(20, 0));
        assertEquals(Status.ON_TIME, report.days().getFirst().status());
        assertEquals(0, report.stats().lateArrivals());
    }

    @Test
    void salida_anticipada_resta_por_minuto_y_sin_salida_penaliza() {
        List<Attendance> records = new ArrayList<>(day(MONDAY, "08:00", "14:00"));    // 15
        records.addAll(day(MONDAY.plusDays(1), "08:00", "13:00"));                         // +10 -10 = 15
        records.addAll(day(MONDAY.plusDays(2), "08:00", null));                            // +10 -3 = 22
        ScoreReport report = calculate(records, MONDAY.plusDays(3).atTime(7, 0));
        assertEquals(22, report.points());
        assertEquals(1, report.stats().earlyExits());
        assertEquals(1, report.stats().missingExits());
        assertEquals(Status.PENDING, report.days().getFirst().status());
    }

    @Test
    void la_falta_resta_pero_nunca_baja_de_cero() {
        List<Attendance> records = day(MONDAY, "08:00", "14:00");                     // +15
        ScoreReport report = calculate(records, MONDAY.plusDays(1).atTime(15, 0));          // Tuesday: absence -20
        assertEquals(0, report.points());
        assertEquals(1, report.stats().absences());
        assertEquals(Status.ABSENT, report.days().getFirst().status());
    }

    @Test
    void trabajar_en_dia_no_laborable_es_jornada_extraordinaria() {
        ScoreReport report = calculate(day(SATURDAY, "10:00", "14:00"), SATURDAY.atTime(20, 0));
        ScoreReport.Day saturday = report.days().getFirst();
        assertEquals(SATURDAY, saturday.date());
        assertEquals(Status.EXTRAORDINARY, saturday.status());
        assertEquals(80, saturday.points());                       // 4 h x 20
        assertEquals(1, report.stats().extraordinaryDays());
        assertEquals(240, report.stats().extraordinaryMinutes());
    }

    @Test
    void la_jornada_extraordinaria_puntua_mas_que_las_horas_extra_ordinarias() {
        ScoreReport weekday = calculate(day(MONDAY, "08:00", "18:00"), MONDAY.atTime(20, 0));    // 4 extra hours
        ScoreReport weekend = calculate(day(SATURDAY, "08:00", "12:00"), SATURDAY.atTime(20, 0)); // 4 h on Saturday
        int weekdayOvertime = weekday.days().getFirst().points() - 15;  // without on-time entry and exit points
        int weekendOvertime = weekend.days().getFirst().points();
        assertEquals(40, weekdayOvertime);
        assertEquals(80, weekendOvertime);
    }

    @Test
    void jornada_extraordinaria_sin_salida_no_puntua_ni_rompe_la_racha() {
        List<Attendance> records = new ArrayList<>();
        for (int i = 0; i < 4; i++) records.addAll(day(MONDAY.plusDays(i), "08:00", "14:00"));
        records.addAll(day(SATURDAY, "09:00", null));
        records.addAll(day(MONDAY.plusDays(7), "08:00", "14:00"));      // next Monday
        ScoreReport report = calculate(records, MONDAY.plusDays(7).atTime(20, 0));
        // Friday without records = absence and breaks the streak; Saturday without exit adds nothing
        assertEquals(Status.INCOMPLETE, report.days().stream().filter(d -> d.date().equals(SATURDAY)).findFirst().orElseThrow().status());
        assertEquals(1, report.currentStreak());
    }

    @Test
    void racha_de_cinco_dias_puntuales_da_bonus() {
        List<Attendance> records = new ArrayList<>();
        for (int i = 0; i < 5; i++) records.addAll(day(MONDAY.plusDays(i), "08:00", "14:00"));
        ScoreReport report = calculate(records, MONDAY.plusDays(4).atTime(18, 0));
        assertEquals(5 * 15 + 20, report.points());
        assertEquals(5, report.currentStreak());
    }

    @Test
    void el_fin_de_semana_sin_fichajes_no_cuenta_como_falta() {
        ScoreReport report = calculate(day(MONDAY, "08:00", "14:00"), MONDAY.plusDays(6).atTime(12, 0)); // Sunday
        assertEquals(4, report.stats().absences()); // Tuesday to Friday
        assertTrue(report.days().stream().noneMatch(d -> d.date().getDayOfWeek() == DayOfWeek.SATURDAY));
    }

    @Test
    void el_nivel_depende_de_los_puntos() {
        List<Attendance> records = new ArrayList<>();
        LocalDate d = MONDAY;
        for (int i = 0; i < 10; i++, d = d.plusDays(1)) {
            while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) d = d.plusDays(1);
            records.addAll(day(d, "08:00", "14:00"));
        }
        ScoreReport report = calculate(records, d.minusDays(1).atTime(23, 0));
        assertEquals(10 * 15 + 2 * 20, report.points());
        assertEquals("Plata", report.level());
        assertEquals("Oro", report.nextLevel());
        assertEquals(250 - 190, report.pointsToNextLevel());
    }

    @Test
    void un_festivo_no_es_falta_y_trabajarlo_es_jornada_extraordinaria() {
        LocalDate holiday = MONDAY.plusDays(1);
        WorkPlan withHoliday = basePlan(new WeekdayCalendar(java.util.Set.of(holiday)));
        List<Attendance> records = new ArrayList<>(day(MONDAY, "08:00", "14:00"));
        records.addAll(day(holiday, "09:00", "11:00"));
        ScoreReport report = calculator.calculate(employee, withHoliday, records, holiday.atTime(20, 0));
        assertEquals(0, report.stats().absences());
        assertEquals(Status.EXTRAORDINARY, report.days().getFirst().status());
        assertEquals(15 + 40, report.points());
    }

    @Test
    void se_pueden_anadir_reglas_sin_modificar_el_calculo() {
        ScoringRule mondayBonus = (day, state, score) -> {
            if (day.hasEntry() && day.date().getDayOfWeek() == DayOfWeek.MONDAY) score.add(1, "Bonus de lunes");
        };
        ScoreCalculator custom = new ScoreCalculator(List.of(mondayBonus), ZONE);
        ScoreReport report = custom.calculate(employee, basePlan(new WeekdayCalendar()), day(MONDAY, "08:00", "14:00"), MONDAY.atTime(20, 0));
        assertEquals(1, report.points());
        assertEquals(List.of("Bonus de lunes (+1)"), report.days().getFirst().events());
    }

    private WorkPlan basePlan(WeekdayCalendar calendar) {
        return new WorkPlan(employee, calendar, List.of(), List.of(), List.of());
    }

    private ScoreReport calculate(List<Attendance> records, LocalDateTime now) {
        return calculator.calculate(employee, basePlan(new WeekdayCalendar()), records, now);
    }

    /** One attendance: the entry and, if {@code out} is not null, its exit. */
    private List<Attendance> day(LocalDate date, String in, String out) {
        return List.of(new Attendance(record(date, in, AttendanceRecord.Type.IN),
                out == null ? null : record(date, out, AttendanceRecord.Type.OUT)));
    }

    private AttendanceRecord record(LocalDate date, String time, AttendanceRecord.Type type) {
        Instant ts = date.atTime(LocalTime.parse(time)).atZone(ZONE).toInstant();
        return new AttendanceRecord("E1", "B1", "Informática", ts, type);
    }
}
