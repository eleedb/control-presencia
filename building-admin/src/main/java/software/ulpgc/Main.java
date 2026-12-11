package software.ulpgc;

import software.ulpgc.common.config.ClientConfiguration;
import software.ulpgc.common.config.ConfigurationLoader;
import software.ulpgc.infrastructure.HttpBuildingService;
import software.ulpgc.infrastructure.gui.BuildingAdminWindow;

/**
 * building-admin: administrator view for managing buildings.
 * The building-service URL is set in {@code configuration.json}.
 */
public class Main {
    public static void main(String[] args) {
        ClientConfiguration config = ConfigurationLoader.load("building-admin", ClientConfiguration.class);
        new BuildingAdminWindow(new HttpBuildingService(config.buildingServiceUrl())).show();
    }
}
