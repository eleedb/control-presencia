package software.ulpgc.architecture.domain.control.scoring.rules;

import software.ulpgc.architecture.domain.control.scoring.*;

import java.time.Duration;
import java.time.LocalDateTime;

import static software.ulpgc.architecture.domain.control.scoring.ScoringPolicy.forMinutes;

/**
 * Overtime on a working day: the time worked before the start time
 * and after the end time adds {@code pointsPerHour} per hour.
 */
public class OvertimeRule implements ScoringRule {
    private final ScoringPolicy policy;

    public OvertimeRule(ScoringPolicy policy) {
        this.policy = policy;
    }

    @Override
    public void apply(WorkDay day, ScoringState state, DayScore score) {
        if (!day.workday() || !day.hasEntry()) return;
        if (day.entry().isBefore(day.start())) {
            earlyEntry(day, score);
        }
        if (day.hasExit() && !day.exit().isBefore(day.end())) {
            add(score, Duration.between(Times.latest(day.entry(), day.end()), day.exit()).toMinutes(), "después de las " + day.end().toLocalTime());
        }
    }

    private void earlyEntry(WorkDay day, DayScore score) {
        LocalDateTime until = day.hasExit() ? Times.earliest(day.exit(), day.start()) : day.start();
        add(score, Duration.between(day.entry(), until).toMinutes(), "antes de las " + day.start().toLocalTime());
    }

    private void add(DayScore score, long minutes, String when) {
        if (minutes <= 0) return;
        score.add(forMinutes(minutes, policy.pointsPerHour()), "Horas extra " + when + ": " + Times.format(minutes));
        score.count(Metric.OVERTIME_MINUTES, minutes);
    }
}
