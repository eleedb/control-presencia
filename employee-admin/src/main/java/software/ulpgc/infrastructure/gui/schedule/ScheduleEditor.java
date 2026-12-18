package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.ui.Toolbar;
import software.ulpgc.employee.client.model.Schedule;
import software.ulpgc.employee.client.model.Shift;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Form of a schedule: its data, a table with its shifts and the shift of each day of the cycle, written
 * as codes separated by spaces ({@code M M M M M - -}). The service checks that everything fits together.
 */
class ScheduleEditor implements Form<Schedule> {
    private final JPanel panel = new JPanel(new BorderLayout(8, 8));
    private final JTextField id = new JTextField(8);
    private final JTextField name = new JTextField(20);
    private final JComboBox<Schedule.Type> type = new JComboBox<>(Schedule.Type.values());
    private final DefaultTableModel shifts = new DefaultTableModel(new Object[]{"Código", "Nombre", "Tramos"}, 0);
    private final JTable shiftTable = new JTable(shifts);
    private final JTextField days = new JTextField("M M M M M - -");

    /** @param schedule the schedule to edit, or null for a new one */
    ScheduleEditor(Schedule schedule) {
        if (schedule == null) {
            shifts.addRow(new Object[]{"M", "Mañana", "08:00-14:00"});
        } else {
            id.setText(schedule.id());
            id.setEditable(false);
            name.setText(schedule.name());
            type.setSelectedItem(schedule.type());
            for (Shift s : schedule.shifts()) shifts.addRow(new Object[]{s.code(), s.name(), SlotsText.format(s.slots())});
            days.setText(String.join(" ", schedule.days()));
        }
        addPanels();
    }

    private void addPanels() {
        panel.add(dataPanel(), BorderLayout.NORTH);
        panel.add(shiftsPanel(), BorderLayout.CENTER);
        panel.add(daysPanel(), BorderLayout.SOUTH);
    }

    @Override
    public JComponent panel() {
        return panel;
    }

    @Override
    public Schedule value() {
        if (shiftTable.isEditing()) shiftTable.getCellEditor().stopCellEditing(); // keeps what is being typed
        return new Schedule(id.getText().trim(), name.getText().trim(), (Schedule.Type) type.getSelectedItem(),
                shifts(), List.of(days.getText().trim().split("\\s+")));
    }

    private List<Shift> shifts() {
        List<Shift> list = new ArrayList<>();
        for (int row = 0; row < shifts.getRowCount(); row++)
            list.add(new Shift(cell(row, 0), cell(row, 1), SlotsText.parse(cell(row, 2))));
        return list;
    }

    private String cell(int row, int column) {
        return shifts.getValueAt(row, column).toString().trim();
    }

    private JPanel dataPanel() {
        JPanel section = new JPanel(new FlowLayout(FlowLayout.LEFT));
        Editor.addField(section, "Identificador:", id);
        Editor.addField(section, "Nombre:", name);
        Editor.addField(section, "Tipo:", type);
        return section;
    }

    private JPanel shiftsPanel() {
        shiftTable.setRowHeight(24);
        shiftTable.setPreferredScrollableViewportSize(new Dimension(640, 120));
        JPanel section = new JPanel(new BorderLayout(4, 4));
        section.setBorder(BorderFactory.createTitledBorder("Turnos"));
        section.add(new JLabel("Partido: 08:00-14:00, 16:00-19:00   ·   Noche: 22:00-06:00 (termina al día siguiente)"), BorderLayout.NORTH);
        section.add(new JScrollPane(shiftTable), BorderLayout.CENTER);
        section.add(new Toolbar().button("Añadir turno", this::addShift).button("Quitar turno", this::removeShift), BorderLayout.SOUTH);
        return section;
    }

    private JPanel daysPanel() {
        JPanel section = new JPanel(new BorderLayout(4, 4));
        section.setBorder(BorderFactory.createTitledBorder("Código del turno de cada día"));
        section.add(new JLabel("Separados por espacios, - es libre. Semanal: 7 días, de lunes a domingo. Rotatorio: los días del ciclo."), BorderLayout.NORTH);
        section.add(days, BorderLayout.CENTER);
        return section;
    }

    private void addShift() {
        shifts.addRow(new Object[]{"", "", "08:00-14:00"});
    }

    private void removeShift() {
        int row = shiftTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(panel, "Selecciona un turno de la tabla");
            return;
        }
        if (shiftTable.isEditing()) shiftTable.getCellEditor().cancelCellEditing();
        shifts.removeRow(row);
    }
}
