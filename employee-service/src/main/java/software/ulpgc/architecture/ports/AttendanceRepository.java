package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;

import java.util.List;
import java.util.Optional;

/** Attendance storage, with one stream of entries and another one of exits. */
public interface AttendanceRepository {
    /** Adds an entry to the entries stream. */
    void addEntry(AttendanceRecord entry);

    /** Adds an exit to the exits stream, linked to the entry {@code entryId} that it closes. */
    void addExit(long entryId, AttendanceRecord exit);

    /** Id of the employee's latest entry, if it has no exit yet. */
    Optional<Long> findOpenEntry(String employeeId);

    /** The employee's attendances (each entry with its exit), oldest first. */
    List<Attendance> findByEmployee(String employeeId);

    void deleteByEmployee(String employeeId);
}
