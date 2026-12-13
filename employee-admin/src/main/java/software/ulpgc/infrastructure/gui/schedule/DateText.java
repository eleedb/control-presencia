package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.error.InvalidDataException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Dates written by the administrator as text. */
final class DateText {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private DateText() {
    }

    static String format(LocalDate date) {
        return DATE.format(date);
    }

    static LocalDate parse(String text) {
        try {
            return LocalDate.parse(text.trim(), DATE);
        } catch (DateTimeParseException e) {
            throw new InvalidDataException("Fecha no válida: \"" + text.trim() + "\". Ejemplo: 01/09/2026");
        }
    }
}
