package software.ulpgc.architecture.model;

import java.time.Instant;

/**
 * Attendance code shown in the QR. It is different for each building and for
 * entry/exit, and it changes every period (30 s by default).
 */
public record AttendanceCode(String code, String buildingId, TrackingEvent.Type type, Instant validUntil) {
}
