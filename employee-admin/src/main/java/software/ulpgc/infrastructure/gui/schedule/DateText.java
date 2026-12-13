package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.employee.client.model.Incident;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Dates written by the administrator as text. The limits of an incident have the time only if it is not of whole days. */
final class DateText {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private DateText() {
    }

    static String format(LocalDate date) {
        return DATE.format(date);
    }

    static String formatStart(Incident incident) {
        return (incident.wholeDays() ? DATE : DATE_TIME).format(incident.start());
    }

    /** The last day included, or the exact time. */
    static String formatEnd(Incident incident) {
        return incident.wholeDays() ? DATE.format(incident.end().minusDays(1)) : DATE_TIME.format(incident.end());
    }

    static LocalDate parse(String text) {
        try {
            return LocalDate.parse(text.trim(), DATE);
        } catch (DateTimeParseException e) {
            throw new InvalidDataException("Fecha no válida: \"" + text.trim() + "\". Ejemplo: 01/09/2026");
        }
    }

    static LocalDateTime parseStart(String text) {
        return hasTime(text) ? parseDateTime(text) : parse(text).atStartOfDay();
    }

    static LocalDateTime parseEnd(String text) {
        return hasTime(text) ? parseDateTime(text) : parse(text).plusDays(1).atStartOfDay();
    }

    private static boolean hasTime(String text) {
        return text.contains(":");
    }

    private static LocalDateTime parseDateTime(String text) {
        try {
            return LocalDateTime.parse(text.trim(), DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new InvalidDataException("Fecha y hora no válidas: \"" + text.trim() + "\". Ejemplo: 01/09/2026 10:30");
        }
    }
}
