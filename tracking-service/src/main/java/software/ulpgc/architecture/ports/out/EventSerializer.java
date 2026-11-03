package software.ulpgc.architecture.ports.out;

import software.ulpgc.architecture.model.Event;

public interface EventSerializer {
    String serialize(Event event);
}
