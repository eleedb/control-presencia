package software.ulpgc.architecture.control;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.ports.BuildingRepository;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.NotFoundException;

import java.util.List;
import java.util.Optional;

/**
 * building-service use cases: managing buildings (for building-admin)
 * and validating buildings (for tracking-service).
 */
public class BuildingCatalog {
    private final BuildingRepository repository;

    public BuildingCatalog(BuildingRepository repository) {
        this.repository = repository;
    }

    public List<Building> list() {
        return repository.findAll();
    }

    public Building get(String id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    public Building create(Building building) {
        // Input
        boolean exists = repository.findById(building.id()).isPresent();

        // Process
        if (exists) throw new ConflictException("Ya existe un edificio con id " + building.id());

        // Output
        repository.save(building);
        return building;
    }

    /** Updates building {@code id}; the id in the body is ignored. */
    public Building update(String id, Building building) {
        // Input: it must exist
        get(id);

        // Process
        Building updated = building.withId(id);

        // Output
        repository.save(updated);
        return updated;
    }

    public void delete(String id) {
        // Input: it must exist
        get(id);

        // Output
        repository.delete(id);
    }

    /** A building is valid for clocking in if it exists and is active. */
    public Optional<Building> validate(String id) {
        return repository.findById(id).filter(Building::active);
    }

    private static NotFoundException notFound(String id) {
        return new NotFoundException("Edificio no encontrado: " + id);
    }
}
