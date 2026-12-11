package software.ulpgc.architecture.ports.out;

import software.ulpgc.architecture.model.TrackingEvent;

/** Sends the validated attendance records to the rest of the system. */
public interface EventPublisher {
    /** @throws PublicationException if it could not be sent (the record can be retried). */
    void publish(TrackingEvent event);

    class PublicationException extends RuntimeException {
        public PublicationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
