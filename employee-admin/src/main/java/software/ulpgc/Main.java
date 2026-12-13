package software.ulpgc;

import software.ulpgc.common.config.ClientConfiguration;
import software.ulpgc.common.config.ConfigurationLoader;
import software.ulpgc.employee.client.http.HttpEmployeeClient;
import software.ulpgc.employee.client.http.HttpManagementClient;
import software.ulpgc.infrastructure.gui.EmployeeAdminWindow;

/**
 * employee-admin: administrator/manager view to manage employees and schedules and see their attendance and points.
 * The employee-service URL is set in {@code configuration.json}.
 */
public class Main {
    public static void main(String[] args) {
        ClientConfiguration config = ConfigurationLoader.load("employee-admin", ClientConfiguration.class);
        String url = config.employeeServiceUrl();
        HttpEmployeeClient client = new HttpEmployeeClient(url);
        new EmployeeAdminWindow(client, client, HttpManagementClient.schedules(url), HttpManagementClient.groups(url),
                HttpManagementClient.assignments(url), HttpManagementClient.incidents(url)).show();
    }
}
