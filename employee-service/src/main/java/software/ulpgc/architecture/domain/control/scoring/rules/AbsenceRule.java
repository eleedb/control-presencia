package software.ulpgc.architecture.domain.control.scoring.rules;

import software.ulpgc.architecture.domain.control.scoring.*;
import software.ulpgc.architecture.model.ScoreReport.Status;

/** Working day without entry: an absence if the workday is over; otherwise it stays pending. */
public class AbsenceRule implements ScoringRule {
    private final ScoringPolicy policy;

    public AbsenceRule(ScoringPolicy policy) {
        this.policy = policy;
    }

    @Override
    public void apply(WorkDay day, ScoringState state, DayScore score) {
        if (!day.workday() || day.hasEntry()) return;
        if (day.over()) {
            score.add(policy.absence(), "Falta");
            score.count(Metric.ABSENCE);
            score.mark(Status.ABSENT);
            state.breakStreak();
        } else {
            score.note("Pendiente de fichar entrada");
            score.mark(Status.PENDING);
        }
    }
}
