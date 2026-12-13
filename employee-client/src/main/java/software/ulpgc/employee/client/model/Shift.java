package software.ulpgc.employee.client.model;

import java.util.List;

/** Work of one day: one slot if it is continuous, several if it is split. */
public record Shift(String code, String name, List<TimeSlot> slots) {
    public long minutes() {
        return slots.stream().mapToLong(TimeSlot::minutes).sum();
    }
}
