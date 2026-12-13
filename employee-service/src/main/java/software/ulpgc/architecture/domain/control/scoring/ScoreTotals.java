package software.ulpgc.architecture.domain.control.scoring;

import software.ulpgc.architecture.model.ScoreReport.Stats;

import java.util.EnumMap;
import java.util.Map;

/** Adds up the metrics of each day for the report statistics. */
final class ScoreTotals {
    private final Map<Metric, Long> totals = new EnumMap<>(Metric.class);
    private int workedDays;
    private long workedMinutes;
    private long expectedMinutes;

    void add(WorkDay day, DayScore score) {
        if (day.hasEntry()) workedDays++;
        workedMinutes += day.workedMinutes();
        expectedMinutes += day.expectedMinutes();
        score.metrics().forEach((metric, amount) -> totals.merge(metric, amount, Long::sum));
    }

    Stats toStats() {
        return new Stats(workedDays,
                (int) total(Metric.ON_TIME), (int) total(Metric.LATE_ARRIVAL), (int) total(Metric.ABSENCE),
                (int) total(Metric.EARLY_EXIT), (int) total(Metric.MISSING_EXIT), (int) total(Metric.EXTRAORDINARY_DAY),
                total(Metric.OVERTIME_MINUTES), total(Metric.EXTRAORDINARY_MINUTES),
                workedMinutes, expectedMinutes);
    }

    private long total(Metric metric) {
        return totals.getOrDefault(metric, 0L);
    }
}
