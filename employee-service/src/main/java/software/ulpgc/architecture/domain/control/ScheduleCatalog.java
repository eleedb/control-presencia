package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.Change.Entity;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.Shift;
import software.ulpgc.architecture.ports.ScheduleAssignmentRepository;
import software.ulpgc.architecture.ports.ScheduleRepository;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.NotFoundException;

import java.util.List;
import java.util.stream.Collectors;

/** Management of schedule definitions (employee-admin): list, get, create, update and delete. */
public class ScheduleCatalog {
    private final ScheduleRepository schedules;
    private final ScheduleAssignmentRepository assignments;
    private final ChangeLog changes;

    public ScheduleCatalog(ScheduleRepository schedules, ScheduleAssignmentRepository assignments, ChangeLog changes) {
        this.schedules = schedules;
        this.assignments = assignments;
        this.changes = changes;
    }

    public List<Schedule> list() {
        return schedules.findAll();
    }

    public Schedule get(String id) {
        return schedules.findById(id).orElseThrow(() -> new NotFoundException("Horario no encontrado: " + id));
    }

    public Schedule create(Schedule schedule) {
        boolean exists = schedules.findById(schedule.id()).isPresent();

        if (exists) throw new ConflictException("Ya existe un horario con id " + schedule.id());

        schedules.save(schedule);
        changes.created(Entity.SCHEDULE, schedule.id(), describe(schedule));
        return schedule;
    }

    /** Updates schedule {@code id}; the id in the body is ignored. */
    public Schedule update(String id, Schedule schedule) {
        Schedule current = get(id);

        Schedule updated = schedule.withId(id);

        schedules.save(updated);
        changes.updated(Entity.SCHEDULE, id, describe(current), describe(updated));
        return updated;
    }

    public void delete(String id) {
        Schedule current = get(id);
        boolean assigned = assignments.findAll().stream().anyMatch(a -> a.scheduleId().equals(id));

        if (assigned) throw new ConflictException("El horario " + id + " está asignado: elimina antes sus asignaciones");

        schedules.delete(id);
        changes.deleted(Entity.SCHEDULE, id, describe(current));
    }

    private static String describe(Schedule s) {
        String shifts = s.shifts().stream().map(ScheduleCatalog::describe).collect(Collectors.joining(", "));
        return s.name() + ": " + shifts + "; días " + String.join(" ", s.days());
    }

    private static String describe(Shift shift) {
        return shift.code() + " " + shift.slots().stream()
                .map(slot -> slot.start() + "-" + slot.end()).collect(Collectors.joining(" y "));
    }
}
