package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.schedule.Incident;

import java.util.List;
import java.util.Optional;

/** Storage of the incidents. Deleting an employee also deletes their incidents. */
public interface IncidentRepository {
    List<Incident> findAll();

    List<Incident> findByEmployee(String employeeId);

    Optional<Incident> findById(String id);

    /** Creates or updates the incident. */
    void save(Incident incident);

    void delete(String id);
}
