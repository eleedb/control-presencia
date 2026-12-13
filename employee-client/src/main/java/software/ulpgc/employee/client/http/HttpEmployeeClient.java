package software.ulpgc.employee.client.http;

import software.ulpgc.common.http.RestClient;
import software.ulpgc.employee.client.model.*;
import software.ulpgc.employee.client.ports.AttendanceQueries;
import software.ulpgc.employee.client.ports.EmployeeAuthentication;
import software.ulpgc.employee.client.ports.EmployeeManagement;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static software.ulpgc.common.http.RestClient.encode;

/**
 * HTTP adapter for the employee-service. It implements the three ports, but each application
 * only depends on the ones it uses (the employee does not see {@link EmployeeManagement}).
 */
public class HttpEmployeeClient implements EmployeeManagement, EmployeeAuthentication, AttendanceQueries {
    private record Authentication(boolean valid, Employee employee) {
    }

    private final RestClient client;

    public HttpEmployeeClient(String baseUrl) {
        this.client = new RestClient(baseUrl);
    }

    @Override
    public List<Employee> list() {
        Employee[] employees = client.get("/employees", Employee[].class);
        return employees == null ? List.of() : List.of(employees);
    }

    @Override
    public Employee create(EmployeeForm form) {
        return client.post("/employees", form, Employee.class);
    }

    @Override
    public Employee update(EmployeeForm form) {
        return client.put("/employees/" + encode(form.id()), form, Employee.class);
    }

    @Override
    public void delete(String id) {
        client.delete("/employees/" + encode(id));
    }

    @Override
    public List<Change> changes() {
        Change[] changes = client.get("/changes", Change[].class);
        return changes == null ? List.of() : List.of(changes);
    }

    @Override
    public Optional<Employee> authenticate(String id, String pin) {
        Authentication a = client.post("/employees/" + encode(id) + "/authenticate", Map.of("pin", pin), Authentication.class);
        return a.valid() ? Optional.ofNullable(a.employee()) : Optional.empty();
    }

    @Override
    public ScoreReport score(String employeeId) {
        return client.get("/employees/" + encode(employeeId) + "/score", ScoreReport.class);
    }

    @Override
    public List<AttendanceRecord> attendance(String employeeId) {
        AttendanceRecord[] records = client.get("/employees/" + encode(employeeId) + "/attendance", AttendanceRecord[].class);
        return records == null ? List.of() : List.of(records);
    }

    @Override
    public PresenceReport presence(String employeeId, LocalDate from, LocalDate to) {
        return client.get("/employees/" + encode(employeeId) + "/presence?from=" + from + "&to=" + to, PresenceReport.class);
    }

    @Override
    public List<ScoreReport.Summary> ranking() {
        ScoreReport.Summary[] ranking = client.get("/ranking", ScoreReport.Summary[].class);
        return ranking == null ? List.of() : List.of(ranking);
    }

    @Override
    public ScoringRules scoringRules() {
        return client.get("/scoring", ScoringRules.class);
    }
}
