package software.ulpgc.common.ui;

import javax.swing.table.DefaultTableModel;

/** Table model whose cells cannot be edited with the mouse. */
public class ReadOnlyTableModel extends DefaultTableModel {
    public ReadOnlyTableModel(String... columns) {
        super(columns, 0);
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }
}
