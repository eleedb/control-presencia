package software.ulpgc.architecture.domain.control.scoring;

import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.schedule.Incident;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;
import software.ulpgc.architecture.model.schedule.Shift;
import software.ulpgc.architecture.model.schedule.TimeSlot;
import software.ulpgc.architecture.model.schedule.WorkPeriod;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * What one employee has to work each day: the shift of their assigned schedule or, if they have none that day,
 * their start and end time. The time of their justified incidents does not have to be worked.
 */
public class WorkPlan {
    /** An entry up to this many hours before a shift is considered to be for that shift. */
    private static final int EARLY_ENTRY_HOURS = 2;

    private final Shift baseShift;
    private final WorkCalendar calendar;
    private final List<ScheduleAssignment> assignments;
    private final List<Schedule> schedules;
    private final List<Incident> incidents;

    /** @param assignments the ones of the employee; if two include the same day the first one is applied */
    public WorkPlan(Employee employee, WorkCalendar calendar, List<ScheduleAssignment> assignments,
                    List<Schedule> schedules, List<Incident> incidents) {
        this.baseShift = new Shift("BASE", "Horario base", List.of(new TimeSlot(employee.startTime(), employee.endTime())));
        this.calendar = calendar;
        this.assignments = assignments;
        this.schedules = schedules;
        this.incidents = incidents;
    }

    /** The shift that starts on {@code date}, or empty if it is not a working day. */
    public Optional<Shift> shiftOn(LocalDate date) {
        for (ScheduleAssignment assignment : assignments)
            if (assignment.includes(date)) return assignment.shiftOn(date, scheduleOf(assignment));
        return calendar.isWorkday(date) ? Optional.of(baseShift) : Optional.empty();
    }

    /** What has to be worked in the shift of {@code date}, without the justified time. */
    public List<WorkPeriod> periodsOn(LocalDate date) {
        List<WorkPeriod> periods = scheduledOn(date);
        for (Incident incident : justifiedOn(date))
            periods = incident.wholeDays() ? List.of() : withoutHoursOf(incident, periods);
        return periods;
    }

    /** Why some time of {@code date} is justified ("Vacaciones"), or an empty text if it is not. */
    public String excuseOn(LocalDate date) {
        return justifiedOn(date).stream().map(i -> i.type().label).distinct().collect(Collectors.joining(", "));
    }

    /** End of the shift of {@code date}; on a non-working day, the beginning of the day. */
    public LocalDateTime endOfShift(LocalDate date) {
        List<WorkPeriod> periods = scheduledOn(date);
        return periods.isEmpty() ? date.atStartOfDay() : periods.getLast().end();
    }

    /**
     * Day of the shift to which an entry belongs. It is the day of the entry except in two cases: entering at 03:00
     * in the night shift that started yesterday, and entering at 23:50 for the shift that starts at midnight.
     */
    public LocalDate shiftDateOf(LocalDateTime entry) {
        LocalDate today = entry.toLocalDate();
        LocalDate yesterday = today.minusDays(1);
        LocalDate tomorrow = today.plusDays(1);
        if (entry.isBefore(endOfShift(yesterday)) && !isAboutToStart(today, entry)) return yesterday;
        if (!entry.isBefore(endOfShift(today)) && isAboutToStart(tomorrow, entry)) return tomorrow;
        return today;
    }

    /** Whether the shift of {@code date} has started at the time of the entry, or starts soon. */
    private boolean isAboutToStart(LocalDate date, LocalDateTime entry) {
        List<WorkPeriod> periods = scheduledOn(date);
        return !periods.isEmpty() && !entry.isBefore(periods.getFirst().start().minusHours(EARLY_ENTRY_HOURS));
    }

    private Schedule scheduleOf(ScheduleAssignment assignment) {
        return schedules.stream().filter(s -> s.id().equals(assignment.scheduleId())).findFirst().orElseThrow();
    }

    /** The shift of {@code date} with its dates, whether or not it is justified. */
    private List<WorkPeriod> scheduledOn(LocalDate date) {
        Optional<Shift> shift = shiftOn(date);
        return shift.isPresent() ? shift.get().on(date) : List.of();
    }

    /** The justified incidents that take time from the shift of {@code date}. */
    private List<Incident> justifiedOn(LocalDate date) {
        List<WorkPeriod> periods = scheduledOn(date);
        if (periods.isEmpty()) return List.of();
        return incidents.stream()
                .filter(Incident::justified)
                .filter(i -> i.wholeDays() ? i.includes(date) : periods.stream().anyMatch(i::affects))
                .toList();
    }

    /** Only what is before and after the incident: 08:00-14:00 with a permit from 10:00 to 11:00 is 08:00-10:00 and 11:00-14:00. */
    private static List<WorkPeriod> withoutHoursOf(Incident incident, List<WorkPeriod> periods) {
        List<WorkPeriod> rest = new ArrayList<>();
        for (WorkPeriod p : periods) {
            if (!incident.affects(p)) {
                rest.add(p);
                continue;
            }
            if (p.start().isBefore(incident.start())) rest.add(new WorkPeriod(p.start(), incident.start()));
            if (incident.end().isBefore(p.end())) rest.add(new WorkPeriod(incident.end(), p.end()));
        }
        return rest;
    }
}
