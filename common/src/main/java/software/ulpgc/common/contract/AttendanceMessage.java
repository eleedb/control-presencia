package software.ulpgc.common.contract;

import software.ulpgc.common.error.InvalidDataException;

import java.time.Instant;

/**
 * Contract of the attendance message that tracking-service publishes to ActiveMQ and employee-service consumes.
 * Because it is defined in one place, if the format changes the compiler flags both sides.
 * Entries and exits go to different queues ({@link #ENTRIES_QUEUE} and {@link #EXITS_QUEUE}).
 */
public record AttendanceMessage(Instant ts, BuildingRef building, EmployeeRef employee, AttendanceType type) {
    public static final String ENTRIES_QUEUE = "attendance.entries";
    public static final String EXITS_QUEUE = "attendance.exits";

    public record BuildingRef(String id, String name) {
    }

    public record EmployeeRef(String id, String name, String surname) {
    }

    /** Checks that the message carries all the required data. */
    public AttendanceMessage requireComplete() {
        if (ts == null || type == null || building == null || building.id() == null
                || employee == null || employee.id() == null)
            throw new InvalidDataException("Mensaje de fichaje incompleto");
        return this;
    }
}
