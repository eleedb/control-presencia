package software.ulpgc.infrastructure;

import software.ulpgc.architecture.domain.control.ScheduleCatalog;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.Shift;
import software.ulpgc.architecture.model.schedule.TimeSlot;

import java.time.LocalTime;
import java.util.List;

/** Example schedules created the first time the service starts: an office, a restaurant and a hospital. */
public final class SampleSchedules {
    private SampleSchedules() {
    }

    /** Creates the examples only if there are no schedules yet. */
    public static void create(ScheduleCatalog catalog) {
        if (!catalog.list().isEmpty()) return;
        catalog.create(office());
        catalog.create(restaurant());
        catalog.create(hospital());
        catalog.create(hospitalNights());
    }

    /** Continuous shift from Monday to Friday. */
    private static Schedule office() {
        Shift morning = new Shift("M", "Mañana", List.of(slot(8, 15)));
        return new Schedule("OFICINA", "Oficina (turno corrido)", Schedule.Type.WEEKLY,
                List.of(morning), List.of("M", "M", "M", "M", "M", "-", "-"));
    }

    /** Split shift, lunch and dinner, from Wednesday to Sunday. */
    private static Schedule restaurant() {
        Shift split = new Shift("P", "Partido", List.of(slot(12, 16), slot(20, 0)));
        return new Schedule("RESTAURANTE", "Restaurante (turno partido)", Schedule.Type.WEEKLY,
                List.of(split), List.of("-", "-", "P", "P", "P", "P", "P"));
    }

    /** Rotation of mornings, afternoons and nights: four groups that start two days apart cover the 24 hours. */
    private static Schedule hospital() {
        Shift morning = new Shift("M", "Mañana", List.of(slot(8, 15)));
        Shift afternoon = new Shift("T", "Tarde", List.of(slot(15, 22)));
        return new Schedule("HOSPITAL", "Hospital (mañana, tarde y noche)", Schedule.Type.ROTATING,
                List.of(morning, afternoon, night()), List.of("M", "M", "T", "T", "N", "N", "-", "-"));
    }

    /** Only nights: two worked and two free. */
    private static Schedule hospitalNights() {
        return new Schedule("HOSPITAL-NOCHES", "Hospital (solo noches)", Schedule.Type.ROTATING,
                List.of(night()), List.of("N", "N", "-", "-"));
    }

    /** It ends on the following day. */
    private static Shift night() {
        return new Shift("N", "Noche", List.of(slot(22, 8)));
    }

    private static TimeSlot slot(int startHour, int endHour) {
        return new TimeSlot(LocalTime.of(startHour, 0), LocalTime.of(endHour, 0));
    }
}
