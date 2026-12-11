package software.ulpgc.architecture.domain.control.scoring;

/** State carried from one day to the next during a calculation (the streak of on-time days). */
public final class ScoringState {
    private int streak;

    public int streak() {
        return streak;
    }

    public void extendStreak() {
        streak++;
    }

    public void breakStreak() {
        streak = 0;
    }
}
