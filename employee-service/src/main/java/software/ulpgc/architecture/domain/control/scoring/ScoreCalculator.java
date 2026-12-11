package software.ulpgc.architecture.domain.control.scoring;

import software.ulpgc.architecture.domain.control.scoring.rules.*;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.Level;
import software.ulpgc.architecture.model.ScoreReport;
import software.ulpgc.architecture.model.ScoreReport.Day;
import software.ulpgc.architecture.model.ScoreReport.Status;

import java.time.*;
import java.util.*;

/**
 * Calculates an employee's score from their attendances (each entry with its exit).
 * <p>
 * The score is not stored: it is always recalculated from the history, so changing the rules
 * or the {@link ScoringPolicy} also applies to the past. This calculation only walks the days from the
 * start date until today and adds up what the {@link ScoringRule}s decide; what each situation is worth
 * lives in each rule. The score never goes below 0.
 */
public class ScoreCalculator {
    private final List<ScoringRule> rules;
    private final WorkCalendar calendar;
    private final ZoneId zone;

    public ScoreCalculator(List<ScoringRule> rules, WorkCalendar calendar, ZoneId zone) {
        this.rules = List.copyOf(rules);
        this.calendar = calendar;
        this.zone = zone;
    }

    /** The system rules in the order they are applied. */
    public static ScoreCalculator standard(ScoringPolicy policy, WorkCalendar calendar, ZoneId zone) {
        return new ScoreCalculator(List.of(
                new AbsenceRule(policy),
                new PunctualityRule(policy),
                new StreakBonusRule(policy),
                new ExitRule(policy),
                new OvertimeRule(policy),
                new ExtraordinaryShiftRule(policy)
        ), calendar, zone);
    }

    public ScoreReport calculate(Employee employee, List<Attendance> attendances, LocalDateTime now) {
        AttendanceTimeline timeline = new AttendanceTimeline(attendances, zone);
        ScoringState state = new ScoringState();
        ScoreTotals totals = new ScoreTotals();
        List<Day> days = new ArrayList<>();
        int points = 0;
        for (LocalDate date = firstDay(employee, timeline); !date.isAfter(now.toLocalDate()); date = date.plusDays(1)) {
            LocalTime entry = timeline.entry(date);
            LocalTime exit = timeline.exit(date);
            if (date.isBefore(employee.since())) {
                checkRecords(timeline, date, days, entry, exit);
                continue;
            }
            boolean workday = calendar.isWorkday(date);
            if (!workday && !timeline.hasRecords(date)) continue;
            WorkDay day = workDay(employee, date, entry, exit, workday, now);
            DayScore score = scoreDay(day, state);
            totals.add(day, score);
            int before = points;
            points = Math.max(0, points + score.points());
            days.add(new Day(date, entry, exit, score.status(), points - before, score.events()));
        }
        Collections.reverse(days); // newest first
        return report(employee, points, state.streak(), totals, days);
    }

    /** Applies every rule to the day. */
    private DayScore scoreDay(WorkDay day, ScoringState state) {
        DayScore score = new DayScore();
        rules.forEach(rule -> rule.apply(day, state, score));
        return score;
    }

    private static void checkRecords(AttendanceTimeline timeline, LocalDate date, List<Day> days, LocalTime entry, LocalTime exit) {
        if (timeline.hasRecords(date))
            days.add(new Day(date, entry, exit, Status.NOT_WORKDAY, 0, List.of("Anterior a la fecha de alta: no puntúa")));
    }

    private static WorkDay workDay(Employee employee, LocalDate date, LocalTime entry, LocalTime exit,
                                   boolean workday, LocalDateTime now) {
        boolean past = date.isBefore(now.toLocalDate());
        boolean over = past || now.toLocalTime().isAfter(employee.endTime());
        return new WorkDay(date, entry, exit, employee.startTime(), employee.endTime(), workday, past, over);
    }

    private static ScoreReport report(Employee employee, int points, int streak, ScoreTotals totals, List<Day> days) {
        Level level = Level.of(points);
        Level next = level.next();
        return new ScoreReport(employee.id(), employee.fullName(), points, level.label,
                next == null ? null : next.label, next == null ? 0 : next.minPoints - points,
                streak, totals.toStats(), days);
    }

    /** Start at the start date, or earlier if there are older records (shown without points). */
    private static LocalDate firstDay(Employee employee, AttendanceTimeline timeline) {
        return timeline.firstDate().filter(d -> d.isBefore(employee.since())).orElse(employee.since());
    }
}
