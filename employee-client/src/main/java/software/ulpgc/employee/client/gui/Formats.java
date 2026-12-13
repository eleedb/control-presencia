package software.ulpgc.employee.client.gui;

import software.ulpgc.employee.client.model.ScoreReport.Status;

import java.awt.Color;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** Texts and colors used to show the data in the windows. */
public final class Formats {
    public static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    private static final Map<Status, String> STATUS_LABELS = Map.of(
            Status.ON_TIME, "Puntual", Status.LATE, "Retraso", Status.ABSENT, "Falta",
            Status.INCOMPLETE, "Incompleto", Status.PENDING, "Pendiente",
            Status.EXTRAORDINARY, "Extraordinaria", Status.NOT_WORKDAY, "No laborable",
            Status.JUSTIFIED, "Justificado");
    private static final Map<Status, Color> STATUS_COLORS = Map.of(
            Status.ON_TIME, new Color(220, 245, 225), Status.LATE, new Color(255, 236, 200),
            Status.ABSENT, new Color(255, 215, 215), Status.INCOMPLETE, new Color(255, 245, 205),
            Status.PENDING, new Color(232, 238, 248), Status.EXTRAORDINARY, new Color(225, 230, 255),
            Status.NOT_WORKDAY, new Color(240, 240, 240), Status.JUSTIFIED, new Color(222, 240, 245));
    private static final Map<String, Color> LEVEL_COLORS = Map.of(
            "Bronce", new Color(176, 112, 56), "Plata", new Color(120, 130, 140),
            "Oro", new Color(202, 160, 20), "Platino", new Color(70, 150, 160),
            "Diamante", new Color(80, 110, 220));

    private Formats() {
    }

    public static String label(Status status) {
        return STATUS_LABELS.get(status);
    }

    public static Color color(Status status) {
        return STATUS_COLORS.get(status);
    }

    public static Color levelColor(String level) {
        return LEVEL_COLORS.getOrDefault(level, Color.GRAY);
    }

    /** Minutes formatted as "3 h 15 min". */
    public static String hours(long minutes) {
        long h = minutes / 60;
        long m = minutes % 60;
        if (h == 0) return m + " min";
        return m == 0 ? h + " h" : h + " h " + m + " min";
    }

    public static String time(LocalTime time) {
        return time == null ? "-" : HOUR.format(time);
    }

    public static String signed(int points) {
        return (points > 0 ? "+" : "") + points;
    }
}
