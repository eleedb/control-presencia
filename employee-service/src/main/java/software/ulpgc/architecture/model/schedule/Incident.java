package software.ulpgc.architecture.model.schedule;

import software.ulpgc.common.error.InvalidDataException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Something that changes what was expected of an employee according to their schedule (incidencia).
 * It can last whole days (holidays) or some hours (a medical appointment). The time of a justified incident is not
 * an absence; an unjustified one is only a record of what happened.
 *
 * @param id null while it has not been saved
 */
public record Incident(String id, String employeeId, Type type, boolean justified,
                       LocalDateTime start, LocalDateTime end, String notes) {
    public enum Type {
        HOLIDAYS("Vacaciones"),
        SICK_LEAVE("Baja médica"),
        PERMIT("Permiso"),
        MISSING_RECORD("Fichaje olvidado"),
        OTHER("Otra");

        public final String label;

        Type(String label) {
            this.label = label;
        }
    }

    public Incident {
        if (employeeId == null || employeeId.isBlank()) throw new InvalidDataException("Indica el empleado de la incidencia");
        if (type == null) throw new InvalidDataException("El tipo de incidencia es obligatorio");
        if (start == null || end == null) throw new InvalidDataException("La incidencia necesita inicio y fin");
        if (!end.isAfter(start)) throw new InvalidDataException("La incidencia debe terminar después de empezar");
        employeeId = employeeId.trim();
        notes = notes == null ? "" : notes.trim();
    }

    public Incident withId(String id) {
        return new Incident(id, employeeId, type, justified, start, end, notes);
    }

    /** Whether it goes from midnight to midnight, that is, it affects complete days. */
    public boolean wholeDays() {
        return start.toLocalTime().equals(LocalTime.MIDNIGHT) && end.toLocalTime().equals(LocalTime.MIDNIGHT);
    }

    /** Last day with some time of the incident: if it ends at midnight it is the day before. */
    public LocalDate lastDay() {
        return end.minusNanos(1).toLocalDate();
    }

    /** Whether {@code date} is one of its days. Only for incidents of whole days. */
    public boolean includes(LocalDate date) {
        return !date.isBefore(start.toLocalDate()) && date.isBefore(end.toLocalDate());
    }

    /** Whether the incident affects some part of {@code period}. */
    public boolean affects(WorkPeriod period) {
        return start.isBefore(period.end()) && end.isAfter(period.start());
    }
}
