package software.ulpgc.employee.client.model;

import java.time.Instant;

/** A modification recorded by the employee-service. */
public record Change(Instant ts, Entity entity, String entityId, Action action, String details) {
    public enum Entity {
        EMPLOYEE("Empleado"), SCHEDULE("Horario"), GROUP("Grupo"), ASSIGNMENT("Asignación");

        private final String label;

        Entity(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum Action {
        CREATED("Alta"), UPDATED("Modificación"), DELETED("Baja");

        private final String label;

        Action(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
