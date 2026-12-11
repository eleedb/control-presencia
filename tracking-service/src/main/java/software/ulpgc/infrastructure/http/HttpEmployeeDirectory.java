package software.ulpgc.infrastructure.http;

import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.ports.out.EmployeeDirectory;
import software.ulpgc.common.http.RestClient;

import java.util.Map;
import java.util.Optional;

import static software.ulpgc.common.http.RestClient.encode;

/** Asks the employee-service whether the employee exists and the PIN is correct. */
public class HttpEmployeeDirectory implements EmployeeDirectory {
    private record Authentication(boolean valid, Employee employee) {
    }

    private final RestClient client;

    public HttpEmployeeDirectory(String baseUrl) {
        this.client = new RestClient(baseUrl);
    }

    @Override
    public Optional<Employee> authenticate(String employeeId, String pin) {
        Authentication a = client.post("/employees/" + encode(employeeId) + "/authenticate",
                Map.of("pin", pin), Authentication.class);
        return a.valid() ? Optional.ofNullable(a.employee()) : Optional.empty();
    }
}
