package software.ulpgc.infrastructure.gui;

import software.ulpgc.architecture.domain.AttendanceCodeGenerator;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.ports.out.BuildingDirectory;
import software.ulpgc.common.ui.BackgroundTask;

import javax.swing.*;
import java.awt.*;
import java.time.Clock;
import java.util.List;

/**
 * Terminal screen: shows an ENTRY QR and an EXIT QR for the selected
 * building. The codes change every period, so a photo of the QR stops working right away.
 */
public class QrTerminalWindow {
    private static final int REFRESH_MILLIS = 500;

    private final BuildingDirectory buildings;
    private final String formUrl;
    private final JFrame frame = new JFrame("Control de presencia - Terminal QR");
    private final BuildingSelector selector;
    private final AttendanceCodesView codesView;
    private final JLabel status = new JLabel(" ");

    /** @param formUrl full address of the web form, for example {@code http://192.168.1.50:8080/fichar} */
    public QrTerminalWindow(AttendanceCodeGenerator codes, BuildingDirectory buildings,
                            String formUrl, String preferredBuilding, Clock clock) {
        this.buildings = buildings;
        this.formUrl = formUrl;
        this.codesView = new AttendanceCodesView(codes, formUrl, clock);
        this.selector = new BuildingSelector(preferredBuilding, this::loadBuildings, this::refresh);
    }

    public void show() {
        SwingUtilities.invokeLater(() -> {
            build();
            loadBuildings();
            new Timer(REFRESH_MILLIS, e -> refresh()).start();
        });
    }

    private void build() {
        JPanel top = buildTopPanel();
        JPanel content = buildContentPanel(top);
        showFrame(content);
    }

    private void showFrame(JPanel content) {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(content);
        frame.pack();
        frame.setMinimumSize(new Dimension(760, 560));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel buildContentPanel(JPanel top) {
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        content.add(top, BorderLayout.NORTH);
        content.add(codesView, BorderLayout.CENTER);
        status.setForeground(Color.DARK_GRAY);
        content.add(status, BorderLayout.SOUTH);
        return content;
    }

    private JPanel buildTopPanel() {
        JPanel top = new JPanel(new BorderLayout(10, 0));
        JLabel title = new JLabel("Escanea el código para fichar");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        top.add(title, BorderLayout.WEST);
        top.add(selector, BorderLayout.EAST);
        return top;
    }

    private void loadBuildings() {
        status.setText("Cargando edificios desde el building-service...");
        BackgroundTask.run(buildings::activeBuildings, this::showBuildings, error ->
                status.setText("No se puede contactar con el building-service. Arráncalo y pulsa Recargar."));
    }

    private void showBuildings(List<Building> list) {
        selector.setBuildings(list);
        status.setText(list.isEmpty()
                ? "No hay edificios activos. Créalos desde building-admin y pulsa Recargar."
                : "Formulario en " + formUrl + "  (el móvil debe estar en la misma red)");
        refresh();
    }

    private void refresh() {
        codesView.refresh(selector.selected());
    }
}
