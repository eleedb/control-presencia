package software.ulpgc.common.http;

import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.DomainException;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;

import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Maps errors to HTTP responses without the domain knowing anything about HTTP:
 * {@link NotFoundException} → 404, {@link InvalidDataException} and malformed JSON → 400,
 * {@link ConflictException} → 409. Any other error is unexpected: it is logged and answered with 500.
 */
final class ErrorResponses {
    private static final Logger log = LoggerFactory.getLogger(ErrorResponses.class);

    private ErrorResponses() {
    }

    static Response from(RuntimeException exception, Request request) {
        RuntimeException e = businessCause(exception);
        return switch (e) {
            case NotFoundException nf -> error(404, nf.getMessage());
            case InvalidDataException _, JsonParseException _, DateTimeParseException _ -> error(400, e.getMessage());
            case ConflictException conflict -> error(409, conflict.getMessage());
            default -> {
                log.error("Error inesperado atendiendo {} {}", request.method(), request.params(), e);
                yield error(500, "Error interno del servidor");
            }
        };
    }

    static Response error(int status, String message) {
        return new Response(status, Map.of("error", message == null ? "Error" : message));
    }

    /**
     * Gson wraps exceptions thrown by a record constructor in a generic RuntimeException
     * (for example, a domain validation): we look for the original cause to answer with the right code.
     */
    private static RuntimeException businessCause(RuntimeException e) {
        return Stream.iterate((Throwable) e, Objects::nonNull, Throwable::getCause)
                .filter(t -> t instanceof DomainException || t instanceof DateTimeParseException)
                .map(t -> (RuntimeException) t)
                .findFirst()
                .orElse(e);
    }
}
