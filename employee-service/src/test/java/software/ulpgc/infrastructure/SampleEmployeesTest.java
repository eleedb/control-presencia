package software.ulpgc.infrastructure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.architecture.domain.control.AssignmentCatalog;
import software.ulpgc.architecture.domain.control.ChangeLog;
import software.ulpgc.architecture.domain.control.EmployeeDirectory;
import software.ulpgc.architecture.domain.control.PinCredentials;
import software.ulpgc.architecture.domain.control.ScheduleCatalog;
import software.ulpgc.architecture.domain.control.WorkPlanner;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.schedule.Shift;
import software.ulpgc.infrastructure.crypto.Sha256PinHasher;
import software.ulpgc.infrastructure.persistence.*;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SampleEmployeesTest {
    @TempDir
    Path dir;

    @Test
    void los_ejemplos_se_crean_una_vez_y_los_del_hospital_cubren_cada_dia() {
        var db = EmployeeSchema.open(dir.resolve("employees.db").toString());
        var employees = new SqliteEmployeeRepository(db);
        var schedules = new SqliteScheduleRepository(db);
        var assignments = new SqliteScheduleAssignmentRepository(db);
        var groups = new SqliteEmployeeGroupRepository(db);
        var changes = new ChangeLog(new SqliteChangeRepository(db), Clock.systemUTC());
        var directory = new EmployeeDirectory(employees, new PinCredentials(new SqliteCredentialRepository(db), new Sha256PinHasher()),
                new SqliteAttendanceRepository(db), changes, Clock.systemUTC());
        var catalog = new ScheduleCatalog(schedules, assignments, changes);
        var samples = new SampleEmployees(directory, catalog, new AssignmentCatalog(assignments, schedules, employees, groups, changes));
        LocalDate today = LocalDate.now(Clock.systemUTC());

        SampleSchedules.create(catalog);
        samples.create(today);
        samples.create(today);

        assertEquals(7, directory.list().size());
        var planner = new WorkPlanner(assignments, schedules, groups, new SqliteIncidentRepository(db), new WeekdayCalendar());
        List<Employee> hospital = directory.list().stream().filter(e -> e.id().startsWith("HOS")).toList();
        for (int day = 0; day < 8; day++) {
            LocalDate date = today.plusDays(day);
            assertEquals(List.of("-", "M", "N", "T"), hospital.stream()
                    .map(e -> planner.planOf(e).shiftOn(date).map(Shift::code).orElse("-")).sorted().toList());
        }
    }
}
