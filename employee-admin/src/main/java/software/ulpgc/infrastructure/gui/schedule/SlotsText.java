package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.employee.client.gui.Formats;
import software.ulpgc.employee.client.model.TimeSlot;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Slots written by the administrator as text: {@code 08:00-14:00, 16:00-19:00}. */
final class SlotsText {
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("H:mm");

    private SlotsText() {
    }

    static List<TimeSlot> parse(String text) {
        return Arrays.stream(text.split(",")).map(SlotsText::parseSlot).toList();
    }

    static String format(List<TimeSlot> slots) {
        return slots.stream()
                .map(s -> Formats.time(s.start()) + "-" + Formats.time(s.end()))
                .collect(Collectors.joining(", "));
    }

    private static TimeSlot parseSlot(String text) {
        String[] hours = text.split("-");
        try {
            if (hours.length == 2) return new TimeSlot(hour(hours[0]), hour(hours[1]));
        } catch (DateTimeParseException ignored) {
            // same message as when there are not two hours
        }
        throw new InvalidDataException("Tramo no válido: \"" + text.trim() + "\". Ejemplo: 08:00-14:00, 16:00-19:00");
    }

    private static LocalTime hour(String text) {
        return LocalTime.parse(text.trim(), HOUR);
    }
}
