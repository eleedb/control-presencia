package software.ulpgc.infrastructure.http;

import software.ulpgc.architecture.domain.control.AttendanceHistory;
import software.ulpgc.architecture.domain.control.AttendanceRegistry;
import software.ulpgc.architecture.domain.control.AttendanceRegistry.Decision;
import software.ulpgc.architecture.domain.control.ChangeLog;
import software.ulpgc.architecture.domain.control.EmployeeAuthenticator;
import software.ulpgc.architecture.domain.control.EmployeeDirectory;
import software.ulpgc.architecture.domain.control.ScoreBoard;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.EmployeeDetails;
import software.ulpgc.architecture.model.Level;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.http.Request;
import software.ulpgc.common.http.Response;
import software.ulpgc.common.http.RestServer;

import java.time.Instant;
import java.time.LocalDate;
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
 * POST   /employees/{id}/attendance/check -> {type, ts} => {accepted, message}   (tracking-service)
 * GET    /employees/{id}/presence?from&amp;to -> presence and hours of a period  (employee-admin)
 * GET    /changes                       -> modifications, newest first   (employee-admin)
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

    record CheckRequest(AttendanceRecord.Type type, Instant ts) {
    }

    record LevelInfo(String label, int minPoints) {
    }

    /** Rules published so the clients do not have to copy them. */
    record ScoringInfo(ScoringPolicy policy, List<LevelInfo> levels) {
    }

    private final EmployeeDirectory directory;
    private final EmployeeAuthenticator authenticator;
    private final AttendanceHistory history;
    private final AttendanceRegistry registry;
    private final ScoreBoard scoreBoard;
    private final ChangeLog changes;
    private final ScoringInfo scoring;

    public EmployeeApi(EmployeeDirectory directory, EmployeeAuthenticator authenticator, AttendanceHistory history,
                       AttendanceRegistry registry, ScoreBoard scoreBoard, ChangeLog changes, ScoringPolicy policy) {
        this.directory = directory;
        this.authenticator = authenticator;
        this.history = history;
        this.registry = registry;
        this.scoreBoard = scoreBoard;
        this.changes = changes;
        this.scoring = new ScoringInfo(policy,
                Arrays.stream(Level.values()).map(l -> new LevelInfo(l.label, l.minPoints)).toList());
    }

    public void register(RestServer server) {
        registerEmployeeRoutes(server);
        registerAuthenticationRoute(server);
        registerScoringRoutes(server);
        registerSupervisionRoutes(server);
    }

    /** Employee management (employee-admin). */
    private void registerEmployeeRoutes(RestServer server) {
        server.get("/employees", r -> ok(directory.list()))
              .get("/employees/{id}", r -> ok(directory.get(r.param("id"))))
              .post("/employees", this::create)
              .put("/employees/{id}", this::update)
              .delete("/employees/{id}", this::delete);
    }

    /** PIN check (tracking-service, employee-console). */
    private void registerAuthenticationRoute(RestServer server) {
        server.post("/employees/{id}/authenticate", this::authenticate);
    }

    /** Attendance history, points, ranking and rules. */
    private void registerScoringRoutes(RestServer server) {
        server.get("/employees/{id}/attendance", r -> ok(history.of(r.param("id"))))
              .get("/employees/{id}/score", r -> ok(scoreBoard.score(r.param("id"))))
              .get("/ranking", r -> ok(scoreBoard.ranking()))
              .get("/scoring", r -> ok(scoring));
    }

    /** Check of a record before publishing it, presence and change log. */
    private void registerSupervisionRoutes(RestServer server) {
        server.post("/employees/{id}/attendance/check", this::check)
              .get("/employees/{id}/presence", r -> ok(scoreBoard.presence(r.param("id"), date(r, "from"), date(r, "to"))))
              .get("/changes", r -> ok(changes.latest()));
    }

    private Response create(Request r) {
        EmployeeForm form = r.bodyAs(EmployeeForm.class);
        return created(directory.create(form.details(form.id()), form.pin()));
    }

    private Response update(Request r) {
        EmployeeForm form = r.bodyAs(EmployeeForm.class);
        return ok(directory.update(r.param("id"), form.details(r.param("id")), form.pin()));
    }

    private Response delete(Request r) {
        directory.delete(r.param("id"));
        return noContent();
    }

    private Response check(Request r) {
        CheckRequest request = r.bodyAs(CheckRequest.class);
        if (request.type() == null || request.ts() == null) throw new InvalidDataException("Indica el tipo y la hora del fichaje");
        Decision decision = registry.check(new AttendanceRecord(r.param("id"), "", "", request.ts(), request.type()));
        return ok(Map.of("accepted", decision.accepted(), "message", decision.message()));
    }

    /** The date in the query, or null if it is missing. */
    private static LocalDate date(Request r, String name) {
        String value = r.query().get(name);
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }

    private Response authenticate(Request r) {
        return ok(authenticator.authenticate(r.param("id"), r.bodyAs(PinRequest.class).pin())
                .map(e -> Map.of("valid", true, "employee", e))
                .orElse(Map.of("valid", false)));
    }
}
