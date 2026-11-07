package software.ulpgc.architecture.model;

import java.time.Instant;

public record TrackingEvent(Instant ts, Building building, Employee employee, Type type) implements Event {
    public enum Type {
        In, Out
    }
}
