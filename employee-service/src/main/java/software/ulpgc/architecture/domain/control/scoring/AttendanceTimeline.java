package software.ulpgc.architecture.domain.control.scoring;

import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * An employee's attendances grouped by the day of their entry, in the system time zone.
 * Each attendance already carries its entry and the exit that belongs to it.
 */
final class AttendanceTimeline {
    private final ZoneId zone;
    private final Map<LocalDate, List<Attendance>> byDay;

    AttendanceTimeline(List<Attendance> attendances, ZoneId zone) {
        this.zone = zone;
        this.byDay = attendances.stream().collect(Collectors.groupingBy(a -> dateOf(a.entry())));
    }

    /** The first day with an attendance, if any. */
    Optional<LocalDate> firstDate() {
        return byDay.keySet().stream().min(Comparator.naturalOrder());
    }

    boolean hasRecords(LocalDate date) {
        return byDay.containsKey(date);
    }

    /** First entry of the day, or null. */
    LocalTime entry(LocalDate date) {
        return attendancesOf(date).stream().map(a -> timeOf(a.entry()))
                .min(Comparator.naturalOrder()).orElse(null);
    }

    /** Latest exit on that day among the attendances that started that day, or null. */
    LocalTime exit(LocalDate date) {
        return attendancesOf(date).stream().filter(Attendance::hasExit).map(Attendance::exit)
                .filter(exit -> dateOf(exit).equals(date))
                .map(this::timeOf)
                .max(Comparator.naturalOrder()).orElse(null);
    }

    private List<Attendance> attendancesOf(LocalDate date) {
        return byDay.getOrDefault(date, List.of());
    }

    private LocalDate dateOf(AttendanceRecord record) {
        return record.ts().atZone(zone).toLocalDate();
    }

    private LocalTime timeOf(AttendanceRecord record) {
        return record.ts().atZone(zone).toLocalTime().truncatedTo(ChronoUnit.SECONDS);
    }
}
