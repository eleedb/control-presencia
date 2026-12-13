package software.ulpgc.architecture.control;

import software.ulpgc.architecture.domain.control.WorkPlanner;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.domain.control.scoring.WorkPlan;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;

import java.util.List;

/** Planner for tests without a database: everybody works their base schedule or, if it is given, the assigned one. */
public class BaseWorkPlanner extends WorkPlanner {
    private final List<ScheduleAssignment> assignments;
    private final List<Schedule> schedules;

    public BaseWorkPlanner() {
        this(List.of(), List.of());
    }

    public BaseWorkPlanner(List<ScheduleAssignment> assignments, List<Schedule> schedules) {
        super(null, null, null, null, null);
        this.assignments = assignments;
        this.schedules = schedules;
    }

    @Override
    public WorkPlan planOf(Employee employee) {
        return new WorkPlan(employee, new WeekdayCalendar(), assignments, schedules, List.of());
    }
}
