package software.ulpgc.employee.client.ports;

import software.ulpgc.employee.client.model.AttendanceRecord;
import software.ulpgc.employee.client.model.PresenceReport;
import software.ulpgc.employee.client.model.ScoreReport;
import software.ulpgc.employee.client.model.ScoringRules;

import java.time.LocalDate;
import java.util.List;

/** Attendance and points queries (used by both the administrator and the employee). */
public interface AttendanceQueries {
    ScoreReport score(String employeeId);

    List<AttendanceRecord> attendance(String employeeId);

    /** Presence and hours between two dates, both included. */
    PresenceReport presence(String employeeId, LocalDate from, LocalDate to);

    List<ScoreReport.Summary> ranking();

    ScoringRules scoringRules();
}
