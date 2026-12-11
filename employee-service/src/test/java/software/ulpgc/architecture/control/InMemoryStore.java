package software.ulpgc.architecture.control;

import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.CredentialRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;

import java.util.*;

/** In-memory repositories to test the use cases without a database. */
public class InMemoryStore implements EmployeeRepository, CredentialRepository, AttendanceRepository {
    private final Map<String, Employee> employees = new TreeMap<>();
    private final Map<String, String> pins = new HashMap<>();
    private final Map<Long, AttendanceRecord> entries = new TreeMap<>();
    private final Map<Long, AttendanceRecord> exits = new HashMap<>();
    private long nextEntryId = 1;

    @Override
    public List<Employee> findAll() {
        return List.copyOf(employees.values());
    }

    @Override
    public Optional<Employee> findById(String id) {
        return Optional.ofNullable(employees.get(id));
    }

    @Override
    public void save(Employee employee) {
        employees.put(employee.id(), employee);
    }

    @Override
    public boolean delete(String id) {
        return employees.remove(id) != null;
    }

    @Override
    public Optional<String> findPinHash(String employeeId) {
        return Optional.ofNullable(pins.get(employeeId));
    }

    @Override
    public void savePinHash(String employeeId, String pinHash) {
        pins.put(employeeId, pinHash);
    }

    @Override
    public void addEntry(AttendanceRecord entry) {
        entries.put(nextEntryId++, entry);
    }

    @Override
    public void addExit(long entryId, AttendanceRecord exit) {
        exits.put(entryId, exit);
    }

    @Override
    public Optional<Long> findOpenEntry(String employeeId) {
        return entries.entrySet().stream().filter(e -> e.getValue().employeeId().equals(employeeId))
                .map(Map.Entry::getKey).max(Comparator.naturalOrder())
                .filter(id -> !exits.containsKey(id));
    }

    @Override
    public List<Attendance> findByEmployee(String employeeId) {
        return entries.entrySet().stream().filter(e -> e.getValue().employeeId().equals(employeeId))
                .map(e -> new Attendance(e.getValue(), exits.get(e.getKey())))
                .sorted(Comparator.comparing(a -> a.entry().ts()))
                .toList();
    }

    @Override
    public void deleteByEmployee(String employeeId) {
        exits.values().removeIf(r -> r.employeeId().equals(employeeId));
        entries.values().removeIf(r -> r.employeeId().equals(employeeId));
    }

    @Override
    public void deletePinHash(String employeeId) {
        pins.remove(employeeId);
    }

    public boolean hasPin(String employeeId) {
        return pins.containsKey(employeeId);
    }
}
