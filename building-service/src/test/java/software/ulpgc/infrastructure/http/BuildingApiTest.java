package software.ulpgc.infrastructure.http;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.architecture.control.BuildingCatalog;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;
import software.ulpgc.common.http.RestClient;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.infrastructure.persistence.SqliteBuildingRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests the whole API (HTTP + use cases + SQLite). */
class BuildingApiTest {
    @TempDir
    Path dir;

    private final RestServer server = new RestServer(0);
    private RestClient client;

    @BeforeEach
    void start() throws IOException {
        new BuildingApi(new BuildingCatalog(SqliteBuildingRepository.open(dir.resolve("b.db").toString()))).register(server);
        server.start();
        client = new RestClient("http://localhost:" + server.port());
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void crear_validar_desactivar_y_borrar() {
        client.post("/buildings", new Building("B1", "Informática", "Tafira", true), Building.class);
        assertTrue(client.<JsonObject>get("/buildings/B1/validate", JsonObject.class).get("valid").getAsBoolean());

        client.put("/buildings/B1", new Building("B1", "Informática", "Tafira", false), Building.class);
        assertFalse(client.<JsonObject>get("/buildings/B1/validate", JsonObject.class).get("valid").getAsBoolean());

        client.delete("/buildings/B1");
        assertThrows(NotFoundException.class, () -> client.get("/buildings/B1", Building.class));
    }

    @Test
    void errores_de_negocio_con_su_codigo() {
        client.post("/buildings", new Building("B1", "Informática", "", true), Building.class);
        assertThrows(ConflictException.class, () -> client.post("/buildings", new Building("B1", "Otro", "", true), Building.class));
        assertThrows(InvalidDataException.class, () -> client.post("/buildings", Map.of("id", "B2"), Building.class));
        assertThrows(NotFoundException.class, () -> client.delete("/buildings/B9"));
    }
}
