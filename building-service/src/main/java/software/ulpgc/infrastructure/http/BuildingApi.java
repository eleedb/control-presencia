package software.ulpgc.infrastructure.http;

import software.ulpgc.architecture.control.BuildingCatalog;
import software.ulpgc.common.http.RestServer;

import java.util.Map;

import static software.ulpgc.common.http.Response.*;

/**
 * REST API of the building-service.
 * <pre>
 * GET    /buildings                -> list of buildings         (building-admin, tracking-service)
 * GET    /buildings/{id}           -> one building              (building-admin)
 * POST   /buildings                -> create                    (building-admin)
 * PUT    /buildings/{id}           -> update                    (building-admin)
 * DELETE /buildings/{id}           -> delete                    (building-admin)
 * GET    /buildings/{id}/validate  -> {valid, building}         (tracking-service)
 * </pre>
 */
public class BuildingApi {
    private final BuildingCatalog catalog;

    public BuildingApi(BuildingCatalog catalog) {
        this.catalog = catalog;
    }

    public void register(RestServer server) {
        server.get("/buildings", r -> ok(catalog.list()))
              .get("/buildings/{id}", r -> ok(catalog.get(r.param("id"))))
              .post("/buildings", r -> created(catalog.create(BuildingDeserializer.read(r.body()))))
              .put("/buildings/{id}", r -> ok(catalog.update(r.param("id"), BuildingDeserializer.read(r.body()))))
              .delete("/buildings/{id}", r -> {
                  catalog.delete(r.param("id"));
                  return noContent();
              })
              .get("/buildings/{id}/validate", r -> ok(catalog.validate(r.param("id"))
                      .<Object>map(b -> Map.of("valid", true, "building", b))
                      .orElse(Map.of("valid", false))));
    }
}
