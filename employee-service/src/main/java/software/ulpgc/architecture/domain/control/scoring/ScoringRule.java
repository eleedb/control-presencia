package software.ulpgc.architecture.domain.control.scoring;

/**
 * A rule of the points system. Each rule decides by itself whether it applies to the day
 * and adds its points, explanations, status and metrics to {@link DayScore}.
 * <p>
 * To add a new rule, implement this interface and register it in
 * {@link ScoreCalculator#standard}: the calculation does not change (open/closed principle).
 */
@FunctionalInterface
public interface ScoringRule {
    void apply(WorkDay day, ScoringState state, DayScore score);
}
