package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.Change.Entity;
import software.ulpgc.architecture.model.schedule.Assignee;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;
import software.ulpgc.architecture.ports.EmployeeGroupRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.architecture.ports.ScheduleAssignmentRepository;
import software.ulpgc.architecture.ports.ScheduleRepository;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;

import java.util.List;
import java.util.UUID;

/**
 * Assigns schedules to employees and groups. The same employee (or group) cannot have two assignments
 * on the same day, so there is never any doubt about which one applies.
 */
public class AssignmentCatalog {
    private final ScheduleAssignmentRepository assignments;
    private final ScheduleRepository schedules;
    private final EmployeeRepository employees;
    private final EmployeeGroupRepository groups;
    private final ChangeLog changes;

    public AssignmentCatalog(ScheduleAssignmentRepository assignments, ScheduleRepository schedules,
                             EmployeeRepository employees, EmployeeGroupRepository groups, ChangeLog changes) {
        this.assignments = assignments;
        this.schedules = schedules;
        this.employees = employees;
        this.groups = groups;
        this.changes = changes;
    }

    public List<ScheduleAssignment> list() {
        return assignments.findAll();
    }

    /** Creates the assignment with a new id. */
    public ScheduleAssignment create(ScheduleAssignment data) {
        ScheduleAssignment assignment = data.withId(UUID.randomUUID().toString());
        check(assignment);

        assignments.save(assignment);
        changes.created(Entity.ASSIGNMENT, assignment.assignee().id(), describe(assignment));
        return assignment;
    }

    /** Updates assignment {@code id}; the id in the body is ignored. */
    public ScheduleAssignment update(String id, ScheduleAssignment data) {
        ScheduleAssignment current = get(id);
        ScheduleAssignment updated = data.withId(id);
        check(updated);

        assignments.save(updated);
        changes.updated(Entity.ASSIGNMENT, current.assignee().id(), describe(current), describe(updated));
        return updated;
    }

    public void delete(String id) {
        ScheduleAssignment current = get(id);

        assignments.delete(id);
        changes.deleted(Entity.ASSIGNMENT, current.assignee().id(), describe(current));
    }

    private void check(ScheduleAssignment assignment) {
        if (schedules.findById(assignment.scheduleId()).isEmpty())
            throw new InvalidDataException("No existe el horario " + assignment.scheduleId());
        checkAssignee(assignment);
        if (assignments.findAll().stream().anyMatch(assignment::clashesWith))
            throw new ConflictException(assignment.assignee().id() + " ya tiene un horario asignado en esas fechas");
    }

    private void checkAssignee(ScheduleAssignment assignment) {
        String id = assignment.assignee().id();
        if (assignment.assignee().type() == Assignee.Type.GROUP) {
            if (groups.findById(id).isEmpty()) throw new InvalidDataException("No existe el grupo " + id);
            return;
        }
        var employee = employees.findById(id).orElseThrow(() -> new InvalidDataException("No existe el empleado " + id));
        if (assignment.to() != null) employee.requireStartedBy(assignment.to());
    }

    private ScheduleAssignment get(String id) {
        return assignments.findById(id).orElseThrow(() -> new NotFoundException("Asignación no encontrada: " + id));
    }

    private static String describe(ScheduleAssignment a) {
        return a.scheduleId() + " para " + a.assignee().id() + " desde " + a.from()
                + (a.to() == null ? " sin fecha de fin" : " hasta " + a.to());
    }
}
