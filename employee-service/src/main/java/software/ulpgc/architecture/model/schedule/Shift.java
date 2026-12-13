package software.ulpgc.architecture.model.schedule;

import software.ulpgc.common.error.InvalidDataException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Work of one day (turno): one slot for a continuous shift, two or more for a split one (morning and afternoon).
 * The slots are in working order: a slot that starts earlier than the end of the previous one belongs to
 * the following day, so 22:00-02:00, 03:00-06:00 is a night shift with a break.
 */
public record Shift(String code, String name, List<TimeSlot> slots) {
    private static final Duration MAX_SPAN = Duration.ofDays(1);

    public Shift {
        if (code == null || code.isBlank()) throw new InvalidDataException("El código del turno es obligatorio");
        code = code.trim();
        if (code.equals(Schedule.REST))
            throw new InvalidDataException("El código \"" + Schedule.REST + "\" está reservado para los descansos");
        name = name == null || name.isBlank() ? code : name.trim();
        if (slots == null || slots.isEmpty())
            throw new InvalidDataException("El turno " + code + " necesita al menos un tramo");
        slots = List.copyOf(slots);
        checkSpan(code, slots);
    }

    /** The slots placed on {@code date}, the day on which the shift starts. */
    public List<WorkPeriod> on(LocalDate date) {
        return place(slots, date);
    }

    public Duration duration() {
        return slots.stream().map(TimeSlot::duration).reduce(Duration.ZERO, Duration::plus);
    }

    private static void checkSpan(String code, List<TimeSlot> slots) {
        List<WorkPeriod> periods = place(slots, LocalDate.EPOCH);
        Duration span = Duration.between(periods.getFirst().start(), periods.getLast().end());
        if (span.compareTo(MAX_SPAN) > 0)
            throw new InvalidDataException("Los tramos del turno " + code + " se solapan o no están en orden");
    }

    private static List<WorkPeriod> place(List<TimeSlot> slots, LocalDate date) {
        List<WorkPeriod> periods = new ArrayList<>();
        LocalDateTime previousEnd = date.atStartOfDay();
        for (TimeSlot slot : slots) {
            LocalDateTime start = previousEnd.with(slot.start());
            if (start.isBefore(previousEnd)) start = start.plusDays(1);
            previousEnd = start.plus(slot.duration());
            periods.add(new WorkPeriod(start, previousEnd));
        }
        return periods;
    }
}
