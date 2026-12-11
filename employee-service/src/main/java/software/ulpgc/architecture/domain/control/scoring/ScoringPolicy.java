package software.ulpgc.architecture.domain.control.scoring;

import java.time.Duration;

/**
 * Values of the points system. They can be changed here without touching the rules or the calculation.
 * <p>
 * Time is scored per minute, proportionally: with {@code pointsPerHour = 10},
 * 30 minutes late subtract 5 points and 30 extra minutes add 5. So one hour late
 * subtracts exactly what one hour outside working hours adds.
 */
public record ScoringPolicy(
        Duration tolerance,             // how late an entry can be and still count as on time
        int onTimeEntry,                // on-time entry
        int fullDayExit,                // exit at the scheduled time or later
        int missingExit,                // exit not recorded
        int absence,                    // absence (workday without entry)
        int pointsPerHour,              // per hour late (−), per hour of early exit (−) and per extra hour on a workday (+)
        int extraordinaryPointsPerHour, // per hour worked on a non-working day (extraordinary shift)
        int streakLength,               // every how many consecutive on-time days there is a bonus
        int streakBonus) {

    public static ScoringPolicy standard() {
        return new ScoringPolicy(
                Duration.ofMinutes(5),
                10, 5, -3,
                -20,
                10, 20,
                5, 20);
    }

    /** Points for {@code minutes} minutes at {@code perHour} points per hour. */
    public static int forMinutes(long minutes, int perHour) {
        return (int) Math.round(minutes * perHour / 60.0);
    }
}
