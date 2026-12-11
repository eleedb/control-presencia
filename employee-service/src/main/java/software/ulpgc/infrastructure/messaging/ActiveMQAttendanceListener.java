package software.ulpgc.infrastructure.messaging;

import com.google.gson.JsonParseException;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.domain.control.AttendanceRegistry.Result;
import software.ulpgc.common.error.InvalidDataException;

import javax.jms.*;
import java.util.List;

/**
 * Consumes the attendance records that tracking-service publishes to ActiveMQ (one queue for entries and one for exits)
 * and passes them to the {@link AttendanceMessageHandler}. It uses "failover:" to reconnect by itself if the broker goes down.
 * <p>
 * Each queue has its own session, so acknowledging a message from one does not acknowledge the other.
 * Since the two queues keep no order between them, an exit may arrive before its entry: in that case
 * it is not acknowledged and ActiveMQ delivers it again; if after several attempts it still has no entry, it is sent to
 * the dead letter queue ({@code ActiveMQ.DLQ}).
 */
public class ActiveMQAttendanceListener implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(ActiveMQAttendanceListener.class);

    private final String brokerUrl;
    private final List<String> queues;
    private final AttendanceMessageHandler handler;
    private Connection connection;

    public ActiveMQAttendanceListener(String brokerUrl, String entriesQueue, String exitsQueue,
                                      AttendanceMessageHandler handler) {
        this.brokerUrl = brokerUrl.startsWith("failover:") ? brokerUrl : "failover:(" + brokerUrl + ")";
        this.queues = List.of(entriesQueue, exitsQueue);
        this.handler = handler;
    }

    public void start() throws JMSException {
        connection = new ActiveMQConnectionFactory(brokerUrl).createConnection();
        for (String queue : queues) {
            Session session = connection.createSession(false, Session.CLIENT_ACKNOWLEDGE);
            session.createConsumer(session.createQueue(queue)).setMessageListener(m -> onMessage(session, m));
        }
        connection.start();
        log.info("Escuchando fichajes en las colas {} de {}", queues, brokerUrl);
    }

    private void onMessage(Session session, Message message) {
        try {
            if (message instanceof TextMessage text) {
                if (handler.handle(text.getText()) == Result.NO_OPEN_ENTRY) {
                    session.recover(); // not acknowledged: retried in case its entry has not arrived yet
                    return;
                }
            } else {
                log.warn("Mensaje ignorado: no es de texto ({})", message.getClass().getSimpleName());
            }
            message.acknowledge();
        } catch (InvalidDataException | JsonParseException e) {
            // a malformed message can never be processed: acknowledge it so it does not block the queue
            log.error("Mensaje de fichaje no válido, se descarta: {}", e.getMessage());
            acknowledge(message);
        } catch (JMSException e) {
            log.error("Error de JMS leyendo el mensaje; se volverá a entregar", e);
        } catch (RuntimeException e) {
            // temporary failure (e.g. database busy): not acknowledged, ActiveMQ will retry it
            log.error("No se pudo guardar el fichaje; se reintentará", e);
            throw e;
        }
    }

    private static void acknowledge(Message message) {
        try {
            message.acknowledge();
        } catch (JMSException e) {
            log.error("No se pudo confirmar el mensaje", e);
        }
    }

    @Override
    public void close() throws JMSException {
        if (connection != null) connection.close();
    }
}
