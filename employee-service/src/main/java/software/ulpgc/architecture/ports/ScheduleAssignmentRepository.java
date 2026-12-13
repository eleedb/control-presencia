package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.schedule.ScheduleAssignment;

import java.util.List;
import java.util.Optional;

/** Storage of the schedule assignments. Deleting an employee also deletes their own assignments. */
public interface ScheduleAssignmentRepository {
    List<ScheduleAssignment> findAll();

    Optional<ScheduleAssignment> findById(String id);

    /** Creates or updates the assignment. */
    void save(ScheduleAssignment assignment);

    void delete(String id);
}
