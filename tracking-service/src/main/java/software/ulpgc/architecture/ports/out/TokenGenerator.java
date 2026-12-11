package software.ulpgc.architecture.ports.out;

/** Generates unguessable ids for the form sessions. */
@FunctionalInterface
public interface TokenGenerator {
    String next();
}
