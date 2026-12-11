package software.ulpgc.architecture.model;

import software.ulpgc.common.error.InvalidDataException;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Employee of the system. {@code startTime}/{@code endTime} is their Monday-to-Friday schedule
 * and {@code since} the day from which attendance and absences start to count.
 * The PIN is not part of the model: it is stored separately, in the {@code CredentialRepository}.
 */
public record Employee(String id, String name, String surname, String job,
                       LocalTime startTime, LocalTime endTime, LocalDate since, boolean active) {
    public static final LocalTime DEFAULT_START = LocalTime.of(8, 0);
    public static final LocalTime DEFAULT_END = LocalTime.of(14, 0);

    public Employee {
        if (id == null || id.isBlank()) throw new InvalidDataException("El id del empleado es obligatorio");
        if (name == null || name.isBlank()) throw new InvalidDataException("El nombre es obligatorio");
        if (since == null) throw new InvalidDataException("La fecha de alta es obligatoria");
        id = id.trim();
        name = name.trim();
        surname = surname == null ? "" : surname.trim();
        job = job == null ? "" : job.trim();
        if (startTime == null) startTime = DEFAULT_START;
        if (endTime == null) endTime = DEFAULT_END;
        if (!endTime.isAfter(startTime))
            throw new InvalidDataException("La hora de salida debe ser posterior a la de entrada");
    }

    /** Applies the editable data, keeping the id and the start date. */
    public Employee with(EmployeeDetails details) {
        return new Employee(id, details.name(), details.surname(), details.job(),
                details.startTime(), details.endTime(), since, details.active());
    }

    public String fullName() {
        return (name + " " + surname).trim();
    }
}
