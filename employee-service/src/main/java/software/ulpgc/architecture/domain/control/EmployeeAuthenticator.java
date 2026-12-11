package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.ports.EmployeeRepository;

import java.util.Optional;

/** Checks an employee's credentials (used by tracking-service and employee-console). */
public class EmployeeAuthenticator {
    private final EmployeeRepository employees;
    private final PinCredentials pins;

    public EmployeeAuthenticator(EmployeeRepository employees, PinCredentials pins) {
        this.employees = employees;
        this.pins = pins;
    }

    /** Returns the employee if they exist, are active and the PIN is correct. */
    public Optional<Employee> authenticate(String id, String pin) {
        return employees.findById(id)
                .filter(Employee::active)
                .filter(e -> pins.matches(id, pin));
    }
}
