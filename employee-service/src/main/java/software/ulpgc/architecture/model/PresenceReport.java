package software.ulpgc.architecture.model;

import software.ulpgc.architecture.model.ScoreReport.Day;
import software.ulpgc.architecture.model.ScoreReport.Presence;

import java.util.List;

/**
 * Presence of an employee during a period, and the time worked compared with the expected one.
 * {@code days} does not include rest days without records nor future days.
 */
public record PresenceReport(String fullName, int present, int absent, int pendingExit,
                             long workedMinutes, long expectedMinutes, List<Day> days) {

    public static PresenceReport of(Employee employee, List<Day> days) {
        return new PresenceReport(employee.fullName(),
                count(days, Presence.PRESENT), count(days, Presence.ABSENT), count(days, Presence.PENDING_EXIT),
                days.stream().mapToLong(Day::workedMinutes).sum(), days.stream().mapToLong(Day::expectedMinutes).sum(), days);
    }

    private static int count(List<Day> days, Presence presence) {
        return (int) days.stream().filter(day -> day.presence() == presence).count();
    }
}
