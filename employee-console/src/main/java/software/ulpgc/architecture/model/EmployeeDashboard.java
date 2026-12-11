package software.ulpgc.architecture.model;

import software.ulpgc.employee.client.model.AttendanceRecord;
import software.ulpgc.employee.client.model.ScoreReport;
import software.ulpgc.employee.client.model.ScoringRules;

import java.util.List;

/** Everything the employee console shows for one employee: their score, attendance history, the ranking and the rules. */
public record EmployeeDashboard(ScoreReport score, List<AttendanceRecord> history,
                                List<ScoreReport.Summary> ranking, ScoringRules rules) {
}
