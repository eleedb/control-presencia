package software.ulpgc.infrastructure.gui;

import software.ulpgc.architecture.model.Building;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Drop-down to choose the terminal's building, with a button to reload the list. */
class BuildingSelector extends JPanel {
    private final JComboBox<Building> buildings = new JComboBox<>();
    private final String preferredBuilding;

    /**
     * @param preferredBuilding building selected when the list is loaded for the first time
     * @param onReload          called when "Recargar" is pressed
     * @param onChange          called when the selected building changes
     */
    BuildingSelector(String preferredBuilding, Runnable onReload, Runnable onChange) {
        super(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        this.preferredBuilding = preferredBuilding;
        buildings.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                String text = value instanceof Building b ? b.id() + " - " + b.name() : "(sin edificios)";
                return super.getListCellRendererComponent(list, text, index, sel, focus);
            }
        });
        buildings.addActionListener(e -> onChange.run());
        JButton reload = new JButton("Recargar");
        reload.addActionListener(e -> onReload.run());
        add(new JLabel("Edificio:"));
        add(buildings);
        add(reload);
    }

    /** Replaces the list keeping the selected building (or the preferred one, the first time). */
    void setBuildings(List<Building> list) {
        Building current = selected();
        String wanted = current != null ? current.id() : preferredBuilding;
        buildings.removeAllItems();
        list.forEach(buildings::addItem);
        list.stream().filter(b -> b.id().equals(wanted)).findFirst().ifPresent(buildings::setSelectedItem);
    }

    Building selected() {
        return (Building) buildings.getSelectedItem();
    }
}
