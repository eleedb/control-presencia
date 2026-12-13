package software.ulpgc.architecture.model.schedule;

import software.ulpgc.common.error.InvalidDataException;

import java.time.Duration;
import java.time.LocalTime;

/**
 * A continuous stretch of work (tramo). If {@code end} is earlier than {@code start} the slot
 * finishes on the following day: 22:00-06:00 lasts 8 hours and 16:00-00:00 ends at midnight.
 */
public record TimeSlot(LocalTime start, LocalTime end) {
    public TimeSlot {
        if (start == null || end == null) throw new InvalidDataException("El tramo necesita hora de inicio y de fin");
        if (start.equals(end)) throw new InvalidDataException("El tramo no puede empezar y terminar a la misma hora: " + start);
    }

    public boolean endsNextDay() {
        return end.isBefore(start);
    }

    public Duration duration() {
        Duration duration = Duration.between(start, end);
        return endsNextDay() ? duration.plusDays(1) : duration;
    }
}
