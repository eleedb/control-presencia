package software.ulpgc.employee.client.model;

import java.time.LocalDate;

/**
 * A schedule assigned to an employee or a group from one day to another, both included; a null {@code to} means
 * that it has no end date. The service sets the id of the new ones.
 */
public record ScheduleAssignment(String id, String scheduleId, Assignee assignee, LocalDate from, LocalDate to) {
}
