package software.ulpgc.infrastructure.gui;

import software.ulpgc.architecture.model.Building;

import javax.swing.*;
import java.awt.*;

/** Dialog to create or edit a building. */
class BuildingForm {
    private final JTextField id = new JTextField(20);
    private final JTextField name = new JTextField(20);
    private final JTextField address = new JTextField(20);
    private final JCheckBox active = new JCheckBox("Activo (se puede fichar)", true);

    /** @param building the building to edit, or null for a new one */
    BuildingForm(Building building) {
        if (building == null) return;
        id.setText(building.id());
        id.setEditable(false);
        name.setText(building.name());
        address.setText(building.address());
        active.setSelected(building.active());
    }

    /** Shows the dialog until the data is valid or the user cancels. */
    boolean ask(Component parent, String title) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
        panel.add(new JLabel("Identificador:"));
        panel.add(id);
        panel.add(new JLabel("Nombre:"));
        panel.add(name);
        panel.add(new JLabel("Dirección:"));
        panel.add(address);
        panel.add(new JLabel());
        panel.add(active);
        while (JOptionPane.showConfirmDialog(parent, panel, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (!id.getText().isBlank() && !name.getText().isBlank()) return true;
            JOptionPane.showMessageDialog(parent, "El identificador y el nombre son obligatorios");
        }
        return false;
    }

    Building value() {
        return new Building(id.getText().trim(), name.getText().trim(), address.getText().trim(), active.isSelected());
    }
}
