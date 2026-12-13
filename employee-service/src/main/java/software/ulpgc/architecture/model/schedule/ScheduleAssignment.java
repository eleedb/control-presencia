package software.ulpgc.architecture.model.schedule;

import software.ulpgc.common.error.InvalidDataException;

import java.time.LocalDate;
import java.util.Optional;

/**
 * A {@link Schedule} assigned to an employee or a group from one day to another, both included.
 * In a rotating schedule {@code from} is day 1 of the cycle, so several teams can follow
 * the same rotation out of step by starting it on different dates.
 *
 * @param id null while it has not been saved
 * @param to null if it has no end date
 */
public record ScheduleAssignment(String id, String scheduleId, Assignee assignee, LocalDate from, LocalDate to) {
    public ScheduleAssignment {
        if (scheduleId == null || scheduleId.isBlank()) throw new InvalidDataException("Indica el horario que se asigna");
        if (assignee == null) throw new InvalidDataException("Indica a quién se asigna el horario");
        if (from == null) throw new InvalidDataException("La fecha de inicio es obligatoria");
        if (to != null && to.isBefore(from)) throw new InvalidDataException("La fecha de fin no puede ser anterior a la de inicio");
    }

    public ScheduleAssignment withId(String id) {
        return new ScheduleAssignment(id, scheduleId, assignee, from, to);
    }

    public boolean includes(LocalDate date) {
        return !date.isBefore(from) && (to == null || !date.isAfter(to));
    }

    /** Whether {@code other} is a different assignment of the same employee or group with days in common. */
    public boolean clashesWith(ScheduleAssignment other) {
        return !id.equals(other.id) && assignee.equals(other.assignee) && (includes(other.from) || other.includes(from));
    }

    /** The shift that starts on {@code date}, one of the days of the assignment; empty on rest days. */
    public Optional<Shift> shiftOn(LocalDate date, Schedule schedule) {
        return schedule.shiftOn(date, from);
    }
}
