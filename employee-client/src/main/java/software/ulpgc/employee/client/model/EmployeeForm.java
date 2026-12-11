package software.ulpgc.employee.client.model;

import java.time.LocalTime;

/** Data to create or update an employee. An empty {@code pin} on update keeps the current one. */
public record EmployeeForm(String id, String name, String surname, String job,
                           LocalTime startTime, LocalTime endTime, boolean active, String pin) {
}
