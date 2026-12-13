package software.ulpgc.infrastructure.http;

import software.ulpgc.architecture.domain.control.AssignmentCatalog;
import software.ulpgc.architecture.domain.control.GroupCatalog;
import software.ulpgc.architecture.domain.control.IncidentCatalog;
import software.ulpgc.architecture.domain.control.ScheduleCatalog;
import software.ulpgc.architecture.model.schedule.EmployeeGroup;
import software.ulpgc.architecture.model.schedule.Incident;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;
import software.ulpgc.common.http.RestServer;

import static software.ulpgc.common.http.Response.*;

/**
 * REST API of everything that decides when an employee has to work (employee-admin).
 * The four resources have the same operations:
 * <pre>
 * /schedules     schedule definitions
 * /groups        groups of employees
 * /assignments   schedule of each employee or group
 * /incidents     holidays, sick leaves, permits...
 *
 * GET /x -> list     POST /x -> create     PUT /x/{id} -> update     DELETE /x/{id} -> delete
 * </pre>
 */
public class ScheduleApi {
    private final ScheduleCatalog schedules;
    private final GroupCatalog groups;
    private final AssignmentCatalog assignments;
    private final IncidentCatalog incidents;

    public ScheduleApi(ScheduleCatalog schedules, GroupCatalog groups, AssignmentCatalog assignments, IncidentCatalog incidents) {
        this.schedules = schedules;
        this.groups = groups;
        this.assignments = assignments;
        this.incidents = incidents;
    }

    public void register(RestServer server) {
        registerScheduleRoutes(server);
        registerGroupRoutes(server);
        registerAssignmentRoutes(server);
        registerIncidentRoutes(server);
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

    private void registerIncidentRoutes(RestServer server) {
        server.get("/incidents", r -> ok(incidents.list()))
              .post("/incidents", r -> created(incidents.create(r.bodyAs(Incident.class))))
              .put("/incidents/{id}", r -> ok(incidents.update(r.param("id"), r.bodyAs(Incident.class))))
              .delete("/incidents/{id}", r -> {
                  incidents.delete(r.param("id"));
                  return noContent();
              });
    }
}
