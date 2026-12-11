package software.ulpgc.architecture.domain;

import software.ulpgc.architecture.model.EmployeeDashboard;
import software.ulpgc.employee.client.ports.AttendanceQueries;

/** Gathers all the data the employee console needs for one employee. */
public class EmployeeDashboardLoader {
    private final AttendanceQueries attendance;

    public EmployeeDashboardLoader(AttendanceQueries attendance) {
        this.attendance = attendance;
    }

    public EmployeeDashboard load(String employeeId) {
        return new EmployeeDashboard(
                attendance.score(employeeId),
                attendance.attendance(employeeId),
                attendance.ranking(),
                attendance.scoringRules());
    }
}
