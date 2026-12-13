package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.ReadOnlyTableModel;
import software.ulpgc.common.ui.Toolbar;
import software.ulpgc.employee.client.ports.Management;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Tab with a table and the buttons to create, edit and delete its rows. Each subclass only says
 * how its rows are shown and which form edits them.
 */
public abstract class ManagementTab<T> extends JPanel {
    private final Management<T> management;
    private final JLabel status;
    private final ReadOnlyTableModel model;
    private final JTable table;
    private List<T> items = List.of();

    ManagementTab(Management<T> management, JLabel status, String... columns) {
        super(new BorderLayout());
        this.management = management;
        this.status = status;
        this.model = new ReadOnlyTableModel(columns);
        this.table = new JTable(model);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new Toolbar()
                .button("Nuevo", () -> editor(null).open(this, "Nuevo", management::create, this::reload))
                .button("Editar", this::edit)
                .button("Eliminar", this::delete)
                .button("Recargar", this::reload), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    /** The cells of {@code item}, in the order of the columns. */
    abstract Object[] row(T item);

    /** @param item the one to edit, or null for a new one */
    abstract Editor<T> editor(T item);

    /** Reads what the rows and the form need besides the items (names of employees, for example). It runs in the background. */
    void loadReferences() {
    }

    public void reload() {
        BackgroundTask.run(this, status, () -> {
            loadReferences();
            return management.list();
        }, this::show);
    }

    private void show(List<T> items) {
        this.items = items;
        model.setRowCount(0);
        items.forEach(item -> model.addRow(row(item)));
        status.setText(items.size() + " elementos");
    }

    private void edit() {
        T selected = selected();
        if (selected != null) editor(selected).open(this, "Editar", management::update, this::reload);
    }

    private void delete() {
        T selected = selected();
        if (selected == null) return;
        int answer = JOptionPane.showConfirmDialog(this, "¿Eliminar " + row(selected)[0] + "? Los puntos se recalcularán sin ello.",
                "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) BackgroundTask.run(this, status, () -> {
            management.delete(selected);
            return null;
        }, x -> reload());
    }

    /** The selected item; if there is none it warns the user and returns null. */
    private T selected() {
        int row = table.getSelectedRow();
        if (row < 0) JOptionPane.showMessageDialog(this, "Selecciona una fila de la tabla");
        return row < 0 ? null : items.get(row);
    }
}
