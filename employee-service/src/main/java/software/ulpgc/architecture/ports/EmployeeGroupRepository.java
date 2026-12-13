package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.schedule.EmployeeGroup;

import java.util.List;
import java.util.Optional;

/** Storage of the groups of employees. Deleting an employee also takes them out of their groups. */
public interface EmployeeGroupRepository {
    List<EmployeeGroup> findAll();

    Optional<EmployeeGroup> findById(String id);

    /** Creates or updates the group and its members. */
    void save(EmployeeGroup group);

    void delete(String id);
}
