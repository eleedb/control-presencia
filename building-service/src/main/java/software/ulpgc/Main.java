package software.ulpgc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.control.BuildingCatalog;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.common.config.ConfigurationLoader;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.infrastructure.BuildingServiceConfiguration;
import software.ulpgc.infrastructure.http.BuildingApi;
import software.ulpgc.infrastructure.persistence.SqliteBuildingRepository;

/**
 * building-service: REST API for buildings.
 * This class only creates the objects and wires them together; settings live in {@code configuration.json}.
 */
public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        BuildingServiceConfiguration config = ConfigurationLoader.load("building-service", BuildingServiceConfiguration.class);
        BuildingCatalog catalog = new BuildingCatalog(SqliteBuildingRepository.open(config.databaseFile()));
        createSampleBuilding(catalog);

        RestServer server = new RestServer(config.port());
        new BuildingApi(catalog).register(server);
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        log.info("building-service escuchando en http://localhost:{}/buildings", config.port());
    }

    private static void createSampleBuilding(BuildingCatalog catalog) {
        if (!catalog.list().isEmpty()) return;
        catalog.create(new Building("B1", "Edificio de Informática", "Campus de Tafira", true));
        log.info("Creado edificio de ejemplo: B1");
    }
}
