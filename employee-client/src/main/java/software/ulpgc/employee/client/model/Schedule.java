package software.ulpgc.employee.client.model;

import java.util.List;

/** Schedule definition of the employee-service: its shifts and, for each day of the cycle, a shift code or "-" to rest. */
public record Schedule(String id, String name, Type type, List<Shift> shifts, List<String> days) {
    /** WEEKLY: from Monday to Sunday. ROTATING: any number of days, counted from the assignment of the schedule. */
    public enum Type {
        WEEKLY("Semanal"), ROTATING("Rotatorio");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Minutes worked in a whole cycle. */
    public long minutes() {
        return days.stream()
                .flatMap(day -> shifts.stream().filter(s -> s.code().equals(day)))
                .mapToLong(Shift::minutes).sum();
    }
}
