package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.employee.client.model.Incident;
import software.ulpgc.employee.client.ports.EmployeeManagement;

import java.util.List;

/** Incidents tab: holidays, sick leaves, permits... justified or not. */
public class IncidentsTab implements TabContent<Incident> {
    private final EmployeeManagement employees;
    private List<Option<String>> employeeOptions = List.of();

    public IncidentsTab(EmployeeManagement employees) {
        this.employees = employees;
    }

    @Override
    public String[] columns() {
        return new String[]{"Tipo", "Empleado", "Justificada", "Desde", "Hasta", "Observaciones"};
    }

    @Override
    public void loadReferences() {
        employeeOptions = employees.list().stream().map(Option::of).toList();
    }

    @Override
    public Object[] row(Incident i) {
        return new Object[]{i.type(), Option.textOf(i.employeeId(), employeeOptions), i.justified() ? "Sí" : "No",
                DateText.formatStart(i), DateText.formatEnd(i), i.notes()};
    }

    @Override
    public Editor<Incident> editor(Incident incident) {
        return new IncidentEditor(incident, employeeOptions);
    }
}
