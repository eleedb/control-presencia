package software.ulpgc.infrastructure;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.ports.BuildingService;
import software.ulpgc.common.http.RestClient;

import java.util.List;

import static software.ulpgc.common.http.RestClient.encode;

/** HTTP adapter for the building-service. */
public class HttpBuildingService implements BuildingService {
    private final RestClient client;

    public HttpBuildingService(String baseUrl) {
        this.client = new RestClient(baseUrl);
    }

    @Override
    public List<Building> list() {
        Building[] buildings = client.get("/buildings", Building[].class);
        return buildings == null ? List.of() : List.of(buildings);
    }

    @Override
    public Building create(Building building) {
        return client.post("/buildings", building, Building.class);
    }

    @Override
    public Building update(Building building) {
        return client.put("/buildings/" + encode(building.id()), building, Building.class);
    }

    @Override
    public void delete(String id) {
        client.delete("/buildings/" + encode(id));
    }
}
