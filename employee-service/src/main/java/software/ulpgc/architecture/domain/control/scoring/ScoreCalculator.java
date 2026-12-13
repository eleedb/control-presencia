package software.ulpgc.architecture.domain.control.scoring;

import software.ulpgc.architecture.domain.control.scoring.rules.*;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.Level;
import software.ulpgc.architecture.model.ScoreReport;
import software.ulpgc.architecture.model.ScoreReport.Day;
import software.ulpgc.architecture.model.ScoreReport.Presence;
import software.ulpgc.architecture.model.ScoreReport.Status;

import java.time.*;
import java.util.*;

/**
 * Calculates an employee's score from their {@link WorkPlan} and their attendances (each entry with its exit).
 * <p>
 * The score is not stored: it is always recalculated from the history, so changing the rules
 * or the {@link ScoringPolicy} also applies to the past. This calculation only walks the days from the
 * start date until today and adds up what the {@link ScoringRule}s decide; what each situation is worth
 * lives in each rule. The score never goes below 0.
 */
public class ScoreCalculator {
    private final List<ScoringRule> rules;
    private final ZoneId zone;

    public ScoreCalculator(List<ScoringRule> rules, ZoneId zone) {
        this.rules = List.copyOf(rules);
        this.zone = zone;
    }

    /** The system rules in the order they are applied. */
    public static ScoreCalculator standard(ScoringPolicy policy, ZoneId zone) {
        return new ScoreCalculator(List.of(
                new AbsenceRule(policy),
                new PunctualityRule(policy),
                new StreakBonusRule(policy),
                new BreakRule(policy),
                new ExitRule(policy),
                new OvertimeRule(policy),
                new ExtraordinaryShiftRule(policy)
        ), zone);
    }

    public ScoreReport calculate(Employee employee, WorkPlan plan, List<Attendance> attendances, LocalDateTime now) {
        AttendanceTimeline timeline = new AttendanceTimeline(attendances, plan, zone);
        ScoringState state = new ScoringState();
        ScoreTotals totals = new ScoreTotals();
        List<Day> days = new ArrayList<>();
        int points = 0;
        for (LocalDate date = firstDay(employee, timeline); !date.isAfter(now.toLocalDate()); date = date.plusDays(1)) {
            WorkDay day = workDay(plan, date, timeline, now);
            if (date.isBefore(employee.since())) {
                if (day.hasEntry()) days.add(beforeStart(day));
                continue;
            }
            String excuse = plan.excuseOn(date);
            if (!day.workday() && !day.hasEntry()) {
                if (!excuse.isEmpty()) days.add(justified(day, excuse));
                continue;
            }
            DayScore score = scoreDay(day, state);
            if (!excuse.isEmpty()) score.note("Justificado: " + excuse);
            totals.add(day, score);
            int before = points;
            points = Math.max(0, points + score.points());
            days.add(report(day, score.status(), points - before, score.events()));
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

    private static WorkDay workDay(WorkPlan plan, LocalDate date, AttendanceTimeline timeline, LocalDateTime now) {
        return new WorkDay(date, plan.periodsOn(date), timeline.attendedOn(date), now);
    }

    private static Day report(WorkDay day, Status status, int points, List<String> events) {
        return new Day(day.date(), timeOf(day.entry()), timeOf(day.exit()), status, points, events,
                day.presence(), day.workedMinutes(), day.expectedMinutes());
    }

    /** They did not come, but they did not have to: it is not an absence and it does not break the streak. */
    private static Day justified(WorkDay day, String reason) {
        return new Day(day.date(), null, null, Status.JUSTIFIED, 0, List.of("Justificado: " + reason), Presence.ABSENT, 0, 0);
    }

    /** Records earlier than the start date are shown, but they neither score nor count as presence. */
    private static Day beforeStart(WorkDay day) {
        return new Day(day.date(), timeOf(day.entry()), timeOf(day.exit()), Status.NOT_WORKDAY, 0,
                List.of("Anterior a la fecha de alta: no puntúa"), null, 0, 0);
    }

    private static LocalTime timeOf(LocalDateTime moment) {
        return moment == null ? null : moment.toLocalTime();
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
