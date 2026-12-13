package software.ulpgc.architecture.domain.control.scoring.rules;

import software.ulpgc.architecture.domain.control.scoring.*;
import software.ulpgc.architecture.model.ScoreReport.Status;

import software.ulpgc.architecture.model.schedule.WorkPeriod;

import java.util.List;

import static software.ulpgc.architecture.domain.control.scoring.ScoringPolicy.forMinutes;

/**
 * Break of a split shift: leaving for it early or coming back late (beyond the tolerance) subtracts per minute,
 * and not recording the exit is penalized as at the end of the day. Working during the break adds nothing.
 */
public class BreakRule implements ScoringRule {
    private final ScoringPolicy policy;

    public BreakRule(ScoringPolicy policy) {
        this.policy = policy;
    }

    @Override
    public void apply(WorkDay day, ScoringState state, DayScore score) {
        if (!day.split()) return;
        List<WorkPeriod> stays = day.stays();
        for (int i = 0; i + 1 < stays.size(); i++) {
            if (stays.get(i).end() == null) missingExit(score);
            else absence(day.scheduledMinutes(stays.get(i).end(), stays.get(i + 1).start()), score);
        }
    }

    private void absence(long minutes, DayScore score) {
        if (minutes <= policy.tolerance().toMinutes()) return;
        score.add(-forMinutes(minutes, policy.pointsPerHour()), "Ausencia durante la jornada de " + Times.format(minutes));
        score.mark(Status.INCOMPLETE);
    }

    private void missingExit(DayScore score) {
        score.add(policy.missingExit(), "No fichó la salida al descanso");
        score.count(Metric.MISSING_EXIT);
        score.mark(Status.INCOMPLETE);
    }
}
