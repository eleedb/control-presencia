package software.ulpgc.architecture.model.schedule;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * On-call duty of an employee (guardia), apart from their schedule.
 * It has full dates, so it can last 24 hours or a whole weekend.
 */
public record OnCallDuty(String id, String employeeId, Type type, LocalDateTime start, LocalDateTime end) {
    public enum Type {
        /** The employee stays at the workplace (guardia presencial). */
        ON_SITE,
        /** The employee must be reachable, but only goes if called (guardia localizada). */
        REACHABLE
    }

    public Duration duration() {
        return Duration.between(start, end);
    }
}
