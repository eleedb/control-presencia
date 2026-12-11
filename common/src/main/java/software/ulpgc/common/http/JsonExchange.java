package software.ulpgc.common.http;

import com.sun.net.httpserver.HttpExchange;
import software.ulpgc.common.json.Json;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Turns a JDK HTTP exchange into a {@link Request} and writes the {@link Response} as JSON. */
final class JsonExchange {
    private JsonExchange() {
    }

    static Request read(HttpExchange exchange, Map<String, String> params) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return new Request(exchange.getRequestMethod(), params, QueryString.parse(exchange.getRequestURI().getRawQuery()), body);
    }

    static void write(HttpExchange exchange, Response response) throws IOException {
        if (response.body() == null) {
            exchange.sendResponseHeaders(response.status(), -1);
            return;
        }
        byte[] bytes = Json.write(response.body()).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(response.status(), bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
