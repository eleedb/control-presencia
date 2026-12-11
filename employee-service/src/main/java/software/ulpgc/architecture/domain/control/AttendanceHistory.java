package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.common.error.NotFoundException;

import java.util.Comparator;
import java.util.List;

/** Reads an employee's attendance history. */
public class AttendanceHistory {
    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;

    public AttendanceHistory(EmployeeRepository employees, AttendanceRepository attendance) {
        this.employees = employees;
        this.attendance = attendance;
    }

    /** Employee's attendance records, newest first. */
    public List<AttendanceRecord> of(String employeeId) {
        if (employees.findById(employeeId).isEmpty())
            throw new NotFoundException("Empleado no encontrado: " + employeeId);
        List<Attendance> attendances = attendance.findByEmployee(employeeId);

        return attendances.stream()
                .flatMap(a -> a.records().stream())
                .sorted(Comparator.comparing(AttendanceRecord::ts).reversed())
                .toList();
    }
}
