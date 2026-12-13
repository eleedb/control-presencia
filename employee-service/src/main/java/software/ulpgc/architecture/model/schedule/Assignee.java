package software.ulpgc.architecture.model.schedule;

import software.ulpgc.common.error.InvalidDataException;

/** Who a schedule is assigned to: one employee or an {@link EmployeeGroup}. */
public record Assignee(Type type, String id) {
    public enum Type {
        EMPLOYEE, GROUP
    }

    public Assignee {
        if (type == null) throw new InvalidDataException("Indica si se asigna a un empleado o a un grupo");
        if (id == null || id.isBlank()) throw new InvalidDataException("Indica a quién se asigna el horario");
        id = id.trim();
    }

    public static Assignee employee(String employeeId) {
        return new Assignee(Type.EMPLOYEE, employeeId);
    }

    public static Assignee group(String groupId) {
        return new Assignee(Type.GROUP, groupId);
    }
}
