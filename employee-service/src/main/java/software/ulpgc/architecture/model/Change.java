package software.ulpgc.architecture.model;

import java.time.Instant;

/** A modification made by the administrator, kept for traceability. {@code details} is meant to be read by a person. */
public record Change(Instant ts, Entity entity, String entityId, Action action, String details) {
    public enum Entity {
        EMPLOYEE, SCHEDULE, GROUP, ASSIGNMENT
    }

    public enum Action {
        CREATED, UPDATED, DELETED
    }
}
