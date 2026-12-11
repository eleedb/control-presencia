package software.ulpgc.employee.client.model;

import java.time.Duration;
import java.util.List;

/** Points and level rules published by the employee-service, so the clients do not have to copy them. */
public record ScoringRules(Policy policy, List<Level> levels) {

    public record Policy(Duration tolerance, int onTimeEntry, int fullDayExit, int missingExit, int absence,
                         int pointsPerHour, int extraordinaryPointsPerHour, int streakLength, int streakBonus) {
    }

    public record Level(String label, int minPoints) {
    }
}
