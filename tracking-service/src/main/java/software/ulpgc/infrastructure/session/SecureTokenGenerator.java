package software.ulpgc.infrastructure.session;

import software.ulpgc.architecture.ports.out.TokenGenerator;

import java.security.SecureRandom;
import java.util.HexFormat;

/** Random 128-bit tokens in hexadecimal. */
public class SecureTokenGenerator implements TokenGenerator {
    private static final int BYTES = 16;
    private final SecureRandom random = new SecureRandom();

    @Override
    public String next() {
        byte[] bytes = new byte[BYTES];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
