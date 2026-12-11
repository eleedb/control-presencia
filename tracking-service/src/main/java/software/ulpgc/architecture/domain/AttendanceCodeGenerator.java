package software.ulpgc.architecture.domain;

import software.ulpgc.architecture.model.AttendanceCode;
import software.ulpgc.architecture.model.TrackingEvent;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;

/**
 * Generates codes that change over time (TOTP style):
 * code = HMAC-SHA256(secret, building | type | period) reduced to 6 digits.
 * Since it depends on the secret, nobody can guess the next code without standing in front of the QR.
 */
public class AttendanceCodeGenerator {
    private static final String ALGORITHM = "HmacSHA256";
    private static final int DIGITS_MODULO = 1_000_000;

    private final byte[] secret;
    private final Duration period;

    public AttendanceCodeGenerator(String secret, Duration period) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.period = period;
    }

    public AttendanceCode current(String buildingId, TrackingEvent.Type type, Instant now) {
        long window = windowOf(now);
        Instant validUntil = Instant.ofEpochSecond((window + 1) * period.toSeconds());
        return new AttendanceCode(codeFor(buildingId, type, window), buildingId, type, validUntil);
    }

    /** Accepts the code of the current period and of the previous one, in case the QR changed right when it was scanned. */
    public boolean isValid(String code, String buildingId, TrackingEvent.Type type, Instant now) {
        if (code == null) return false;
        long window = windowOf(now);
        return matches(code, codeFor(buildingId, type, window)) || matches(code, codeFor(buildingId, type, window - 1));
    }

    public Duration period() {
        return period;
    }

    private long windowOf(Instant instant) {
        return instant.getEpochSecond() / period.toSeconds();
    }

    private String codeFor(String buildingId, TrackingEvent.Type type, long window) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret, ALGORITHM));
            mac.update((buildingId + "|" + type + "|").getBytes(StandardCharsets.UTF_8));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(window).array());
            return String.format("%06d", truncate(hash) % DIGITS_MODULO);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(ALGORITHM + " no disponible en esta JVM", e);
        }
    }

    /** RFC 4226 dynamic truncation: 4 bytes starting at an offset given by the last byte. */
    private static int truncate(byte[] hash) {
        int offset = hash[hash.length - 1] & 0x0f;
        return ((hash[offset] & 0x7f) << 24) | ((hash[offset + 1] & 0xff) << 16)
                | ((hash[offset + 2] & 0xff) << 8) | (hash[offset + 3] & 0xff);
    }

    private static boolean matches(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
