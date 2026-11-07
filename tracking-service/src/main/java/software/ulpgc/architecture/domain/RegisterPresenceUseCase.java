package software.ulpgc.architecture.domain;

import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.architecture.ports.in.DeviceReader;
import software.ulpgc.architecture.ports.out.EventPublisher;
import software.ulpgc.architecture.ports.processing.TrackingEventParser;

public class RegisterPresenceUseCase implements UseCase {
    private final DeviceReader reader;
    private final TrackingEventParser parser;
    private final EventPublisher publisher;

    public RegisterPresenceUseCase(DeviceReader reader, TrackingEventParser parser, EventPublisher publisher) {
        this.reader = reader;
        this.parser = parser;
        this.publisher = publisher;
    }

    @Override
    public void execute() {
        String read = reader.read();
        TrackingEvent event = parser.parse(read);
        publisher.publish(event);
    }

}