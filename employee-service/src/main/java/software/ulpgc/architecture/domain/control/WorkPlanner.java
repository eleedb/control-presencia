package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.domain.control.scoring.WorkCalendar;
import software.ulpgc.architecture.domain.control.scoring.WorkPlan;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.schedule.Assignee;
import software.ulpgc.architecture.model.schedule.EmployeeGroup;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;
import software.ulpgc.architecture.ports.EmployeeGroupRepository;
import software.ulpgc.architecture.ports.IncidentRepository;
import software.ulpgc.architecture.ports.ScheduleAssignmentRepository;
import software.ulpgc.architecture.ports.ScheduleRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Reads from the repositories what is needed to build the {@link WorkPlan} of an employee: their assigned schedules
 * and their incidents. Their own assignments go first and then the ones of their groups, the most recent first.
 */
public class WorkPlanner {
    private final ScheduleAssignmentRepository assignments;
    private final ScheduleRepository schedules;
    private final EmployeeGroupRepository groups;
    private final IncidentRepository incidents;
    private final WorkCalendar calendar;

    public WorkPlanner(ScheduleAssignmentRepository assignments, ScheduleRepository schedules,
                       EmployeeGroupRepository groups, IncidentRepository incidents, WorkCalendar calendar) {
        this.assignments = assignments;
        this.schedules = schedules;
        this.groups = groups;
        this.incidents = incidents;
        this.calendar = calendar;
    }

    public WorkPlan planOf(Employee employee) {
        return new WorkPlan(employee, calendar, assignmentsOf(employee), schedules.findAll(), incidents.findByEmployee(employee.id()));
    }

    private List<ScheduleAssignment> assignmentsOf(Employee employee) {
        List<Assignee> assignees = new ArrayList<>(List.of(Assignee.employee(employee.id())));
        for (EmployeeGroup group : groups.findAll())
            if (group.includes(employee.id())) assignees.add(Assignee.group(group.id()));
        return assignments.findAll().stream()
                .filter(a -> assignees.contains(a.assignee()))
                .sorted(Comparator.comparing((ScheduleAssignment a) -> a.assignee().type()) // EMPLOYEE before GROUP
                        .thenComparing(ScheduleAssignment::from, Comparator.reverseOrder()))
                .toList();
    }
}
