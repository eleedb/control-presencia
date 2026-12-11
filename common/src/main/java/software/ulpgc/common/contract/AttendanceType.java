package software.ulpgc.common.contract;

import com.google.gson.annotations.SerializedName;

/** Attendance type in the messaging contract. It also accepts "In"/"Out" */
public enum AttendanceType {
    @SerializedName(value = "IN", alternate = "In") IN,
    @SerializedName(value = "OUT", alternate = "Out") OUT
}
