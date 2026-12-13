package software.ulpgc.architecture.domain.control.scoring;

import software.ulpgc.architecture.model.ScoreReport.Presence;
import software.ulpgc.architecture.model.schedule.WorkPeriod;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * What the rules need to know about a day to score it. A shift that passes midnight belongs to the day
 * on which it starts, which is why everything has date and time.
 *
 * @param periods what the employee had to work, in order; empty on a non-working day
 * @param stays   the time between each entry and its exit, in order
 * @param now     moment of the calculation
 */
public record WorkDay(LocalDate date, List<WorkPeriod> periods, List<WorkPeriod> stays, LocalDateTime now) {
    public WorkDay {
        periods = List.copyOf(periods);
        LocalDate lastDay = periods.isEmpty() ? date : periods.getLast().end().toLocalDate();
        stays = stays.stream()
                .map(s -> s.end() != null && s.end().toLocalDate().isAfter(lastDay) ? new WorkPeriod(s.start(), null) : s)
                .sorted(Comparator.comparing(WorkPeriod::start))
                .toList();
    }

    public boolean workday() {
        return !periods.isEmpty();
    }

    /** Whether the shift has a break (morning and afternoon, for example). */
    public boolean split() {
        return periods.size() > 1;
    }

    /** Start of the shift. Only on working days. */
    public LocalDateTime start() {
        return periods.getFirst().start();
    }

    /** End of the shift. Only on working days. */
    public LocalDateTime end() {
        return periods.getLast().end();
    }

    /** First entry, or null. */
    public LocalDateTime entry() {
        return stays.isEmpty() ? null : stays.getFirst().start();
    }

    /**
     * Latest exit, or null. In a split shift going out for the break is not the exit of the day:
     * there is none while they have come back in or still have time to do so.
     */
    public LocalDateTime exit() {
        LocalDateTime last = stays.stream().map(WorkPeriod::end).filter(Objects::nonNull)
                .max(Comparator.naturalOrder()).orElse(null);
        if (last == null || !split()) return last;
        boolean cameBack = stays.getLast().end() == null;
        boolean onBreak = !over() && last.isBefore(end());
        return cameBack || onBreak ? null : last;
    }

    public boolean hasEntry() {
        return entry() != null;
    }

    public boolean hasExit() {
        return exit() != null;
    }

    /** Whether the last day of the shift is before today. */
    public boolean past() {
        return now.toLocalDate().isAfter(workday() ? end().toLocalDate() : date);
    }

    /** Whether the end time of the shift has passed. */
    public boolean over() {
        return workday() && now.isAfter(end());
    }

    /** Whether they were there, or null if the shift has not started or it is a rest day. */
    public Presence presence() {
        if (hasEntry()) return stays.getLast().end() == null && (past() || over()) ? Presence.PENDING_EXIT : Presence.PRESENT;
        return workday() && now.isAfter(start()) ? Presence.ABSENT : null;
    }

    /** Time between each entry and its exit. If they are still at work it counts until now; a forgotten exit counts nothing. */
    public long workedMinutes() {
        Duration worked = Duration.ZERO;
        for (WorkPeriod stay : stays) {
            boolean stillIn = stay == stays.getLast() && !past() && now.isAfter(stay.start());
            LocalDateTime until = stay.end() != null ? stay.end() : stillIn ? now : stay.start();
            worked = worked.plus(Duration.between(stay.start(), until));
        }
        return worked.toMinutes();
    }

    /** Scheduled time until now. */
    public long expectedMinutes() {
        return workday() ? scheduledMinutes(start(), now) : 0;
    }

    /** Minutes that had to be worked between the two moments; breaks do not count. */
    public long scheduledMinutes(LocalDateTime from, LocalDateTime to) {
        return periods.stream()
                .map(p -> Duration.between(Times.latest(from, p.start()), Times.earliest(to, p.end())))
                .filter(Duration::isPositive)
                .reduce(Duration.ZERO, Duration::plus)
                .toMinutes();
    }
}
