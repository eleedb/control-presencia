package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.WorkPlan;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.PresenceReport;
import software.ulpgc.architecture.model.ScoreReport;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Points of one employee and the ranking of all of them.
 * Reads the attendances from the repositories and lets the {@link ScoreCalculator} do the calculation.
 */
public class ScoreBoard {
    /** An employee together with what they had to work and their attendances. */
    private record EmployeeHistory(Employee employee, WorkPlan plan, List<Attendance> attendances) {
    }

    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final WorkPlanner planner;
    private final ScoreCalculator calculator;
    private final Clock clock;

    public ScoreBoard(EmployeeRepository employees, AttendanceRepository attendance, WorkPlanner planner,
                      ScoreCalculator calculator, Clock clock) {
        this.employees = employees;
        this.attendance = attendance;
        this.planner = planner;
        this.calculator = calculator;
        this.clock = clock;
    }

    public ScoreReport score(String employeeId) {
        Employee employee = employee(employeeId);
        List<Attendance> attendances = attendance.findByEmployee(employee.id());
        WorkPlan plan = planner.planOf(employee);
        LocalDateTime now = LocalDateTime.now(clock);

        return calculator.calculate(employee, plan, attendances, now);
    }

    /** Presence and hours of the employee between two dates, both included. They come from the days of their score. */
    public PresenceReport presence(String employeeId, LocalDate from, LocalDate to) {
        Employee employee = employee(employeeId);
        checkPeriod(employee, from, to);

        List<ScoreReport.Day> days = score(employeeId).days().stream()
                .filter(day -> !day.date().isBefore(from) && !day.date().isAfter(to) && day.presence() != null)
                .toList();
        return PresenceReport.of(employee, days);
    }

    private void checkPeriod(Employee employee, LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new InvalidDataException("Indica las fechas de inicio y de fin");
        if (to.isBefore(from)) throw new InvalidDataException("La fecha de fin no puede ser anterior a la de inicio");
        if (from.isAfter(LocalDate.now(clock))) throw new InvalidDataException("Fecha fuera de periodo: todavía no ha empezado");
        employee.requireStartedBy(to);
    }

    private Employee employee(String id) {
        return employees.findById(id).orElseThrow(() -> new NotFoundException("Empleado no encontrado: " + id));
    }

    /** Active employees sorted from most to fewest points. */
    public List<ScoreReport.Summary> ranking() {
        List<EmployeeHistory> histories = employees.findAll().stream()
                .filter(Employee::active)
                .map(e -> new EmployeeHistory(e, planner.planOf(e), attendance.findByEmployee(e.id())))
                .toList();
        LocalDateTime now = LocalDateTime.now(clock);

        return histories.stream()
                .map(h -> calculator.calculate(h.employee(), h.plan(), h.attendances(), now).summary())
                .sorted(Comparator.comparingInt(ScoreReport.Summary::points).reversed())
                .toList();
    }
}
