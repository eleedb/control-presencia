package software.ulpgc.architecture.ports.out;

import software.ulpgc.architecture.model.Employee;

import java.util.Optional;

/** Access to the employee-service. */
public interface EmployeeDirectory {
    /** The employee if they exist, are active and the PIN is correct. */
    Optional<Employee> authenticate(String employeeId, String pin);
}
