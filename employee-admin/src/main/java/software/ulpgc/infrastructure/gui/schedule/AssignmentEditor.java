package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.employee.client.model.Assignee;
import software.ulpgc.employee.client.model.ScheduleAssignment;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** Form that assigns a schedule to an employee or a group during a period. */
class AssignmentEditor implements Form<ScheduleAssignment> {
    private final JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
    private final String id;
    private final JComboBox<Option<String>> schedule;
    private final JComboBox<Option<Assignee>> assignee;
    private final JTextField from = new JTextField(DateText.format(LocalDate.now()), 10);
    private final JTextField to = new JTextField(10);

    /** @param assignment the assignment to edit, or null for a new one that starts today */
    AssignmentEditor(ScheduleAssignment assignment, List<Option<String>> schedules, List<Option<Assignee>> assignees) {
        id = assignment == null ? null : assignment.id();
        schedule = Option.combo(schedules, assignment == null ? null : assignment.scheduleId());
        assignee = Option.combo(assignees, assignment == null ? null : assignment.assignee());
        if (assignment != null) {
            from.setText(DateText.format(assignment.from()));
            to.setText(assignment.to() == null ? "" : DateText.format(assignment.to()));
        }
        addFields();
    }

    private void addFields() {
        Editor.addField(panel, "Horario:", schedule);
        Editor.addField(panel, "Asignar a:", assignee);
        Editor.addField(panel, "Desde (dd/mm/aaaa):", from);
        Editor.addField(panel, "Hasta (vacío = sin fecha de fin):", to);
        Editor.addField(panel, "En un horario rotatorio, \"Desde\" es el día 1 del ciclo.", new JLabel());
    }

    @Override
    public JComponent panel() {
        return panel;
    }

    @Override
    public ScheduleAssignment value() {
        return new ScheduleAssignment(id, Option.selected(schedule), Option.selected(assignee),
                DateText.parse(from.getText()), to.getText().isBlank() ? null : DateText.parse(to.getText()));
    }
}
