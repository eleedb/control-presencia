package software.ulpgc.common.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

/**
 * Mini REST/JSON server on top of the JDK HttpServer, with routes like {@code /buildings/{id}}.
 * It finds the {@link Route} matching each request and runs it; reading and writing JSON is done by
 * {@link JsonExchange}.
 * Errors are mapped to HTTP codes in {@link ErrorResponses}.
 */
public class RestServer {
    private final List<Route> routes = new ArrayList<>();
    private final int port;
    private HttpServer server;

    /** @param port listening port; 0 picks a free one. */
    public RestServer(int port) {
        this.port = port;
    }

    public RestServer get(String path, Handler h) {
        return route("GET", path, h);
    }

    public RestServer post(String path, Handler h) {
        return route("POST", path, h);
    }

    public RestServer put(String path, Handler h) {
        return route("PUT", path, h);
    }

    public RestServer delete(String path, Handler h) {
        return route("DELETE", path, h);
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", this::dispatch);
        server.start();
    }

    public void stop() {
        if (server != null) server.stop(0);
    }

    /** Actual listening port (after {@link #start()}). */
    public int port() {
        return server == null ? port : server.getAddress().getPort();
    }

    private RestServer route(String method, String path, Handler handler) {
        routes.add(new Route(method, path, handler));
        return this;
    }

    private void dispatch(HttpExchange exchange) throws IOException {
        try (exchange) {
            JsonExchange.write(exchange, respond(exchange));
        }
    }

    private Response respond(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getRawPath();
        String method = exchange.getRequestMethod();
        boolean pathMatched = false;
        for (Route route : routes) {
            Optional<Map<String, String>> params = route.match(path);
            if (params.isEmpty()) continue;
            pathMatched = true;
            if (route.method().equals(method)) return invoke(route.handler(), JsonExchange.read(exchange, params.get()));
        }
        return pathMatched ? ErrorResponses.error(405, "Método no permitido") : ErrorResponses.error(404, "Recurso no encontrado");
    }

    private static Response invoke(Handler handler, Request request) {
        try {
            return handler.handle(request);
        } catch (RuntimeException e) {
            return ErrorResponses.from(e, request);
        }
    }
}
