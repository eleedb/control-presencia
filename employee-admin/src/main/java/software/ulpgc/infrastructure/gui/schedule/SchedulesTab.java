package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.employee.client.gui.Formats;
import software.ulpgc.employee.client.model.Schedule;
import software.ulpgc.employee.client.ports.Management;

import javax.swing.*;
import java.util.stream.Collectors;

/** Schedule definitions tab. */
public class SchedulesTab extends ManagementTab<Schedule> {
    public SchedulesTab(Management<Schedule> schedules, JLabel status) {
        super(schedules, status, "Id", "Nombre", "Tipo", "Turnos", "Días del ciclo", "Horas por ciclo");
    }

    @Override
    Object[] row(Schedule s) {
        return new Object[]{s.id(), s.name(), s.type(), shifts(s), s.days().size(), Formats.hours(s.minutes())};
    }

    @Override
    Editor<Schedule> editor(Schedule schedule) {
        return new ScheduleEditor(schedule);
    }

    private static String shifts(Schedule schedule) {
        return schedule.shifts().stream()
                .map(s -> s.code() + " (" + SlotsText.format(s.slots()) + ")")
                .collect(Collectors.joining("; "));
    }
}
