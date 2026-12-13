package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.schedule.Schedule;

import java.util.List;
import java.util.Optional;

/** Storage of schedule definitions. */
public interface ScheduleRepository {
    List<Schedule> findAll();

    Optional<Schedule> findById(String id);

    /** Creates or updates the schedule. */
    void save(Schedule schedule);

    void delete(String id);
}
