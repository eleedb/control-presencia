package software.ulpgc.infrastructure.gui;

import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.ReadOnlyTableModel;
import software.ulpgc.common.ui.Toolbar;
import software.ulpgc.employee.client.gui.Formats;
import software.ulpgc.employee.client.model.Change;
import software.ulpgc.employee.client.ports.EmployeeManagement;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Change log tab: what was modified in employees and schedules, and when. It is read-only. */
class ChangesTab extends JPanel {
    private final EmployeeManagement employees;
    private final JLabel status;
    private final ReadOnlyTableModel model = new ReadOnlyTableModel("Fecha y hora", "Qué", "Identificador", "Acción", "Detalle");

    ChangesTab(EmployeeManagement employees, JLabel status) {
        super(new BorderLayout());
        this.employees = employees;
        this.status = status;
        JTable table = createTable();
        add(new Toolbar().button("Recargar", this::reload), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private JTable createTable() {
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(4).setPreferredWidth(520);
        return table;
    }

    void reload() {
        BackgroundTask.run(this, status, employees::changes, this::show);
    }

    private void show(List<Change> changes) {
        model.setRowCount(0);
        for (Change c : changes)
            model.addRow(new Object[]{Formats.DATE_TIME.format(c.ts()), c.entity(), c.entityId(), c.action(), c.details()});
        status.setText(changes.size() + " cambios");
    }
}
