package software.ulpgc.common.config;

import com.google.gson.annotations.SerializedName;

/** Settings of the desktop applications: where the services are. */
public class ClientConfiguration {
    @SerializedName("building-service-url")
    private String buildingServiceUrl = "http://localhost:8081";
    @SerializedName("employee-service-url")
    private String employeeServiceUrl = "http://localhost:8082";

    public String buildingServiceUrl() {
        return buildingServiceUrl;
    }

    public String employeeServiceUrl() {
        return employeeServiceUrl;
    }
}
