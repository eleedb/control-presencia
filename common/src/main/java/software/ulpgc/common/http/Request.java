package software.ulpgc.common.http;

import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.json.Json;

import java.util.Map;

/** Request received by a {@link Handler}: path parameters, query parameters and the JSON body. */
public record Request(String method, Map<String, String> params, Map<String, String> query, String body) {
    public String param(String name) {
        return params.get(name);
    }

    public <T> T bodyAs(Class<T> type) {
        T value = Json.read(body, type);
        if (value == null) throw new InvalidDataException("El cuerpo de la petición está vacío");
        return value;
    }
}
