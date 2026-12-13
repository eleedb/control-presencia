package software.ulpgc.employee.client.model;

import java.time.Duration;
import java.time.LocalTime;

/** A continuous stretch of work. If {@code end} is earlier than {@code start} it finishes on the following day. */
public record TimeSlot(LocalTime start, LocalTime end) {
    public long minutes() {
        long minutes = Duration.between(start, end).toMinutes();
        return end.isBefore(start) ? minutes + Duration.ofDays(1).toMinutes() : minutes;
    }
}
