package software.ulpgc.employee.client.model;

import java.time.Instant;

/** An attendance record (entry or exit) from an employee's history. */
public record AttendanceRecord(String employeeId, String buildingId, String buildingName, Instant ts, Type type) {
    public enum Type {
        IN, OUT
    }
}
