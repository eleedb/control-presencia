package software.ulpgc.employee.client.ports;

import software.ulpgc.employee.client.model.Employee;

import java.util.Optional;

/** Employee login (used by the employee console). */
public interface EmployeeAuthentication {
    Optional<Employee> authenticate(String id, String pin);
}
