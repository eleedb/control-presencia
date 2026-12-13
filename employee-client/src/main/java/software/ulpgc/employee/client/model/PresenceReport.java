package software.ulpgc.employee.client.model;

import java.util.List;

/** Presence of an employee during a period and the time worked compared with the expected one. */
public record PresenceReport(String fullName, int present, int absent, int pendingExit,
                             long workedMinutes, long expectedMinutes, List<ScoreReport.Day> days) {
}
