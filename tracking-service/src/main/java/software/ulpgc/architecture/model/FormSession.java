package software.ulpgc.architecture.model;

import java.time.Instant;

/**
 * Created when someone opens the form with a valid QR code. This gives the employee
 * a few minutes to fill in their data even if the QR has already changed,
 * but it can only be used once.
 */
public record FormSession(String token, Building building, TrackingEvent.Type type, Instant expiresAt, int failedAttempts) {
    public FormSession(String token, Building building, TrackingEvent.Type type, Instant expiresAt) {
        this(token, building, type, expiresAt, 0);
    }

    public boolean isExpired(Instant now) {
        return now.isAfter(expiresAt);
    }

    public FormSession withFailedAttempt() {
        return new FormSession(token, building, type, expiresAt, failedAttempts + 1);
    }
}
