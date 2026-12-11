package software.ulpgc.infrastructure.gui;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.common.ui.ReadOnlyTableModel;

import javax.swing.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Read-only table of buildings. Double-clicking a row runs {@code onDoubleClick}. */
class BuildingTable extends JScrollPane {
    private final ReadOnlyTableModel model = new ReadOnlyTableModel("Id", "Nombre", "Dirección", "Activo");
    private final JTable table = new JTable(model);
    private List<Building> rows = new ArrayList<>();

    BuildingTable(Runnable onDoubleClick) {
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

    void show(List<Building> buildings) {
        rows = buildings;
        model.setRowCount(0);
        for (Building b : buildings) model.addRow(new Object[]{b.id(), b.name(), b.address(), b.active() ? "Sí" : "No"});
    }

    /** The selected building; if there is none it warns the user and returns null. */
    Building selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona un edificio de la tabla");
            return null;
        }
        return rows.get(table.convertRowIndexToModel(row));
    }
}
