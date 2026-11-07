package software.ulpgc.architecture.ports.processing;

import software.ulpgc.architecture.model.TrackingEvent;

public interface TrackingEventParser {
    TrackingEvent parse(String input);
}
