package software.ulpgc.infrastructure;

import org.apache.activemq.ActiveMQConnectionFactory;
import software.ulpgc.architecture.model.Event;
import software.ulpgc.architecture.ports.out.EventPublisher;
import software.ulpgc.architecture.ports.out.EventSerializer;

import javax.jms.*;

public class ActiveMQEventPublisher implements EventPublisher {

    private final String brokerUrl;
    private final String queueName;
    private final EventSerializer serializer;

    public ActiveMQEventPublisher(String brokerUrl, String queueName, EventSerializer serializer) {
        this.brokerUrl = brokerUrl;
        this.queueName = queueName;
        this.serializer = serializer;
    }

    @Override
    public void publish(Event event) {
        String jsonPayload = serializer.serialize(event);

        ConnectionFactory connectionFactory = new ActiveMQConnectionFactory(brokerUrl);
        try (Connection connection = connectionFactory.createConnection()) {
            connection.start();

            publish(connection, jsonPayload);
        } catch (JMSException e) {
            throw new RuntimeException("Error al publicar el evento en ActiveMQ", e);
        }
    }

    private void publish(Connection connection, String jsonPayload) throws JMSException {
        try (Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE)) {
            Destination destination = session.createQueue(queueName);

            publish(jsonPayload, session, destination);
        }
    }

    private static void publish(String jsonPayload, Session session, Destination destination) throws JMSException {
        try (MessageProducer producer = session.createProducer(destination)) {
            publish(jsonPayload, session, producer);
        }
    }

    private static void publish(String jsonPayload, Session session, MessageProducer producer) throws JMSException {
        TextMessage message = session.createTextMessage(jsonPayload);
        producer.send(message);
        System.out.println(" [x] Evento enviado a ActiveMQ: " + jsonPayload);
    }
}