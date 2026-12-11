package software.ulpgc.architecture.model;

import java.time.Instant;

/** An attendance record (entry or exit) received from the tracking-service. */
public record AttendanceRecord(String employeeId, String buildingId, String buildingName, Instant ts, Type type) {
    public enum Type {
        IN, OUT
    }
}
