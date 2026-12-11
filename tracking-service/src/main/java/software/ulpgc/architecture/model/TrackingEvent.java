package software.ulpgc.architecture.model;

import java.time.Instant;

/** An already validated attendance record, ready to be published. */
public record TrackingEvent(Instant ts, Building building, Employee employee, Type type) {
    public enum Type {
        IN, OUT
    }
}
