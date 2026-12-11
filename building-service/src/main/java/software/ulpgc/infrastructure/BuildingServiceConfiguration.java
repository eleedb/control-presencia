package software.ulpgc.infrastructure;

import com.google.gson.annotations.SerializedName;

/** building-service settings ({@code configuration.json}). */
public class BuildingServiceConfiguration {
    @SerializedName("port")
    private int port = 8081;
    @SerializedName("database-file")
    private String databaseFile = "buildings.db";

    public int port() {
        return port;
    }

    public String databaseFile() {
        return databaseFile;
    }
}
