package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;

import java.util.Optional;

/**
 * Registers the attendance records that arrive from ActiveMQ.
 * Follows the input-process-output pattern: read from the repositories, decide, then write.
 */
public class AttendanceRegistry {
    /** What happened when trying to register an attendance record. */
    public enum Result {
        REGISTERED, UNKNOWN_EMPLOYEE,
        /** It is an exit and the employee has no open entry to close. */
        NO_OPEN_ENTRY
    }

    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;

    public AttendanceRegistry(EmployeeRepository employees, AttendanceRepository attendance) {
        this.employees = employees;
        this.attendance = attendance;
    }

    /**
     * Saves an attendance record if the employee exists. Entries go to the entries stream; each exit goes to the
     * exits stream linked to the employee's latest entry, which must still be open.
     */
    public Result register(AttendanceRecord record) {
        boolean employeeExists = employees.findById(record.employeeId()).isPresent();
        Optional<Long> openEntry = employeeExists && record.type() == AttendanceRecord.Type.OUT
                ? attendance.findOpenEntry(record.employeeId())
                : Optional.empty();

        Result result = decide(employeeExists, record.type(), openEntry);

        if (result == Result.REGISTERED) save(record, openEntry);
        return result;
    }

    private static Result decide(boolean employeeExists, AttendanceRecord.Type type, Optional<Long> openEntry) {
        if (!employeeExists) return Result.UNKNOWN_EMPLOYEE;
        if (type == AttendanceRecord.Type.OUT && openEntry.isEmpty()) return Result.NO_OPEN_ENTRY;
        return Result.REGISTERED;
    }

    private void save(AttendanceRecord record, Optional<Long> openEntry) {
        switch (record.type()) {
            case IN -> attendance.addEntry(record);
            case OUT -> attendance.addExit(openEntry.orElseThrow(), record);
        }
    }
}
