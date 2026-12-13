package software.ulpgc.architecture.domain.control.scoring;

import java.time.LocalDateTime;

/** Time helpers shared by the scoring rules. */
public final class Times {
    private Times() {
    }

    public static LocalDateTime earliest(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }

    public static LocalDateTime latest(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    /** Readable duration for the daily detail: 45 → "45 min", 60 → "1 h", 75 → "1 h 15 min". */
    public static String format(long minutes) {
        long h = minutes / 60;
        long m = minutes % 60;
        if (h == 0) return m + " min";
        return m == 0 ? h + " h" : h + " h " + m + " min";
    }
}
