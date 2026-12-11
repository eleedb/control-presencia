package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.Building;

import java.util.List;
import java.util.Optional;

/** Building storage. */
public interface BuildingRepository {
    List<Building> findAll();

    Optional<Building> findById(String id);

    /** Creates or updates the building. */
    void save(Building building);

    /** Deletes the building; returns false if it did not exist. */
    boolean delete(String id);
}
