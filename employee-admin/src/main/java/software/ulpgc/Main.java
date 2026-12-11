package software.ulpgc;

import software.ulpgc.common.config.ClientConfiguration;
import software.ulpgc.common.config.ConfigurationLoader;
import software.ulpgc.employee.client.http.HttpEmployeeClient;
import software.ulpgc.infrastructure.gui.EmployeeAdminWindow;

/**
 * employee-admin: administrator/manager view to manage employees and see their attendance and points.
 * The employee-service URL is set in {@code configuration.json}.
 */
public class Main {
    public static void main(String[] args) {
        ClientConfiguration config = ConfigurationLoader.load("employee-admin", ClientConfiguration.class);
        HttpEmployeeClient client = new HttpEmployeeClient(config.employeeServiceUrl());
        new EmployeeAdminWindow(client, client).show();
    }
}
