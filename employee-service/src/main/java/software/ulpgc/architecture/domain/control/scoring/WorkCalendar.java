package software.ulpgc.architecture.domain.control.scoring;

import java.time.LocalDate;

/** Decides which days are working days. Allows adding holidays or other calendars without touching the calculation. */
public interface WorkCalendar {
    boolean isWorkday(LocalDate date);
}
