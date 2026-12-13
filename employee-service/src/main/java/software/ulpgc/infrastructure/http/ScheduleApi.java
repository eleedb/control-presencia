package software.ulpgc.infrastructure.http;

import software.ulpgc.architecture.domain.control.AssignmentCatalog;
import software.ulpgc.architecture.domain.control.GroupCatalog;
import software.ulpgc.architecture.domain.control.ScheduleCatalog;
import software.ulpgc.architecture.model.schedule.EmployeeGroup;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;
import software.ulpgc.common.http.RestServer;

import static software.ulpgc.common.http.Response.*;

/**
 * REST API of everything that decides when an employee has to work (employee-admin).
 * The three resources have the same operations:
 * <pre>
 * /schedules     schedule definitions
 * /groups        groups of employees
 * /assignments   schedule of each employee or group
 *
 * GET /x -> list     POST /x -> create     PUT /x/{id} -> update     DELETE /x/{id} -> delete
 * </pre>
 */
public class ScheduleApi {
    private final ScheduleCatalog schedules;
    private final GroupCatalog groups;
    private final AssignmentCatalog assignments;

    public ScheduleApi(ScheduleCatalog schedules, GroupCatalog groups, AssignmentCatalog assignments) {
        this.schedules = schedules;
        this.groups = groups;
        this.assignments = assignments;
    }

    public void register(RestServer server) {
        registerScheduleRoutes(server);
        registerGroupRoutes(server);
        registerAssignmentRoutes(server);
    }

    private void registerScheduleRoutes(RestServer server) {
        server.get("/schedules", r -> ok(schedules.list()))
              .post("/schedules", r -> created(schedules.create(r.bodyAs(Schedule.class))))
              .put("/schedules/{id}", r -> ok(schedules.update(r.param("id"), r.bodyAs(Schedule.class))))
              .delete("/schedules/{id}", r -> {
                  schedules.delete(r.param("id"));
                  return noContent();
              });
    }

    private void registerGroupRoutes(RestServer server) {
        server.get("/groups", r -> ok(groups.list()))
              .post("/groups", r -> created(groups.create(r.bodyAs(EmployeeGroup.class))))
              .put("/groups/{id}", r -> ok(groups.update(r.param("id"), r.bodyAs(EmployeeGroup.class))))
              .delete("/groups/{id}", r -> {
                  groups.delete(r.param("id"));
                  return noContent();
              });
    }

    private void registerAssignmentRoutes(RestServer server) {
        server.get("/assignments", r -> ok(assignments.list()))
              .post("/assignments", r -> created(assignments.create(r.bodyAs(ScheduleAssignment.class))))
              .put("/assignments/{id}", r -> ok(assignments.update(r.param("id"), r.bodyAs(ScheduleAssignment.class))))
              .delete("/assignments/{id}", r -> {
                  assignments.delete(r.param("id"));
                  return noContent();
              });
    }
}
