package software.ulpgc.architecture.domain.control.scoring;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/** Monday-to-Friday calendar, with an optional list of holidays. */
public class WeekdayCalendar implements WorkCalendar {
    private final Set<LocalDate> holidays;

    public WeekdayCalendar() {
        this(Set.of());
    }

    public WeekdayCalendar(Set<LocalDate> holidays) {
        this.holidays = Set.copyOf(holidays);
    }

    @Override
    public boolean isWorkday(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY && !holidays.contains(date);
    }
}
