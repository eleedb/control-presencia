package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.schedule.Incident;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.architecture.ports.IncidentRepository;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;

import java.util.List;
import java.util.UUID;

/** Management of the incidents (employee-admin): list, create, update and delete. */
public class IncidentCatalog {
    private final IncidentRepository incidents;
    private final EmployeeRepository employees;

    public IncidentCatalog(IncidentRepository incidents, EmployeeRepository employees) {
        this.incidents = incidents;
        this.employees = employees;
    }

    public List<Incident> list() {
        return incidents.findAll();
    }

    /** Creates the incident with a new id; the one it has is ignored. */
    public Incident create(Incident incident) {
        return save(incident.withId(UUID.randomUUID().toString()));
    }

    /** Updates incident {@code id}; the id in the body is ignored. */
    public Incident update(String id, Incident incident) {
        requireIncident(id);
        return save(incident.withId(id));
    }

    public void delete(String id) {
        requireIncident(id);
        incidents.delete(id);
    }

    private Incident save(Incident incident) {
        Employee employee = employees.findById(incident.employeeId())
                .orElseThrow(() -> new InvalidDataException("No existe el empleado " + incident.employeeId()));

        employee.requireStartedBy(incident.lastDay());

        incidents.save(incident);
        return incident;
    }

    private void requireIncident(String id) {
        if (incidents.findById(id).isEmpty()) throw new NotFoundException("Incidencia no encontrada: " + id);
    }
}
