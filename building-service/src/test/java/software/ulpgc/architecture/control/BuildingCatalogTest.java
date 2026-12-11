package software.ulpgc.architecture.control;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.ports.BuildingRepository;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.NotFoundException;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class BuildingCatalogTest {
    private final BuildingRepository repository = new BuildingRepository() {
        private final Map<String, Building> buildings = new TreeMap<>();

        public List<Building> findAll() {
            return List.copyOf(buildings.values());
        }

        public Optional<Building> findById(String id) {
            return Optional.ofNullable(buildings.get(id));
        }

        public void save(Building building) {
            buildings.put(building.id(), building);
        }

        public boolean delete(String id) {
            return buildings.remove(id) != null;
        }
    };
    private final BuildingCatalog catalog = new BuildingCatalog(repository);

    @Test
    void solo_los_edificios_activos_son_validos_para_fichar() {
        catalog.create(new Building("B1", "Informática", "", true));
        catalog.create(new Building("B2", "Biblioteca", "", false));
        assertTrue(catalog.validate("B1").isPresent());
        assertTrue(catalog.validate("B2").isEmpty());
        assertTrue(catalog.validate("B9").isEmpty());
    }

    @Test
    void no_se_puede_repetir_el_id() {
        catalog.create(new Building("B1", "Informática", "", true));
        assertThrows(ConflictException.class, () -> catalog.create(new Building("B1", "Otro", "", true)));
    }

    @Test
    void modificar_usa_el_id_de_la_ruta_y_falla_si_no_existe() {
        catalog.create(new Building("B1", "Informática", "", true));
        Building updated = catalog.update("B1", new Building("XX", "Informática II", "Tafira", false));
        assertEquals("B1", updated.id());
        assertFalse(catalog.get("B1").active());
        assertThrows(NotFoundException.class, () -> catalog.update("B9", updated));
    }

    @Test
    void borrar_un_edificio_inexistente_falla() {
        assertThrows(NotFoundException.class, () -> catalog.delete("B1"));
    }
}
