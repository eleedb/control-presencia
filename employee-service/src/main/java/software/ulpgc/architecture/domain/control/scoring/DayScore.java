package software.ulpgc.architecture.domain.control.scoring;

import software.ulpgc.architecture.model.ScoreReport.Status;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Collects what the rules decide about a day: points, explanation, status and metrics. */
public final class DayScore {
    private int points;
    private Status status;
    private final List<String> events = new ArrayList<>();
    private final Map<Metric, Long> metrics = new EnumMap<>(Metric.class);

    /** Adds (or subtracts) points and explains it in the daily detail. */
    public void add(int points, String description) {
        this.points += points;
        events.add(description + " (" + (points >= 0 ? "+" : "") + points + ")");
    }

    /** Adds an explanation without points. */
    public void note(String description) {
        events.add(description);
    }

    /** Sets the status of the day unless it already has one with higher priority (see {@link Status}). */
    public void mark(Status status) {
        if (this.status == null || status.compareTo(this.status) > 0) this.status = status;
    }

    public void count(Metric metric) {
        count(metric, 1);
    }

    public void count(Metric metric, long amount) {
        metrics.merge(metric, amount, Long::sum);
    }

    public boolean has(Metric metric) {
        return metrics.containsKey(metric);
    }

    public int points() {
        return points;
    }

    public Status status() {
        return status == null ? Status.PENDING : status;
    }

    public List<String> events() {
        return List.copyOf(events);
    }

    public Map<Metric, Long> metrics() {
        return Map.copyOf(metrics);
    }
}
