package software.ulpgc.common.http;

/** Handles one route of the {@link RestServer}. */
@FunctionalInterface
public interface Handler {
    Response handle(Request request);
}
