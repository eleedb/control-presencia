package software.ulpgc.architecture.model.schedule;

import software.ulpgc.common.error.InvalidDataException;

import java.util.Set;

/** Group of employees that can share a schedule (a department, a shift team...). */
public record EmployeeGroup(String id, String name, Set<String> employeeIds) {
    public EmployeeGroup {
        if (id == null || id.isBlank()) throw new InvalidDataException("El id del grupo es obligatorio");
        if (name == null || name.isBlank()) throw new InvalidDataException("El nombre del grupo es obligatorio");
        id = id.trim();
        name = name.trim();
        employeeIds = employeeIds == null ? Set.of() : Set.copyOf(employeeIds);
    }

    public boolean includes(String employeeId) {
        return employeeIds.contains(employeeId);
    }
}
