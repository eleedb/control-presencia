package software.ulpgc.infrastructure.crypto;

import software.ulpgc.architecture.ports.PinHasher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Stores the PIN as the SHA-256 of {@code id:pin}. It is the same algorithm used before,
 * now behind the {@link PinHasher} port so it can be replaced without touching the domain.
 */
public class Sha256PinHasher implements PinHasher {
    @Override
    public String hash(String employeeId, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest((employeeId + ":" + pin).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        }
    }

    @Override
    public boolean matches(String employeeId, String pin, String storedHash) {
        byte[] expected = storedHash.getBytes(StandardCharsets.UTF_8);
        byte[] actual = hash(employeeId, pin).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, actual);
    }
}
