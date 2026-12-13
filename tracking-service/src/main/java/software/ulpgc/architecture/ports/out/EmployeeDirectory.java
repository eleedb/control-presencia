package software.ulpgc.architecture.ports.out;

import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.TrackingEvent;

import java.util.Optional;

/** Access to the employee-service. */
public interface EmployeeDirectory {
    /** The employee if they exist, are active and the PIN is correct. */
    Optional<Employee> authenticate(String employeeId, String pin);

    /** Why the employee-service would reject the record, written for the employee; empty if it is valid. */
    Optional<String> rejectionOf(TrackingEvent event);
}
