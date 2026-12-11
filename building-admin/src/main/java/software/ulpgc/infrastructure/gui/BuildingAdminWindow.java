package software.ulpgc.infrastructure.gui;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.ports.BuildingService;
import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.Toolbar;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Administrator window to create, edit, enable/disable and delete buildings. */
public class BuildingAdminWindow {
    private final BuildingService service;
    private final JFrame frame = new JFrame("Administración de edificios");
    private final BuildingTable table = new BuildingTable(this::editBuilding);
    private final JLabel status = new JLabel(" ");

    public BuildingAdminWindow(BuildingService service) {
        this.service = service;
    }

    public void show() {
        SwingUtilities.invokeLater(() -> {
            build();
            reload();
        });
    }

    private void build() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(8, 8));
        frame.add(new Toolbar()
                .button("Nuevo", this::createBuilding)
                .button("Editar", this::editBuilding)
                .button("Activar / Desactivar", this::toggleBuilding)
                .button("Eliminar", this::deleteBuilding)
                .button("Recargar", this::reload), BorderLayout.NORTH);
        frame.add(table, BorderLayout.CENTER);
        status.setBorder(BorderFactory.createEmptyBorder(0, 8, 6, 8));
        frame.add(status, BorderLayout.SOUTH);
        frame.setSize(720, 420);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void reload() {
        call(service::list, this::showBuildings);
    }

    private void showBuildings(List<Building> list) {
        table.show(list);
        status.setText(list.size() + " edificios. Solo los activos aparecen en el terminal de fichaje.");
    }

    private void createBuilding() {
        BuildingForm form = new BuildingForm(null);
        if (form.ask(frame, "Nuevo edificio")) call(() -> service.create(form.value()), b -> reload());
    }

    private void editBuilding() {
        Building selected = table.selected();
        if (selected == null) return;
        BuildingForm form = new BuildingForm(selected);
        if (form.ask(frame, "Editar edificio " + selected.id())) call(() -> service.update(form.value()), b -> reload());
    }

    private void toggleBuilding() {
        Building selected = table.selected();
        if (selected != null) call(() -> service.update(selected.withActive(!selected.active())), b -> reload());
    }

    private void deleteBuilding() {
        Building selected = table.selected();
        if (selected == null) return;
        int answer = JOptionPane.showConfirmDialog(frame, "¿Eliminar el edificio " + selected.id() + " - " + selected.name() + "?",
                "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) call(() -> {
            service.delete(selected.id());
            return null;
        }, x -> reload());
    }

    /** Calls the service without blocking the window; on failure it shows the error in the status bar and in a dialog. */
    private <T> void call(Supplier<T> action, Consumer<T> onSuccess) {
        BackgroundTask.run(frame, status, action, onSuccess);
    }
}
