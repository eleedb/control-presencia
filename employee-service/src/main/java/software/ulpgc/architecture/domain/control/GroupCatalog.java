package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.Change.Entity;
import software.ulpgc.architecture.model.schedule.Assignee;
import software.ulpgc.architecture.model.schedule.EmployeeGroup;
import software.ulpgc.architecture.ports.EmployeeGroupRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.architecture.ports.ScheduleAssignmentRepository;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;

import java.util.List;

/** Management of the groups of employees (employee-admin): list, create, update and delete. */
public class GroupCatalog {
    private final EmployeeGroupRepository groups;
    private final EmployeeRepository employees;
    private final ScheduleAssignmentRepository assignments;
    private final ChangeLog changes;

    public GroupCatalog(EmployeeGroupRepository groups, EmployeeRepository employees,
                        ScheduleAssignmentRepository assignments, ChangeLog changes) {
        this.groups = groups;
        this.employees = employees;
        this.assignments = assignments;
        this.changes = changes;
    }

    public List<EmployeeGroup> list() {
        return groups.findAll();
    }

    public EmployeeGroup create(EmployeeGroup group) {
        boolean exists = groups.findById(group.id()).isPresent();

        if (exists) throw new ConflictException("Ya existe un grupo con id " + group.id());
        checkMembers(group);

        groups.save(group);
        changes.created(Entity.GROUP, group.id(), describe(group));
        return group;
    }

    /** Updates group {@code id}; the id in the body is ignored. */
    public EmployeeGroup update(String id, EmployeeGroup group) {
        EmployeeGroup current = get(id);

        EmployeeGroup updated = new EmployeeGroup(id, group.name(), group.employeeIds());
        checkMembers(updated);

        groups.save(updated);
        changes.updated(Entity.GROUP, id, describe(current), describe(updated));
        return updated;
    }

    public void delete(String id) {
        EmployeeGroup current = get(id);
        boolean assigned = assignments.findAll().stream().anyMatch(a -> a.assignee().equals(Assignee.group(id)));

        if (assigned) throw new ConflictException("El grupo " + id + " tiene horarios asignados: elimina antes sus asignaciones");

        groups.delete(id);
        changes.deleted(Entity.GROUP, id, describe(current));
    }

    private void checkMembers(EmployeeGroup group) {
        for (String employeeId : group.employeeIds())
            if (employees.findById(employeeId).isEmpty()) throw new InvalidDataException("No existe el empleado " + employeeId);
    }

    private EmployeeGroup get(String id) {
        return groups.findById(id).orElseThrow(() -> new NotFoundException("Grupo no encontrado: " + id));
    }

    private static String describe(EmployeeGroup group) {
        return group.name() + ": " + String.join(", ", group.employeeIds().stream().sorted().toList());
    }
}
