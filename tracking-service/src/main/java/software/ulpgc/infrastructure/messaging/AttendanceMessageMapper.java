package software.ulpgc.infrastructure.messaging;

import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.common.contract.AttendanceMessage;
import software.ulpgc.common.contract.AttendanceType;
import software.ulpgc.common.json.Json;

/** Turns the domain {@link TrackingEvent} into the contract message shared with the employee-service. */
public final class AttendanceMessageMapper {
    private AttendanceMessageMapper() {
    }

    public static AttendanceMessage toMessage(TrackingEvent event) {
        return new AttendanceMessage(event.ts(),
                new AttendanceMessage.BuildingRef(event.building().id(), event.building().name()),
                new AttendanceMessage.EmployeeRef(event.employee().id(), event.employee().name(), event.employee().surname()),
                switch (event.type()) {
                    case IN -> AttendanceType.IN;
                    case OUT -> AttendanceType.OUT;
                });
    }

    public static String toJson(TrackingEvent event) {
        return Json.write(toMessage(event));
    }
}
