package software.ulpgc.employee.client.model;

import java.time.LocalDateTime;
import java.time.LocalTime;

/** Incident of an employee. If it goes from midnight to midnight it is of whole days. The service sets the id of the new ones. */
public record Incident(String id, String employeeId, Type type, boolean justified,
                       LocalDateTime start, LocalDateTime end, String notes) {
    public enum Type {
        HOLIDAYS("Vacaciones"),
        SICK_LEAVE("Baja médica"),
        PERMIT("Permiso"),
        MISSING_RECORD("Fichaje olvidado"),
        OTHER("Otra");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public boolean wholeDays() {
        return start.toLocalTime().equals(LocalTime.MIDNIGHT) && end.toLocalTime().equals(LocalTime.MIDNIGHT);
    }
}
