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
    public enum Status { NOT_WORKDAY, PENDING, EXTRAORDINARY, ON_TIME, INCOMPLETE, LATE, ABSENT, JUSTIFIED }

    /** Whether the employee went to work that day. {@code PENDING_EXIT}: their shift has ended and the exit is missing. */
    public enum Presence { PRESENT, ABSENT, PENDING_EXIT }

    /**
     * Summary of a day. {@code events} explains where the points come from. {@code presence} is null if there is nothing
     * to say (the shift has not started yet). Today, {@code expectedMinutes} only counts until now.
     */
    public record Day(LocalDate date, LocalTime entry, LocalTime exit, Status status, int points, List<String> events,
                      Presence presence, long workedMinutes, long expectedMinutes) {
    }

    /**
     * {@code overtimeMinutes}: time outside working hours on working days.
     * {@code extraordinaryMinutes}: time worked on non-working days.
     * {@code workedMinutes} is all the time at work and {@code expectedMinutes} what the schedule asked for.
     */
    public record Stats(int workedDays, int onTime, int lateArrivals, int absences, int earlyExits, int missingExits,
                        int extraordinaryDays, long overtimeMinutes, long extraordinaryMinutes,
                        long workedMinutes, long expectedMinutes) {
    }

    /** Ranking entry (without the daily detail). */
    public record Summary(String employeeId, String fullName, int points, String level, int currentStreak, Stats stats) {
    }

    public Summary summary() {
        return new Summary(employeeId, fullName, points, level, currentStreak, stats);
    }
}
