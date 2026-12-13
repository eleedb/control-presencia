package software.ulpgc.architecture.model.schedule;

import java.time.LocalDateTime;

/**
 * A stretch of work with its dates: either a {@link TimeSlot} that has to be worked on a specific day,
 * or the time between an entry and its exit. {@code end} is null if the exit has not been recorded.
 */
public record WorkPeriod(LocalDateTime start, LocalDateTime end) {
}
