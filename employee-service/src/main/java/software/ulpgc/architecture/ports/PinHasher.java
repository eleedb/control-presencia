package software.ulpgc.architecture.ports;

/** Transforms the PIN before storing it and checks whether a PIN matches the stored one. */
public interface PinHasher {
    String hash(String employeeId, String pin);

    boolean matches(String employeeId, String pin, String storedHash);
}
