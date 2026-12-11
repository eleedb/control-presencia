package software.ulpgc.architecture.domain.control.scoring;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * What the rules need to know about a day to score it.
 *
 * @param entry   first entry of the day, or null
 * @param exit    latest exit after the entry, or null
 * @param start   start time of the employee's schedule
 * @param end     end time of the employee's schedule
 * @param workday whether it is a working day according to the {@link WorkCalendar}
 * @param past    whether the day is already over (it is before today)
 * @param over    whether the end time has passed (the day is before today or it is already later than {@code end})
 */
public record WorkDay(LocalDate date, LocalTime entry, LocalTime exit, LocalTime start, LocalTime end,
                      boolean workday, boolean past, boolean over) {

    public boolean hasEntry() {
        return entry != null;
    }

    public boolean hasExit() {
        return exit != null;
    }
}
