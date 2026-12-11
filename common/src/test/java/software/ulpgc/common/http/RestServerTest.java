package software.ulpgc.common.http;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.common.error.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.common.http.Response.*;

/** Tests server and client together: routes, parameters and error mapping in both directions. */
class RestServerTest {
    record Item(String id, String name) {
    }

    private final RestServer server = new RestServer(0);
    private RestClient client;

    @BeforeEach
    void start() throws IOException {
        server.get("/items", r -> ok(List.of(new Item("1", "uno"))))
              .get("/items/{id}", r -> {
                  if (!r.param("id").equals("1")) throw new NotFoundException("No existe " + r.param("id"));
                  return ok(new Item("1", "uno"));
              })
              .post("/items", r -> {
                  Item item = r.bodyAs(Item.class);
                  if (item.name() == null) throw new InvalidDataException("Falta el nombre");
                  if (item.id().equals("1")) throw new ConflictException("Ya existe");
                  return created(item);
              })
              .delete("/items/{id}", r -> noContent())
              .get("/boom", r -> {
                  throw new IllegalStateException("fallo interno");
              });
        server.start();
        client = new RestClient("http://localhost:" + server.port() + "/");
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void responde_json_y_lee_parametros_de_ruta() {
        Item[] items = client.get("/items", Item[].class);
        assertEquals(List.of(new Item("1", "uno")), List.of(items));
        assertEquals("uno", client.<Item>get("/items/1", Item.class).name());
        assertEquals(new Item("2", "dos"), client.post("/items", new Item("2", "dos"), Item.class));
        assertDoesNotThrow(() -> client.delete("/items/2"));
    }

    @Test
    void los_errores_de_negocio_viajan_con_su_tipo_y_mensaje() {
        NotFoundException notFound = assertThrows(NotFoundException.class, () -> client.get("/items/9", Item.class));
        assertEquals("No existe 9", notFound.getMessage());
        assertThrows(InvalidDataException.class, () -> client.post("/items", new Item("3", null), Item.class));
        assertThrows(ConflictException.class, () -> client.post("/items", new Item("1", "uno"), Item.class));
    }

    @Test
    void json_mal_formado_es_400_y_ruta_desconocida_404() {
        assertThrows(InvalidDataException.class, () -> client.post("/items", "{no es json", Item.class));
        assertThrows(NotFoundException.class, () -> client.get("/nada", Map.class));
    }

    @Test
    void metodo_no_permitido_es_405() {
        ServiceUnavailableException e = assertThrows(ServiceUnavailableException.class, () -> client.put("/items", Map.of(), Map.class));
        assertEquals("Método no permitido", e.getMessage());
    }

    @Test
    void un_error_inesperado_es_500_sin_detalles_internos() {
        ServiceUnavailableException e = assertThrows(ServiceUnavailableException.class, () -> client.get("/boom", Map.class));
        assertEquals("Error interno del servidor", e.getMessage());
        assertFalse(e.getMessage().contains("fallo interno"));
    }

    @Test
    void servicio_caido_lanza_service_unavailable() {
        RestClient offline = new RestClient("http://localhost:1");
        assertThrows(ServiceUnavailableException.class, () -> offline.get("/items", Map.class));
    }
}
