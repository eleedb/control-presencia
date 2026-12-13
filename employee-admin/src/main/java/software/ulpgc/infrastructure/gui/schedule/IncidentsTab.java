package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.employee.client.model.Incident;
import software.ulpgc.employee.client.ports.EmployeeManagement;
import software.ulpgc.employee.client.ports.Management;

import javax.swing.*;
import java.util.List;

/** Incidents tab: holidays, sick leaves, permits... justified or not. */
public class IncidentsTab extends ManagementTab<Incident> {
    private final EmployeeManagement employees;
    private List<Option<String>> employeeOptions = List.of();

    public IncidentsTab(Management<Incident> incidents, EmployeeManagement employees, JLabel status) {
        super(incidents, status, "Tipo", "Empleado", "Justificada", "Desde", "Hasta", "Observaciones");
        this.employees = employees;
    }

    @Override
    void loadReferences() {
        employeeOptions = employees.list().stream().map(Option::of).toList();
    }

    @Override
    Object[] row(Incident i) {
        return new Object[]{i.type(), Option.textOf(i.employeeId(), employeeOptions), i.justified() ? "Sí" : "No",
                DateText.formatStart(i), DateText.formatEnd(i), i.notes()};
    }

    @Override
    Editor<Incident> editor(Incident incident) {
        return new IncidentEditor(incident, employeeOptions);
    }
}
