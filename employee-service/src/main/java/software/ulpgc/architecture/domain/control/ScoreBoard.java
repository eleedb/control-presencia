package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.ScoreReport;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.common.error.NotFoundException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Points of one employee and the ranking of all of them.
 * Reads the attendances from the repositories and lets the {@link ScoreCalculator} do the calculation.
 */
public class ScoreBoard {
    /** An employee together with their attendances. */
    private record EmployeeHistory(Employee employee, List<Attendance> attendances) {
    }

    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final ScoreCalculator calculator;
    private final Clock clock;

    public ScoreBoard(EmployeeRepository employees, AttendanceRepository attendance,
                      ScoreCalculator calculator, Clock clock) {
        this.employees = employees;
        this.attendance = attendance;
        this.calculator = calculator;
        this.clock = clock;
    }

    public ScoreReport score(String employeeId) {
        Employee employee = employees.findById(employeeId)
                .orElseThrow(() -> new NotFoundException("Empleado no encontrado: " + employeeId));
        List<Attendance> attendances = attendance.findByEmployee(employee.id());
        LocalDateTime now = LocalDateTime.now(clock);

        return calculator.calculate(employee, attendances, now);
    }

    /** Active employees sorted from most to fewest points. */
    public List<ScoreReport.Summary> ranking() {
        List<EmployeeHistory> histories = employees.findAll().stream()
                .filter(Employee::active)
                .map(e -> new EmployeeHistory(e, attendance.findByEmployee(e.id())))
                .toList();
        LocalDateTime now = LocalDateTime.now(clock);

        return histories.stream()
                .map(h -> calculator.calculate(h.employee(), h.attendances(), now).summary())
                .sorted(Comparator.comparingInt(ScoreReport.Summary::points).reversed())
                .toList();
    }
}
