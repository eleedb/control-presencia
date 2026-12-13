package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.employee.client.model.Assignee;
import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.model.EmployeeGroup;
import software.ulpgc.employee.client.model.Schedule;
import software.ulpgc.employee.client.model.ScheduleAssignment;
import software.ulpgc.employee.client.ports.EmployeeManagement;
import software.ulpgc.employee.client.ports.Management;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/** Schedule assignments tab: which schedule each employee or group has, and during which period. */
public class AssignmentsTab extends ManagementTab<ScheduleAssignment> {
    private final Management<Schedule> schedules;
    private final EmployeeManagement employees;
    private final Management<EmployeeGroup> groups;
    private List<Option<String>> scheduleOptions = List.of();
    private List<Option<Assignee>> assigneeOptions = List.of();

    public AssignmentsTab(Management<ScheduleAssignment> assignments, Management<Schedule> schedules,
                          EmployeeManagement employees, Management<EmployeeGroup> groups, JLabel status) {
        super(assignments, status, "Horario", "Asignado a", "Desde", "Hasta");
        this.schedules = schedules;
        this.employees = employees;
        this.groups = groups;
    }

    @Override
    void loadReferences() {
        List<Option<Assignee>> assignees = new ArrayList<>();
        for (EmployeeGroup g : groups.list())
            assignees.add(new Option<>(new Assignee(Assignee.Type.GROUP, g.id()), "Grupo " + g.name() + " (" + g.id() + ")"));
        for (Employee e : employees.list())
            assignees.add(new Option<>(new Assignee(Assignee.Type.EMPLOYEE, e.id()), Option.of(e).text()));
        assigneeOptions = assignees;
        scheduleOptions = schedules.list().stream().map(s -> new Option<>(s.id(), s.name() + " (" + s.id() + ")")).toList();
    }

    @Override
    Object[] row(ScheduleAssignment a) {
        return new Object[]{Option.textOf(a.scheduleId(), scheduleOptions), Option.textOf(a.assignee(), assigneeOptions),
                DateText.format(a.from()), a.to() == null ? "Sin fecha de fin" : DateText.format(a.to())};
    }

    @Override
    Editor<ScheduleAssignment> editor(ScheduleAssignment assignment) {
        return new AssignmentEditor(assignment, scheduleOptions, assigneeOptions);
    }
}
