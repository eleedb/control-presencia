package software.ulpgc.common.http;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import software.ulpgc.common.error.*;
import software.ulpgc.common.json.Json;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Minimal JSON client on top of java.net.http, the mirror of {@link RestServer}: the errors answered
 * by the server are turned back into the matching business exception
 * (404 → {@link NotFoundException}, 400 → {@link InvalidDataException}, 409 → {@link ConflictException}).
 * If the service does not answer, or fails in some other way, {@link ServiceUnavailableException} is thrown.
 */
public class RestClient {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);

    private final String baseUrl;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();

    public RestClient(String baseUrl) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public <T> T get(String path, Type type) {
        return send(request(path).GET(), type);
    }

    public <T> T post(String path, Object body, Type type) {
        return send(request(path).POST(json(body)), type);
    }

    public <T> T put(String path, Object body, Type type) {
        return send(request(path).PUT(json(body)), type);
    }

    public void delete(String path) {
        send(request(path).DELETE(), Void.class);
    }

    /** Encodes a path segment (for example, an id with spaces). */
    public static String encode(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json");
    }

    private static HttpRequest.BodyPublisher json(Object body) {
        return HttpRequest.BodyPublishers.ofString(Json.write(body), StandardCharsets.UTF_8);
    }

    private <T> T send(HttpRequest.Builder builder, Type type) {
        HttpResponse<String> response;
        try {
            response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ServiceUnavailableException("No se puede conectar con " + baseUrl + ". ¿Está arrancado el servicio?", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceUnavailableException("Petición a " + baseUrl + " interrumpida", e);
        }
        if (response.statusCode() >= 400) throw errorOf(response);
        if (type == Void.class || response.body().isEmpty()) return null;
        return Json.read(response.body(), type);
    }

    private static RuntimeException errorOf(HttpResponse<String> response) {
        String message = messageOf(response);
        return switch (response.statusCode()) {
            case 400 -> new InvalidDataException(message);
            case 404 -> new NotFoundException(message);
            case 409 -> new ConflictException(message);
            default -> new ServiceUnavailableException(message);
        };
    }

    private static String messageOf(HttpResponse<String> response) {
        try {
            JsonObject json = Json.read(response.body(), JsonObject.class);
            if (json != null && json.has("error")) return json.get("error").getAsString();
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException ignored) {
            // the body is not the expected error JSON: use the generic message
        }
        return "Error HTTP " + response.statusCode();
    }
}
