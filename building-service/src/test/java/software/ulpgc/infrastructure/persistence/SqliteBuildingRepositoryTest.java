package software.ulpgc.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.architecture.model.Building;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqliteBuildingRepositoryTest {
    @TempDir
    Path dir;

    @Test
    void guarda_actualiza_lista_y_borra() {
        SqliteBuildingRepository repository = SqliteBuildingRepository.open(dir.resolve("buildings.db").toString());
        repository.save(new Building("B2", "Biblioteca", "", true));
        repository.save(new Building("B1", "Informática", "Tafira", true));
        repository.save(new Building("B1", "Informática", "Tafira", false));

        assertEquals(List.of("B1", "B2"), repository.findAll().stream().map(Building::id).toList());
        assertFalse(repository.findById("B1").orElseThrow().active());
        assertTrue(repository.delete("B1"));
        assertFalse(repository.delete("B1"));
        assertTrue(repository.findById("B1").isEmpty());
    }

    @Test
    void los_datos_sobreviven_a_reabrir_la_base_de_datos() {
        String file = dir.resolve("buildings.db").toString();
        SqliteBuildingRepository.open(file).save(new Building("B1", "Informática", "", true));
        assertTrue(SqliteBuildingRepository.open(file).findById("B1").isPresent());
    }
}
