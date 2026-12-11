package software.ulpgc.employee.client.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Score calculated by the employee-service. */
public record ScoreReport(String employeeId, String fullName, int points, String level, String nextLevel,
                          int pointsToNextLevel, int currentStreak, Stats stats, List<Day> days) {

    public enum Status { NOT_WORKDAY, PENDING, EXTRAORDINARY, ON_TIME, INCOMPLETE, LATE, ABSENT }

    public record Day(LocalDate date, LocalTime entry, LocalTime exit, Status status, int points, List<String> events) {
    }

    public record Stats(int workedDays, int onTime, int lateArrivals, int absences, int earlyExits, int missingExits,
                        int extraordinaryDays, long overtimeMinutes, long extraordinaryMinutes) {
    }

    public record Summary(String employeeId, String fullName, int points, String level, int currentStreak, Stats stats) {
    }
}
