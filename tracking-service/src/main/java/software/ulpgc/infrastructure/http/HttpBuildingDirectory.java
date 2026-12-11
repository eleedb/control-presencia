package software.ulpgc.infrastructure.http;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.ports.out.BuildingDirectory;
import software.ulpgc.common.http.RestClient;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static software.ulpgc.common.http.RestClient.encode;

/** Asks the building-service which buildings are valid for clocking in. */
public class HttpBuildingDirectory implements BuildingDirectory {
    private record Validation(boolean valid, Building building) {
    }

    private record BuildingDto(String id, String name, boolean active) {
    }

    private final RestClient client;

    public HttpBuildingDirectory(String baseUrl) {
        this.client = new RestClient(baseUrl);
    }

    @Override
    public Optional<Building> validate(String buildingId) {
        Validation v = client.get("/buildings/" + encode(buildingId) + "/validate", Validation.class);
        return v.valid() ? Optional.ofNullable(v.building()) : Optional.empty();
    }

    @Override
    public List<Building> activeBuildings() {
        BuildingDto[] all = client.get("/buildings", BuildingDto[].class);
        if (all == null) return List.of();
        return Arrays.stream(all).filter(BuildingDto::active).map(b -> new Building(b.id(), b.name())).toList();
    }
}
