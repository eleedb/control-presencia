package software.ulpgc;

import software.ulpgc.common.config.ClientConfiguration;
import software.ulpgc.common.config.ConfigurationLoader;
import software.ulpgc.employee.client.http.HttpEmployeeClient;
import software.ulpgc.infrastructure.gui.EmployeeConsoleWindow;

/**
 * employee-console: employee view to check their attendance, points and level.
 * The employee-service URL is set in {@code configuration.json}.
 */
public class Main {
    public static void main(String[] args) {
        ClientConfiguration config = ConfigurationLoader.load("employee-console", ClientConfiguration.class);
        HttpEmployeeClient client = new HttpEmployeeClient(config.employeeServiceUrl());
        new EmployeeConsoleWindow(client, client).show();
    }
}
