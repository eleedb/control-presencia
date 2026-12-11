package software.ulpgc.architecture.ports.out;

import software.ulpgc.architecture.model.Building;

import java.util.List;
import java.util.Optional;

/** Access to the building-service. */
public interface BuildingDirectory {
    /** The building if it exists and is active. */
    Optional<Building> validate(String buildingId);

    /** Active buildings, to choose which one the QR terminal shows. */
    List<Building> activeBuildings();
}
