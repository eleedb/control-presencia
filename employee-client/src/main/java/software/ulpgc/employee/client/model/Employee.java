package software.ulpgc.employee.client.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** Employee as returned by the employee-service. */
public record Employee(String id, String name, String surname, String job,
                       LocalTime startTime, LocalTime endTime, LocalDate since, boolean active) {
    public String fullName() {
        return (name + " " + surname).trim();
    }
}
