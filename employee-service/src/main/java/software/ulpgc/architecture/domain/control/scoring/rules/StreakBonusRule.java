package software.ulpgc.architecture.domain.control.scoring.rules;

import software.ulpgc.architecture.domain.control.scoring.*;

/** Bonus every time the streak of consecutive on-time days reaches a multiple of {@code streakLength}. */
public class StreakBonusRule implements ScoringRule {
    private final ScoringPolicy policy;

    public StreakBonusRule(ScoringPolicy policy) {
        this.policy = policy;
    }

    @Override
    public void apply(WorkDay day, ScoringState state, DayScore score) {
        if (!score.has(Metric.ON_TIME) || state.streak() % policy.streakLength() != 0) return;
        score.add(policy.streakBonus(), "Racha de " + state.streak() + " días puntuales");
    }
}
