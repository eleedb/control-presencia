package software.ulpgc.architecture.domain.control.scoring.rules;

import software.ulpgc.architecture.domain.control.scoring.*;
import software.ulpgc.architecture.model.ScoreReport.Status;

import java.time.Duration;

import static software.ulpgc.architecture.domain.control.scoring.ScoringPolicy.forMinutes;

/**
 * Entry on a working day. Within the tolerance it is on time and extends the streak;
 * later it is a late arrival that subtracts per minute (counted from the start time) and breaks the streak.
 */
public class PunctualityRule implements ScoringRule {
    private final ScoringPolicy policy;

    public PunctualityRule(ScoringPolicy policy) {
        this.policy = policy;
    }

    @Override
    public void apply(WorkDay day, ScoringState state, DayScore score) {
        if (!day.workday() || !day.hasEntry()) return;
        if (!day.entry().isAfter(day.start().plus(policy.tolerance()))) {
            scoreOnTimeEntry(state, score);
        } else {
            scoreLateEntry(day, state, score);
        }
    }

    private void scoreLateEntry(WorkDay day, ScoringState state, DayScore score) {
        long delay = Duration.between(day.start(), Times.earliest(day.entry(), day.end())).toMinutes();
        score.add(-forMinutes(delay, policy.pointsPerHour()), "Retraso de " + Times.format(delay));
        score.count(Metric.LATE_ARRIVAL);
        score.mark(Status.LATE);
        state.breakStreak();
    }

    private void scoreOnTimeEntry(ScoringState state, DayScore score) {
        score.add(policy.onTimeEntry(), "Entrada puntual");
        score.count(Metric.ON_TIME);
        score.mark(Status.ON_TIME);
        state.extendStreak();
    }
}
