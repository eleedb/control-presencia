package software.ulpgc.employee.client.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Score calculated by the employee-service. */
public record ScoreReport(String employeeId, String fullName, int points, String level, String nextLevel,
                          int pointsToNextLevel, int currentStreak, Stats stats, List<Day> days) {

    public enum Status { NOT_WORKDAY, PENDING, EXTRAORDINARY, ON_TIME, INCOMPLETE, LATE, ABSENT, JUSTIFIED }

    public enum Presence { PRESENT, ABSENT, PENDING_EXIT }

    public record Day(LocalDate date, LocalTime entry, LocalTime exit, Status status, int points, List<String> events,
                      Presence presence, long workedMinutes, long expectedMinutes) {
    }

    public record Stats(int workedDays, int onTime, int lateArrivals, int absences, int earlyExits, int missingExits,
                        int extraordinaryDays, long overtimeMinutes, long extraordinaryMinutes,
                        long workedMinutes, long expectedMinutes) {
    }

    public record Summary(String employeeId, String fullName, int points, String level, int currentStreak, Stats stats) {
    }
}
