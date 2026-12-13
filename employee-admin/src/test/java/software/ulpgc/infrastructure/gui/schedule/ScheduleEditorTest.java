package software.ulpgc.infrastructure.gui.schedule;

import org.junit.jupiter.api.Test;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.employee.client.model.Schedule;
import software.ulpgc.employee.client.model.Shift;
import software.ulpgc.employee.client.model.TimeSlot;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleEditorTest {
    private final Shift split = new Shift("P", "Partido", List.of(
            new TimeSlot(LocalTime.of(8, 0), LocalTime.of(14, 0)), new TimeSlot(LocalTime.of(16, 0), LocalTime.of(19, 0))));
    private final Shift night = new Shift("N", "Noche", List.of(new TimeSlot(LocalTime.of(22, 0), LocalTime.of(6, 0))));

    @Test
    void editar_sin_cambios_devuelve_el_mismo_horario() {
        Schedule schedule = new Schedule("R1", "Rotatorio", Schedule.Type.ROTATING, List.of(split, night), List.of("P", "N", "-"));
        assertEquals(schedule, new ScheduleEditor(schedule).value());
        assertEquals(17 * 60, schedule.minutes());
    }

    @Test
    void lee_los_tramos_escritos_como_texto() {
        assertEquals(split.slots(), SlotsText.parse("8:00-14:00 , 16:00 - 19:00"));
        assertEquals("08:00-14:00, 16:00-19:00", SlotsText.format(split.slots()));
        for (String wrong : List.of("", "8-14", "08:00", "08:00-25:00"))
            assertThrows(InvalidDataException.class, () -> SlotsText.parse(wrong), wrong);
    }
}
