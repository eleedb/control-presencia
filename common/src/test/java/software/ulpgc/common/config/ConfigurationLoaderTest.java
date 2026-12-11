package software.ulpgc.common.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigurationLoaderTest {
    @TempDir
    Path dir;

    @Test
    void sin_fichero_usa_los_valores_por_defecto() {
        ClientConfiguration config = ConfigurationLoader.load(ClientConfiguration.class, dir.resolve("no-existe.json"));
        assertEquals("http://localhost:8082", config.employeeServiceUrl());
    }

    @Test
    void los_campos_del_fichero_sustituyen_a_los_de_por_defecto_y_el_resto_se_conserva() throws IOException {
        Path file = Files.writeString(dir.resolve("configuration.json"), "{\"employee-service-url\": \"http://otro:9000\"}");
        ClientConfiguration config = ConfigurationLoader.load(ClientConfiguration.class, dir.resolve("no-existe.json"), file);
        assertEquals("http://otro:9000", config.employeeServiceUrl());
        assertEquals("http://localhost:8081", config.buildingServiceUrl());
    }
}
