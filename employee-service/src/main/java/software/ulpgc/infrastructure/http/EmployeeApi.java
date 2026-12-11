package software.ulpgc.infrastructure.http;

import software.ulpgc.architecture.domain.control.AttendanceHistory;
import software.ulpgc.architecture.domain.control.EmployeeAuthenticator;
import software.ulpgc.architecture.domain.control.EmployeeDirectory;
import software.ulpgc.architecture.domain.control.ScoreBoard;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.model.EmployeeDetails;
import software.ulpgc.architecture.model.Level;
import software.ulpgc.common.http.RestServer;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static software.ulpgc.common.http.Response.*;

/**
 * REST API of the employee-service.
 * <pre>
 * GET    /employees                     -> list                          (employee-admin)
 * GET    /employees/{id}                -> one employee                  (employee-admin)
 * POST   /employees                     -> create (includes "pin")       (employee-admin)
 * PUT    /employees/{id}                -> update ("pin" optional)       (employee-admin)
 * DELETE /employees/{id}                -> delete                        (employee-admin)
 * POST   /employees/{id}/authenticate   -> {pin} => {valid, employee}    (tracking-service, employee-console)
 * GET    /employees/{id}/attendance     -> attendance history            (employee-console, employee-admin)
 * GET    /employees/{id}/score          -> points, level and detail      (employee-console, employee-admin)
 * GET    /ranking                       -> ranking by points             (employee-admin, employee-console)
 * GET    /scoring                       -> points and level rules        (employee-console)
 * </pre>
 */
public class EmployeeApi {
    /** Body of POST/PUT: the employee data plus the PIN. */
    record EmployeeForm(String id, String name, String surname, String job,
                        LocalTime startTime, LocalTime endTime, Boolean active, String pin) {
        EmployeeDetails details(String id) {
            return new EmployeeDetails(id, name, surname, job, startTime, endTime, active == null || active);
        }
    }

    record PinRequest(String pin) {
    }

    record LevelInfo(String label, int minPoints) {
    }

    /** Rules published so the clients do not have to copy them. */
    record ScoringInfo(ScoringPolicy policy, List<LevelInfo> levels) {
    }

    private final EmployeeDirectory directory;
    private final EmployeeAuthenticator authenticator;
    private final AttendanceHistory history;
    private final ScoreBoard scoreBoard;
    private final ScoringInfo scoring;

    public EmployeeApi(EmployeeDirectory directory, EmployeeAuthenticator authenticator, AttendanceHistory history, ScoreBoard scoreBoard, ScoringPolicy policy) {
        this.directory = directory;
        this.authenticator = authenticator;
        this.history = history;
        this.scoreBoard = scoreBoard;
        this.scoring = new ScoringInfo(policy,
                Arrays.stream(Level.values()).map(l -> new LevelInfo(l.label, l.minPoints)).toList());
    }

    public void register(RestServer server) {
        server.get("/employees", r -> ok(directory.list()))
              .get("/employees/{id}", r -> ok(directory.get(r.param("id"))))
              .post("/employees", r -> {
                  EmployeeForm form = r.bodyAs(EmployeeForm.class);
                  return created(directory.create(form.details(form.id()), form.pin()));
              })
              .put("/employees/{id}", r -> {
                  EmployeeForm form = r.bodyAs(EmployeeForm.class);
                  return ok(directory.update(r.param("id"), form.details(r.param("id")), form.pin()));
              })
              .delete("/employees/{id}", r -> {
                  directory.delete(r.param("id"));
                  return noContent();
              })
              .post("/employees/{id}/authenticate", r -> ok(
                      authenticator.authenticate(r.param("id"), r.bodyAs(PinRequest.class).pin())
                              .<Object>map(e -> Map.of("valid", true, "employee", e))
                              .orElse(Map.of("valid", false))))
              .get("/employees/{id}/attendance", r -> ok(history.of(r.param("id"))))
              .get("/employees/{id}/score", r -> ok(scoreBoard.score(r.param("id"))))
              .get("/ranking", r -> ok(scoreBoard.ranking()))
              .get("/scoring", r -> ok(scoring));
    }
}
