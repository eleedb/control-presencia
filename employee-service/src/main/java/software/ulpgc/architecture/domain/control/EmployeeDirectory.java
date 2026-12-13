package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.Change.Entity;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.EmployeeDetails;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.NotFoundException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Employee management (employee-admin): list, get, create, update and delete.
 * The PIN is handled by {@link PinCredentials}.
 * Every operation follows the input-process-output pattern: read from the repositories, validate and calculate, then write.
 */
public class EmployeeDirectory {
    private final EmployeeRepository employees;
    private final PinCredentials pins;
    private final AttendanceRepository attendance;
    private final ChangeLog changes;
    private final Clock clock;

    public EmployeeDirectory(EmployeeRepository employees, PinCredentials pins,
                             AttendanceRepository attendance, ChangeLog changes, Clock clock) {
        this.employees = employees;
        this.pins = pins;
        this.attendance = attendance;
        this.changes = changes;
        this.clock = clock;
    }

    public List<Employee> list() {
        return employees.findAll();
    }

    public Employee get(String id) {
        return employees.findById(id).orElseThrow(() -> notFound(id));
    }

    /** Creates an employee. Their start date is today. */
    public Employee create(EmployeeDetails details, String pin) {
        Employee employee = details.toEmployee(LocalDate.now(clock));
        boolean exists = employees.findById(employee.id()).isPresent();

        if (exists) throw new ConflictException("Ya existe un empleado con id " + employee.id());
        String pinHash = pins.hash(employee.id(), pin);

        saveEmployee(employee, pinHash);
        changes.created(Entity.EMPLOYEE, employee.id(), describe(employee));
        return employee;
    }

    private void saveEmployee(Employee employee, String pinHash) {
        employees.save(employee);
        pins.save(employee.id(), pinHash);
    }

    /** Updates the data; if {@code pin} is null or blank the current PIN is kept. */
    public Employee update(String id, EmployeeDetails details, String pin) {
        Employee current = get(id);

        Employee updated = current.with(details);
        Optional<String> pinHash = updatePin(id, pin);

        employees.save(updated);
        pinHash.ifPresent(hash -> pins.save(id, hash));
        changes.updated(Entity.EMPLOYEE, id, describe(current), describe(updated));
        if (pinHash.isPresent()) changes.updated(Entity.EMPLOYEE, id, "PIN anterior", "PIN nuevo");
        return updated;
    }

    private Optional<String> updatePin(String id, String pin) {
        boolean changePin = pin != null && !pin.isBlank();
        return changePin ? Optional.of(pins.hash(id, pin)) : Optional.empty();
    }

    /** Deletes the employee, their credentials and their attendance history. */
    public void delete(String id) {
        Employee current = get(id);
        employees.delete(id);
        pins.delete(id);
        attendance.deleteByEmployee(id);
        changes.deleted(Entity.EMPLOYEE, id, describe(current));
    }

    private static NotFoundException notFound(String id) {
        return new NotFoundException("Empleado no encontrado: " + id);
    }

    /** Data of the employee for the change log. */
    private static String describe(Employee e) {
        return e.fullName() + ", " + e.job() + ", " + e.startTime() + "-" + e.endTime() + (e.active() ? ", activo" : ", inactivo");
    }
}
