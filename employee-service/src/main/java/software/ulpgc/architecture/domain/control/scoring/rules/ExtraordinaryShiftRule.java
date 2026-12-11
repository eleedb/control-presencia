package software.ulpgc.architecture.domain.control.scoring.rules;

import software.ulpgc.architecture.domain.control.scoring.*;
import software.ulpgc.architecture.model.ScoreReport.Status;

import java.time.Duration;

import static software.ulpgc.architecture.domain.control.scoring.ScoringPolicy.forMinutes;

/**
 * Work on a non-working day (extraordinary shift): each hour between entry and exit
 * adds {@code extraordinaryPointsPerHour}. Without an exit record it scores nothing. It is never an absence and never breaks the streak.
 */
public class ExtraordinaryShiftRule implements ScoringRule {
    private final ScoringPolicy policy;

    public ExtraordinaryShiftRule(ScoringPolicy policy) {
        this.policy = policy;
    }

    @Override
    public void apply(WorkDay day, ScoringState state, DayScore score) {
        if (day.workday() || !day.hasEntry()) return;
        if (day.hasExit()) {
            scoreExtraordinaryShift(day, score);
        } else if (day.past()) {
            scoreIncompletedExtraordinaryShift(score);
        } else {
            scorePendingExtraordinaryShift(score);
        }
    }

    private static void scorePendingExtraordinaryShift(DayScore score) {
        score.note("Jornada extraordinaria: pendiente de fichar salida");
        score.mark(Status.PENDING);
    }

    private static void scoreIncompletedExtraordinaryShift(DayScore score) {
        score.note("No fichó la salida: la jornada extraordinaria no puntúa");
        score.mark(Status.INCOMPLETE);
    }

    private void scoreExtraordinaryShift(WorkDay day, DayScore score) {
        long minutes = Duration.between(day.entry(), day.exit()).toMinutes();
        score.add(forMinutes(minutes, policy.extraordinaryPointsPerHour()),
                "Jornada extraordinaria de " + Times.format(minutes));
        score.count(Metric.EXTRAORDINARY_DAY);
        score.count(Metric.EXTRAORDINARY_MINUTES, minutes);
        score.mark(Status.EXTRAORDINARY);
    }
}
