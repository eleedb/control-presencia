package software.ulpgc.employee.client.model;

/** Who a schedule is assigned to: one employee or a group. */
public record Assignee(Type type, String id) {
    public enum Type {
        EMPLOYEE, GROUP
    }
}
