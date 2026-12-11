package software.ulpgc.infrastructure.messaging;

import org.apache.activemq.ActiveMQConnectionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.architecture.ports.out.EventPublisher;

import javax.jms.*;

/**
 * Publishes each attendance record as a JSON text message (contract {@code AttendanceMessage}) to ActiveMQ:
 * entries to one queue and exits to another.
 * It opens one connection per record: there are few records per minute and this way a broker that is down does not hang the service.
 */
public class ActiveMQEventPublisher implements EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(ActiveMQEventPublisher.class);

    private final ConnectionFactory connectionFactory;
    private final String entriesQueue;
    private final String exitsQueue;

    public ActiveMQEventPublisher(String brokerUrl, String entriesQueue, String exitsQueue) {
        this.connectionFactory = new ActiveMQConnectionFactory(brokerUrl);
        this.entriesQueue = entriesQueue;
        this.exitsQueue = exitsQueue;
    }

    @Override
    public void publish(TrackingEvent event) {
        String json = AttendanceMessageMapper.toJson(event);
        try (Connection connection = connectionFactory.createConnection();
             Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
             MessageProducer producer = session.createProducer(session.createQueue(queueOf(event)))) {
            connection.start();
            producer.send(session.createTextMessage(json));
            log.info("Fichaje enviado a la cola '{}' de ActiveMQ: {}", queueOf(event), json);
        } catch (JMSException e) {
            throw new PublicationException("No se pudo publicar el fichaje en ActiveMQ", e);
        }
    }

    private String queueOf(TrackingEvent event) {
        return switch (event.type()) {
            case IN -> entriesQueue;
            case OUT -> exitsQueue;
        };
    }
}
