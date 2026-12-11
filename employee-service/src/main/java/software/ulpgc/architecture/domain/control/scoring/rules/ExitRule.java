package software.ulpgc.architecture.domain.control.scoring.rules;

import software.ulpgc.architecture.domain.control.scoring.*;
import software.ulpgc.architecture.model.ScoreReport.Status;

import java.time.Duration;

import static software.ulpgc.architecture.domain.control.scoring.ScoringPolicy.forMinutes;

/**
 * Exit on a working day: at the scheduled time or later adds points; earlier subtracts per minute;
 * if the day is over and no exit was recorded, it is penalized.
 */
public class ExitRule implements ScoringRule {
    private final ScoringPolicy policy;

    public ExitRule(ScoringPolicy policy) {
        this.policy = policy;
    }

    @Override
    public void apply(WorkDay day, ScoringState state, DayScore score) {
        if (!day.workday() || !day.hasEntry()) return;
        if (day.hasExit()) scoreExit(day, score);
        else if (day.past()) missingExit(score);
        else score.note("Pendiente de fichar salida");
    }

    private void scoreExit(WorkDay day, DayScore score) {
        if (!day.exit().isBefore(day.end())) {
            // if they came in after their end time they did not complete the workday, even if they leave late
            if (day.entry().isBefore(day.end())) score.add(policy.fullDayExit(), "Salida a su hora");
            return;
        }
        scoreEarlyExit(day, score);
    }

    private void scoreEarlyExit(WorkDay day, DayScore score) {
        long early = Duration.between(Times.latest(day.exit(), day.start()), day.end()).toMinutes();
        score.add(-forMinutes(early, policy.pointsPerHour()), "Salida anticipada (" + Times.format(early) + " antes)");
        score.count(Metric.EARLY_EXIT);
        score.mark(Status.INCOMPLETE);
    }

    private void missingExit(DayScore score) {
        score.add(policy.missingExit(), "No fichó la salida");
        score.count(Metric.MISSING_EXIT);
        score.mark(Status.INCOMPLETE);
    }
}
