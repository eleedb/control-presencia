package software.ulpgc.architecture.model.schedule;

import software.ulpgc.common.error.InvalidDataException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Definition of a schedule (horario): its shifts and the cycle of days that repeats.
 * Each element of {@code days} is the code of the shift worked that day, or {@link #REST}.
 * It does not say who works it nor when: that is the {@link ScheduleAssignment}.
 */
public record Schedule(String id, String name, Type type, List<Shift> shifts, List<String> days) {
    public enum Type {
        /** Seven days, from Monday to Sunday. */
        WEEKLY,
        /** A cycle of any length that starts on the first day of the assignment (turnos rotatorios). */
        ROTATING
    }

    /** Code of a day without work. */
    public static final String REST = "-";
    public static final int WEEK = 7;
    public static final int MAX_DAYS = 84;

    public Schedule {
        if (id == null || id.isBlank()) throw new InvalidDataException("El id del horario es obligatorio");
        if (name == null || name.isBlank()) throw new InvalidDataException("El nombre del horario es obligatorio");
        if (type == null) throw new InvalidDataException("El tipo de horario debe ser WEEKLY o ROTATING");
        if (shifts == null || shifts.isEmpty()) throw new InvalidDataException("El horario necesita al menos un turno");
        id = id.trim();
        name = name.trim();
        shifts = List.copyOf(shifts);
        checkDays(type, days);
        checkCodes(shifts, days);
        days = List.copyOf(days);
        checkOverlaps(shifts, days);
    }

    public Schedule withId(String id) {
        return new Schedule(id, name, type, shifts, days);
    }

    /**
     * The shift that starts on {@code date}, or empty if it is a rest day.
     *
     * @param cycleStart date of the first day of the cycle; only used by rotating schedules
     */
    public Optional<Shift> shiftOn(LocalDate date, LocalDate cycleStart) {
        int day = switch (type) {
            case WEEKLY -> date.getDayOfWeek().ordinal();
            case ROTATING -> Math.floorMod(ChronoUnit.DAYS.between(cycleStart, date), days.size());
        };
        return find(shifts, days.get(day));
    }

    private static Optional<Shift> find(List<Shift> shifts, String code) {
        return shifts.stream().filter(s -> s.code().equals(code)).findFirst();
    }

    private static void checkDays(Type type, List<String> days) {
        if (days == null || days.isEmpty()) throw new InvalidDataException("El horario necesita los días del ciclo");
        if (type == Type.WEEKLY && days.size() != WEEK)
            throw new InvalidDataException("Un horario semanal debe tener 7 días, de lunes a domingo");
        if (days.size() > MAX_DAYS) throw new InvalidDataException("El ciclo no puede tener más de " + MAX_DAYS + " días");
        if (days.stream().allMatch(REST::equals)) throw new InvalidDataException("El ciclo necesita al menos un día de trabajo");
    }

    private static void checkCodes(List<Shift> shifts, List<String> days) {
        Set<String> codes = new HashSet<>();
        for (Shift shift : shifts)
            if (!codes.add(shift.code())) throw new InvalidDataException("Hay dos turnos con el código " + shift.code());
        for (String day : days)
            if (!REST.equals(day) && !codes.contains(day)) throw new InvalidDataException("No existe el turno " + day);
    }

    /** A shift that passes midnight must end before the one of the following day starts. The cycle repeats, so the last day is followed by the first. */
    private static void checkOverlaps(List<Shift> shifts, List<String> days) {
        LocalDate date = LocalDate.EPOCH;
        for (int i = 0; i < days.size(); i++) {
            Optional<Shift> today = find(shifts, days.get(i));
            Optional<Shift> tomorrow = find(shifts, days.get((i + 1) % days.size()));
            if (today.isEmpty() || tomorrow.isEmpty()) continue;
            LocalDateTime end = today.get().on(date).getLast().end();
            LocalDateTime nextStart = tomorrow.get().on(date.plusDays(1)).getFirst().start();
            if (end.isAfter(nextStart))
                throw new InvalidDataException("El turno " + today.get().code() + " del día " + (i + 1)
                        + " se solapa con el turno " + tomorrow.get().code() + " del día siguiente");
        }
    }
}
