package software.ulpgc.architecture.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Result of calculating an employee's score. */
public record ScoreReport(String employeeId, String fullName, int points, String level, String nextLevel,
                          int pointsToNextLevel, int currentStreak, Stats stats, List<Day> days) {

    /**
     * Status of a day. They are ordered from lowest to highest priority: if several rules mark
     * the same day, the last one in the list wins (for example, being late weighs more than leaving early).
     */
    public enum Status { NOT_WORKDAY, PENDING, EXTRAORDINARY, ON_TIME, INCOMPLETE, LATE, ABSENT }

    /** Summary of a day. {@code events} explains where the points come from. */
    public record Day(LocalDate date, LocalTime entry, LocalTime exit, Status status, int points, List<String> events) {
    }

    /**
     * {@code overtimeMinutes}: time outside working hours on working days.
     * {@code extraordinaryMinutes}: time worked on non-working days.
     */
    public record Stats(int workedDays, int onTime, int lateArrivals, int absences, int earlyExits, int missingExits,
                        int extraordinaryDays, long overtimeMinutes, long extraordinaryMinutes) {
    }

    /** Ranking entry (without the daily detail). */
    public record Summary(String employeeId, String fullName, int points, String level, int currentStreak, Stats stats) {
    }

    public Summary summary() {
        return new Summary(employeeId, fullName, points, level, currentStreak, stats);
    }
}
