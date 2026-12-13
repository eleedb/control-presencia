package software.ulpgc.employee.client.http;

import software.ulpgc.common.http.RestClient;
import software.ulpgc.employee.client.model.EmployeeGroup;
import software.ulpgc.employee.client.model.Incident;
import software.ulpgc.employee.client.model.Schedule;
import software.ulpgc.employee.client.model.ScheduleAssignment;
import software.ulpgc.employee.client.ports.Management;

import java.util.List;
import java.util.function.Function;

import static software.ulpgc.common.http.RestClient.encode;

/**
 * HTTP adapter for the resources of the employee-service that have the same four operations:
 * only the path, the class and the id of each one change.
 */
public class HttpManagementClient<T> implements Management<T> {
    private final RestClient client;
    private final String path;
    private final Class<T> type;
    private final Class<T[]> listType;
    private final Function<T, String> id;

    private HttpManagementClient(String baseUrl, String path, Class<T> type, Class<T[]> listType, Function<T, String> id) {
        this.client = new RestClient(baseUrl);
        this.path = path;
        this.type = type;
        this.listType = listType;
        this.id = id;
    }

    public static Management<Schedule> schedules(String baseUrl) {
        return new HttpManagementClient<>(baseUrl, "/schedules", Schedule.class, Schedule[].class, Schedule::id);
    }

    public static Management<EmployeeGroup> groups(String baseUrl) {
        return new HttpManagementClient<>(baseUrl, "/groups", EmployeeGroup.class, EmployeeGroup[].class, EmployeeGroup::id);
    }

    public static Management<ScheduleAssignment> assignments(String baseUrl) {
        return new HttpManagementClient<>(baseUrl, "/assignments", ScheduleAssignment.class, ScheduleAssignment[].class, ScheduleAssignment::id);
    }

    public static Management<Incident> incidents(String baseUrl) {
        return new HttpManagementClient<>(baseUrl, "/incidents", Incident.class, Incident[].class, Incident::id);
    }

    @Override
    public List<T> list() {
        T[] items = client.get(path, listType);
        return items == null ? List.of() : List.of(items);
    }

    @Override
    public T create(T item) {
        return client.post(path, item, type);
    }

    @Override
    public T update(T item) {
        return client.put(pathOf(item), item, type);
    }

    @Override
    public void delete(T item) {
        client.delete(pathOf(item));
    }

    private String pathOf(T item) {
        return path + "/" + encode(id.apply(item));
    }
}
