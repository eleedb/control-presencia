package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.domain.control.scoring.WorkPlan;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.architecture.ports.EmployeeRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Decides whether an attendance record is valid and registers the ones that arrive from ActiveMQ.
 * The tracking-service asks with {@link #check} before publishing, so that the employee gets the reason at once;
 * {@link #register} checks again because something may have changed in the meantime.
 */
public class AttendanceRegistry {
    /** What happened when trying to register an attendance record. */
    public enum Result {
        REGISTERED, UNKNOWN_EMPLOYEE,
        /** It is an entry and the employee is already in. */
        DUPLICATE_ENTRY,
        /** It is an exit and the employee has no open entry to close. */
        NO_OPEN_ENTRY,
        /** It is earlier than the start date of the employee, or it is in the future. */
        OUT_OF_PERIOD
    }

    /** The result and, if the record is rejected, the reason written for the employee. */
    public record Decision(Result result, String message) {
        public boolean accepted() {
            return result == Result.REGISTERED;
        }
    }

    /** Differences between the clocks of the services that are not considered a date in the future. */
    private static final Duration CLOCK_SKEW = Duration.ofMinutes(5);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("HH:mm 'del' dd/MM/yyyy");

    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final WorkPlanner planner;
    private final Clock clock;

    public AttendanceRegistry(EmployeeRepository employees, AttendanceRepository attendance, WorkPlanner planner, Clock clock) {
        this.employees = employees;
        this.attendance = attendance;
        this.planner = planner;
        this.clock = clock;
    }

    /** Says whether the record would be accepted. Writes nothing. */
    public Decision check(AttendanceRecord record) {
        Optional<Employee> employee = employees.findById(record.employeeId());
        if (employee.isEmpty()) return new Decision(Result.UNKNOWN_EMPLOYEE, "No existe el empleado " + record.employeeId() + ".");

        if (isOutOfPeriod(record, employee.get())) return new Decision(Result.OUT_OF_PERIOD,
                "La fecha del fichaje está fuera de periodo: tu alta es del " + DAY.format(employee.get().since()) + ".");
        return switch (record.type()) {
            case IN -> checkEntry(record, employee.get());
            case OUT -> checkExit(record);
        };
    }

    /**
     * Saves the record if it is valid. Entries go to the entries stream; each exit goes to the
     * exits stream linked to the employee's latest entry, which must still be open.
     */
    public Result register(AttendanceRecord record) {
        Decision decision = check(record);
        if (decision.accepted()) save(record);
        return decision.result();
    }

    private boolean isOutOfPeriod(AttendanceRecord record, Employee employee) {
        return localTime(record.ts()).toLocalDate().isBefore(employee.since())
                || record.ts().isAfter(clock.instant().plus(CLOCK_SKEW));
    }

    /**
     * Only one entry can be open. If the last day to record its exit has passed the employee forgot it: the entry
     * stays without exit (and is scored so) and does not prevent them from entering again.
     */
    private Decision checkEntry(AttendanceRecord record, Employee employee) {
        List<Attendance> attendances = attendance.findByEmployee(employee.id());
        if (attendances.isEmpty() || attendances.getLast().hasExit()) return accepted();
        LocalDateTime openSince = localTime(attendances.getLast().entry().ts());
        WorkPlan plan = planner.planOf(employee);
        LocalDate lastDayToExit = plan.endOfShift(plan.shiftDateOf(openSince)).toLocalDate();
        boolean forgotten = localTime(record.ts()).toLocalDate().isAfter(lastDayToExit);
        return forgotten ? accepted() : new Decision(Result.DUPLICATE_ENTRY,
                "Ya tienes una entrada abierta desde las " + MOMENT.format(openSince) + ". Ficha la salida antes de volver a entrar.");
    }

    private Decision checkExit(AttendanceRecord record) {
        return attendance.findOpenEntry(record.employeeId()).isPresent() ? accepted()
                : new Decision(Result.NO_OPEN_ENTRY, "No tienes ninguna entrada abierta. Ficha primero la entrada.");
    }

    private void save(AttendanceRecord record) {
        switch (record.type()) {
            case IN -> attendance.addEntry(record);
            case OUT -> attendance.addExit(attendance.findOpenEntry(record.employeeId()).orElseThrow(), record);
        }
    }

    private LocalDateTime localTime(Instant ts) {
        return ts.atZone(clock.getZone()).toLocalDateTime();
    }

    private static Decision accepted() {
        return new Decision(Result.REGISTERED, "");
    }
}
