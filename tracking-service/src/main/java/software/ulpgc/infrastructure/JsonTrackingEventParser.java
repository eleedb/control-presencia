package software.ulpgc.infrastructure;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.architecture.ports.processing.TrackingEventParser;

import java.time.Instant;

public class JsonTrackingEventParser implements TrackingEventParser {
    @Override
    public TrackingEvent parse(String input) {
        return new TrackingEvent(
                Instant.now(),
                new Building("123", "facultad"),
                new Employee("Nombre", "Apellidos", "Puesto"),
                TrackingEvent.Type.In
        );
    }
}
