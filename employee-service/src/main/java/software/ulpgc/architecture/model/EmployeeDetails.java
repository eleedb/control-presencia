package software.ulpgc.architecture.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Employee data that the administrator can enter or change.
 * The start date is not here because the system sets it when the employee is created.
 */
public record EmployeeDetails(String id, String name, String surname, String job,
                              LocalTime startTime, LocalTime endTime, boolean active) {

    public Employee toEmployee(LocalDate since) {
        return new Employee(id, name, surname, job, startTime, endTime, since, active);
    }
}
