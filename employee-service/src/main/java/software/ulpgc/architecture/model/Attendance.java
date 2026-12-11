package software.ulpgc.architecture.model;

import java.util.List;

/**
 * An attendance rebuilt from the two attendance streams: the entry and the exit
 * that closes it. {@code exit} is null until the exit has been recorded.
 */
public record Attendance(AttendanceRecord entry, AttendanceRecord exit) {
    public boolean hasExit() {
        return exit != null;
    }

    /** The records that make it up: the entry and, if there is one, the exit. */
    public List<AttendanceRecord> records() {
        return hasExit() ? List.of(entry, exit) : List.of(entry);
    }
}
