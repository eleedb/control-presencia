package software.ulpgc.infrastructure;

import com.google.gson.annotations.SerializedName;
import software.ulpgc.common.contract.AttendanceMessage;

import java.time.Duration;

/** tracking-service settings ({@code configuration.json}). Missing fields take their default value. */
public class TrackingConfiguration {
    @SerializedName("broker-url")
    private String brokerUrl = "tcp://localhost:61616";
    @SerializedName("broker-entries-queue")
    private String brokerEntriesQueue = AttendanceMessage.ENTRIES_QUEUE;
    @SerializedName("broker-exits-queue")
    private String brokerExitsQueue = AttendanceMessage.EXITS_QUEUE;
    @SerializedName("employee-service-url")
    private String employeeServiceUrl = "http://localhost:8082";
    @SerializedName("building-service-url")
    private String buildingServiceUrl = "http://localhost:8081";
    /** Port of the web form opened by the QR. */
    @SerializedName("port")
    private int port = 8080;
    /** URL the phone uses to reach this computer. Empty = the local network IP is detected. */
    @SerializedName("public-url")
    private String publicUrl = "";
    /** Secret used to generate the codes. Change it in every installation. */
    @SerializedName("code-secret")
    private String codeSecret = "cambia-este-secreto";
    /** Every how many seconds the QR code changes. */
    @SerializedName("code-period-seconds")
    private int codePeriodSeconds = 30;
    /** Time the employee has to fill in the form after scanning. */
    @SerializedName("form-minutes")
    private int formMinutes = 3;
    /** Building shown at startup (empty = the first active one). */
    @SerializedName("building-id")
    private String buildingId = "";

    public String brokerUrl() {
        return brokerUrl;
    }

    public String brokerEntriesQueue() {
        return brokerEntriesQueue;
    }

    public String brokerExitsQueue() {
        return brokerExitsQueue;
    }

    public String employeeServiceUrl() {
        return employeeServiceUrl;
    }

    public String buildingServiceUrl() {
        return buildingServiceUrl;
    }

    public int port() {
        return port;
    }

    /** Configured public URL without trailing slash, or empty if it has to be detected. */
    public String publicUrl() {
        return publicUrl == null ? "" : publicUrl.replaceAll("/+$", "");
    }

    public String codeSecret() {
        return codeSecret;
    }

    public Duration codePeriod() {
        return Duration.ofSeconds(codePeriodSeconds);
    }

    public Duration formDuration() {
        return Duration.ofMinutes(formMinutes);
    }

    public String buildingId() {
        return buildingId;
    }
}
