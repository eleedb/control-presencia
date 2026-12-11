package software.ulpgc.architecture.domain.control.scoring;

/** What the rules count for the report statistics. */
public enum Metric {
    ON_TIME,
    LATE_ARRIVAL,
    ABSENCE,
    EARLY_EXIT,
    MISSING_EXIT,
    EXTRAORDINARY_DAY,
    OVERTIME_MINUTES,
    EXTRAORDINARY_MINUTES
}
