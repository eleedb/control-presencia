package software.ulpgc.infrastructure;

import software.ulpgc.architecture.domain.control.AssignmentCatalog;
import software.ulpgc.architecture.domain.control.EmployeeDirectory;
import software.ulpgc.architecture.domain.control.ScheduleCatalog;
import software.ulpgc.architecture.model.EmployeeDetails;
import software.ulpgc.architecture.model.schedule.Assignee;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;

import java.time.LocalDate;

/** Example employees, each one with one of the {@link SampleSchedules} assigned. The PIN of all of them is 1234. */
public final class SampleEmployees {
    private static final String PIN = "1234";

    private final EmployeeDirectory employees;
    private final ScheduleCatalog schedules;
    private final AssignmentCatalog assignments;

    public SampleEmployees(EmployeeDirectory employees, ScheduleCatalog schedules, AssignmentCatalog assignments) {
        this.employees = employees;
        this.schedules = schedules;
        this.assignments = assignments;
    }

    /** Creates the examples only if there is nobody else than the first employee. */
    public void create(LocalDate today) {
        if (employees.list().size() > 1) return;
        create("OFI1", "Carlos", "Pérez", "Administrativo", "OFICINA", today);
        create("RES1", "Lucía", "Martín", "Camarera", "RESTAURANTE", today);
        // The four start the cycle two days apart: every day one works the morning, one the afternoon, one the night and one rests
        create("HOS1", "Marta", "Suárez", "Enfermera", "HOSPITAL", today);
        create("HOS2", "Javier", "Santana", "Enfermero", "HOSPITAL", today.minusDays(2));
        create("HOS3", "Nuria", "Cabrera", "Enfermera", "HOSPITAL", today.minusDays(4));
        create("HOS4", "Pablo", "Medina", "Enfermero", "HOSPITAL", today.minusDays(6));
        create("NOC1", "Irene", "Vega", "Celadora", "HOSPITAL-NOCHES", today);
    }

    /** @param cycleStart first day of the cycle of the schedule */
    private void create(String id, String name, String surname, String job, String scheduleId, LocalDate cycleStart) {
        if (schedules.list().stream().noneMatch(s -> s.id().equals(scheduleId))) return;
        employees.create(new EmployeeDetails(id, name, surname, job, null, null, true), PIN);
        assignments.create(new ScheduleAssignment(null, scheduleId, Assignee.employee(id), cycleStart, null));
    }
}
