package software.ulpgc.infrastructure.gui.schedule;

import org.junit.jupiter.api.Test;
import software.ulpgc.employee.client.model.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AssignmentEditorTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 13);
    private final List<Option<String>> schedules = List.of(new Option<>("H1", "Uno"), new Option<>("H2", "Dos"));
    private final List<Option<Assignee>> assignees = List.of(
            new Option<>(new Assignee(Assignee.Type.GROUP, "A"), "Grupo A"), new Option<>(new Assignee(Assignee.Type.EMPLOYEE, "E1"), "Ana"));

    @Test
    void editar_sin_cambios_devuelve_la_misma_asignacion() {
        for (LocalDate to : new LocalDate[]{null, TODAY.plusDays(30)}) {
            var assignment = new ScheduleAssignment("1", "H2", new Assignee(Assignee.Type.EMPLOYEE, "E1"), TODAY.minusDays(5), to);
            assertEquals(assignment, new AssignmentEditor(assignment, schedules, assignees).value());
        }
    }

    @Test
    void una_asignacion_nueva_empieza_hoy_y_no_tiene_fin() {
        assertEquals(new ScheduleAssignment(null, "H1", new Assignee(Assignee.Type.GROUP, "A"), LocalDate.now(), null),
                new AssignmentEditor(null, schedules, assignees).value());
    }

    @Test
    void editar_una_incidencia_sin_cambios_la_conserva_por_dias_y_por_horas() {
        var employees = List.of(new Option<>("E1", "Ana"));
        for (Incident incident : List.of(
                new Incident("1", "E1", Incident.Type.HOLIDAYS, true, TODAY.atStartOfDay(), TODAY.plusDays(3).atStartOfDay(), "Navidad"),
                new Incident("2", "E1", Incident.Type.OTHER, false, TODAY.atTime(9, 30), TODAY.atTime(11, 0), "")))
            assertEquals(incident, new IncidentEditor(incident, employees).value());
    }

    @Test
    void el_grupo_conserva_los_empleados_marcados() {
        var employees = List.of(new Employee("E1", "Ana", "", "", null, null, TODAY, true), new Employee("E2", "Luis", "", "", null, null, TODAY, true));
        EmployeeGroup group = new EmployeeGroup("A", "Equipo A", Set.of("E2"));
        assertEquals(group, new GroupEditor(group, employees).value());
    }
}
