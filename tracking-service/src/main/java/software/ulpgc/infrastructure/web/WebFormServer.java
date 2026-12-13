package software.ulpgc.infrastructure.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.domain.FormSessions;
import software.ulpgc.architecture.domain.OpenFormUseCase;
import software.ulpgc.architecture.domain.RegisterPresenceUseCase;
import software.ulpgc.common.http.QueryString;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.concurrent.Executors;

/**
 * HTTP server of the form opened when the QR is scanned. It only handles transport:
 * it reads the request, passes it to the {@link FormController} and sends the HTML page it returns.
 * <pre>
 * GET  /fichar?b={building}&t={IN|OUT}&c={code}   -> form (if the code is valid)
 * POST /fichar                                     -> registers the attendance record
 * </pre>
 */
public class WebFormServer {
    public static final String PATH = "/fichar";
    private static final Logger log = LoggerFactory.getLogger(WebFormServer.class);

    private final FormController controller;
    private final int port;
    private HttpServer server;

    public WebFormServer(OpenFormUseCase openForm, RegisterPresenceUseCase registerPresence,
                         FormSessions sessions, int port, Clock clock) {
        this.controller = new FormController(openForm, registerPresence, sessions, clock);
        this.port = port;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext(PATH, this::handle);
        server.createContext("/", ex -> {
            try (ex) {
                send(ex, new Page(200, FormPages.home()));
            }
        });
        server.start();
    }

    public void stop() {
        if (server != null) server.stop(0);
    }

    /** Actual listening port (after {@link #start()}); useful if 0 was configured. */
    public int port() {
        return server == null ? port : server.getAddress().getPort();
    }

    private void handle(HttpExchange ex) throws IOException {
        try (ex) {
            send(ex, route(ex));
        }
    }

    private Page route(HttpExchange ex) throws IOException {
        try {
            return switch (ex.getRequestMethod()) {
                case "GET" -> controller.showForm(QueryString.parse(ex.getRequestURI().getRawQuery()));
                case "POST" -> controller.submit(QueryString.parse(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
                default -> new Page(405, FormPages.error("Error", "Método no permitido"));
            };
        } catch (RuntimeException e) {
            log.error("Error inesperado atendiendo {} {}", ex.getRequestMethod(), PATH, e);
            return new Page(500, FormPages.error("Error", "Ha ocurrido un error inesperado. Inténtalo de nuevo."));
        }
    }

    private static void send(HttpExchange ex, Page page) throws IOException {
        byte[] bytes = page.html().getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(page.status(), bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
