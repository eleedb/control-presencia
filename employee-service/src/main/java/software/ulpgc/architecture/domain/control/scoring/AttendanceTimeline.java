package software.ulpgc.architecture.domain.control.scoring;

import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.schedule.WorkPeriod;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * An employee's attendances, in the system time zone, grouped by the day of the shift they belong to
 * (see {@link WorkPlan#shiftDateOf}). The period of an attendance without exit has a null end.
 */
final class AttendanceTimeline {
    private final ZoneId zone;
    private final Map<LocalDate, List<WorkPeriod>> byDay;

    AttendanceTimeline(List<Attendance> attendances, WorkPlan plan, ZoneId zone) {
        this.zone = zone;
        this.byDay = attendances.stream().map(this::periodOf)
                .collect(Collectors.groupingBy(period -> plan.shiftDateOf(period.start())));
    }

    /** The first day with an attendance, if any. */
    Optional<LocalDate> firstDate() {
        return byDay.keySet().stream().min(Comparator.naturalOrder());
    }

    List<WorkPeriod> attendedOn(LocalDate date) {
        return byDay.getOrDefault(date, List.of());
    }

    private WorkPeriod periodOf(Attendance attendance) {
        return new WorkPeriod(timeOf(attendance.entry()), attendance.hasExit() ? timeOf(attendance.exit()) : null);
    }

    private LocalDateTime timeOf(AttendanceRecord record) {
        return record.ts().atZone(zone).toLocalDateTime().truncatedTo(ChronoUnit.SECONDS);
    }
}
