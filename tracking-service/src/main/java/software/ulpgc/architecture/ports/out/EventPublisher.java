package software.ulpgc.architecture.ports.out;

import software.ulpgc.architecture.model.Event;

public interface EventPublisher {
    void publish(Event event);
}
