package software.ulpgc.architecture.model;

import software.ulpgc.common.error.InvalidDataException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Employee of the system. {@code startTime}/{@code endTime} is their Monday-to-Friday schedule
 * and {@code since} the day from which attendance and absences start to count.
 * The PIN is not part of the model: it is stored separately, in the {@code CredentialRepository}.
 */
public record Employee(String id, String name, String surname, String job,
                       LocalTime startTime, LocalTime endTime, LocalDate since, boolean active) {
    public static final LocalTime DEFAULT_START = LocalTime.of(8, 0);
    public static final LocalTime DEFAULT_END = LocalTime.of(14, 0);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public Employee {
        checkData(id, name, since);
        id = id.trim();
        name = name.trim();
        surname = surname == null ? "" : surname.trim();
        job = job == null ? "" : job.trim();
        startTime = Objects.requireNonNullElse(startTime, DEFAULT_START);
        endTime = Objects.requireNonNullElse(endTime, DEFAULT_END);
        checkSchedule(startTime, endTime);
    }

    private static void checkData(String id, String name, LocalDate since) {
        if (id == null || id.isBlank()) throw new InvalidDataException("El id del empleado es obligatorio");
        if (name == null || name.isBlank()) throw new InvalidDataException("El nombre es obligatorio");
        if (since == null) throw new InvalidDataException("La fecha de alta es obligatoria");
    }

    private static void checkSchedule(LocalTime startTime, LocalTime endTime) {
        if (!endTime.isAfter(startTime))
            throw new InvalidDataException("La hora de salida debe ser posterior a la de entrada");
    }

    /** Applies the editable data, keeping the id and the start date. */
    public Employee with(EmployeeDetails details) {
        return new Employee(id, details.name(), details.surname(), details.job(),
                details.startTime(), details.endTime(), since, details.active());
    }

    /** Nothing can be recorded or asked about an employee before their start date. */
    public void requireStartedBy(LocalDate date) {
        if (date.isBefore(since))
            throw new InvalidDataException("Fecha fuera de periodo: " + id + " está de alta desde el " + DATE.format(since));
    }

    public String fullName() {
        return (name + " " + surname).trim();
    }
}
