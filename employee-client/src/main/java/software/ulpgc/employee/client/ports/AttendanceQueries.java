package software.ulpgc.employee.client.ports;

import software.ulpgc.employee.client.model.AttendanceRecord;
import software.ulpgc.employee.client.model.ScoreReport;
import software.ulpgc.employee.client.model.ScoringRules;

import java.util.List;

/** Attendance and points queries (used by both the administrator and the employee). */
public interface AttendanceQueries {
    ScoreReport score(String employeeId);

    List<AttendanceRecord> attendance(String employeeId);

    List<ScoreReport.Summary> ranking();

    ScoringRules scoringRules();
}
