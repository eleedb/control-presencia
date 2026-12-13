package software.ulpgc.infrastructure.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.domain.control.AttendanceRegistry;
import software.ulpgc.architecture.domain.control.AttendanceRegistry.Result;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.common.contract.AttendanceMessage;
import software.ulpgc.common.json.Json;

/**
 * Turns an attendance message (contract {@link AttendanceMessage}) into an {@link AttendanceRecord}
 * and registers it. It is separate from the JMS listener so it can be tested without a broker.
 */
public class AttendanceMessageHandler {
    private static final Logger log = LoggerFactory.getLogger(AttendanceMessageHandler.class);

    private final AttendanceRegistry registry;

    public AttendanceMessageHandler(AttendanceRegistry registry) {
        this.registry = registry;
    }

    public Result handle(String json) {
        AttendanceMessage message = Json.<AttendanceMessage>read(json, AttendanceMessage.class).requireComplete();
        AttendanceRecord record = toRecord(message);
        Result result = registry.register(record);
        log(result, record);
        return result;
    }

    private static void log(Result result, AttendanceRecord record) {
        switch (result) {
            case REGISTERED -> log.info("Fichaje registrado: {}", record);
            case UNKNOWN_EMPLOYEE -> log.warn("Fichaje descartado (empleado desconocido): {}", record);
            case DUPLICATE_ENTRY -> log.warn("Fichaje descartado (ya hay una entrada abierta): {}", record);
            case OUT_OF_PERIOD -> log.warn("Fichaje descartado (fecha fuera de periodo): {}", record);
            case NO_OPEN_ENTRY -> log.warn("Salida sin entrada abierta que cerrar: {}", record);
        }
    }

    static AttendanceRecord toRecord(AttendanceMessage m) {
        return new AttendanceRecord(m.employee().id(), m.building().id(), m.building().name(), m.ts(),
                switch (m.type()) {
                    case IN -> AttendanceRecord.Type.IN;
                    case OUT -> AttendanceRecord.Type.OUT;
                });
    }
}
