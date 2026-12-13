package software.ulpgc.employee.client.model;

import java.util.Set;

/** Group of employees that can share a schedule. */
public record EmployeeGroup(String id, String name, Set<String> employeeIds) {
}
