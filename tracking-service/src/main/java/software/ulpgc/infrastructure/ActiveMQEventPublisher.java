package software.ulpgc.infrastructure;

import software.ulpgc.architecture.model.Event;
import software.ulpgc.architecture.ports.out.EventPublisher;
import software.ulpgc.architecture.ports.out.EventSerializer;

public class ActiveMQEventPublisher implements EventPublisher {
    private final EventSerializer serializer;

    public ActiveMQEventPublisher(EventSerializer serializer) {
        this.serializer = serializer;
    }

    @Override
    public void publish(Event event) {
        String serialized = serializer.serialize(event);
        System.out.println("Enviando evento a ActiveMq:" + event);
    }
}
