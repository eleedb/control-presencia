package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.Employee;

import java.util.List;
import java.util.Optional;

/** Storage of employee data (without credentials, see {@link CredentialRepository}). */
public interface EmployeeRepository {
    List<Employee> findAll();

    Optional<Employee> findById(String id);

    /** Creates or updates the employee. */
    void save(Employee employee);

    /** Deletes the employee; returns false if it did not exist. */
    boolean delete(String id);
}
