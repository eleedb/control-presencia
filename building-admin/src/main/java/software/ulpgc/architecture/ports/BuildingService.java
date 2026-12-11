package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.Building;

import java.util.List;

/** building-service operations used by the administrator. */
public interface BuildingService {
    List<Building> list();
    Building create(Building building);
    Building update(Building building);
    void delete(String id);
}
