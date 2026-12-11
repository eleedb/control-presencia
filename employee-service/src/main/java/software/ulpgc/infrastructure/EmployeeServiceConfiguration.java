package software.ulpgc.infrastructure;

import com.google.gson.annotations.SerializedName;
import software.ulpgc.common.contract.AttendanceMessage;

/** employee-service settings ({@code configuration.json}). */
public class EmployeeServiceConfiguration {
    @SerializedName("port")
    private int port = 8082;
    @SerializedName("database-file")
    private String databaseFile = "employees.db";
    @SerializedName("broker-url")
    private String brokerUrl = "tcp://localhost:61616";
    @SerializedName("broker-entries-queue")
    private String brokerEntriesQueue = AttendanceMessage.ENTRIES_QUEUE;
    @SerializedName("broker-exits-queue")
    private String brokerExitsQueue = AttendanceMessage.EXITS_QUEUE;

    public int port() {
        return port;
    }

    public String databaseFile() {
        return databaseFile;
    }

    public String brokerUrl() {
        return brokerUrl;
    }

    public String brokerEntriesQueue() {
        return brokerEntriesQueue;
    }

    public String brokerExitsQueue() {
        return brokerExitsQueue;
    }
}
