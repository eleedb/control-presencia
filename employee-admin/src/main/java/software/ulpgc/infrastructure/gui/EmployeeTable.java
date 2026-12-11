package software.ulpgc.infrastructure.gui;

import software.ulpgc.common.ui.ReadOnlyTableModel;
import software.ulpgc.employee.client.gui.Formats;
import software.ulpgc.employee.client.model.Employee;

import javax.swing.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Read-only table of employees. Double-clicking a row runs {@code onDoubleClick}. */
class EmployeeTable extends JScrollPane {
    private final ReadOnlyTableModel model =
            new ReadOnlyTableModel("Id", "Nombre", "Apellidos", "Puesto", "Horario", "Alta", "Activo");
    private final JTable table = new JTable(model);
    private List<Employee> rows = new ArrayList<>();

    EmployeeTable(Runnable onDoubleClick) {
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) onDoubleClick.run();
            }
        });
        setViewportView(table);
    }

    void show(List<Employee> employees) {
        rows = employees;
        model.setRowCount(0);
        for (Employee e : employees)
            model.addRow(new Object[]{e.id(), e.name(), e.surname(), e.job(),
                    Formats.time(e.startTime()) + " - " + Formats.time(e.endTime()), e.since(), e.active() ? "Sí" : "No"});
    }

    /** The selected employee; if there is none it warns the user and returns null. */
    Employee selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona un empleado de la tabla");
            return null;
        }
        return rows.get(table.convertRowIndexToModel(row));
    }
}
