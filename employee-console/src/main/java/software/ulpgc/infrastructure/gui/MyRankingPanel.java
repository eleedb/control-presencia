package software.ulpgc.infrastructure.gui;

import software.ulpgc.common.ui.ReadOnlyTableModel;
import software.ulpgc.employee.client.model.ScoreReport;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Ranking as seen by the employee: highlights their row and tells them their position. */
class MyRankingPanel extends JPanel {
    private final ReadOnlyTableModel model = new ReadOnlyTableModel("Posición", "Empleado", "Nivel", "Puntos", "Racha");
    private final JLabel position = new JLabel(" ");

    MyRankingPanel() {
        super(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        addPosition();
        addTable();
    }

    private void addPosition() {
        position.setFont(position.getFont().deriveFont(Font.BOLD, 16f));
        add(position, BorderLayout.NORTH);
    }

    private void addTable() {
        JTable table = new JTable(model);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    void show(List<ScoreReport.Summary> ranking, String myId) {
        model.setRowCount(0);
        position.setText(" ");
        for (int i = 0; i < ranking.size(); i++) {
            ScoreReport.Summary s = ranking.get(i);
            boolean me = s.employeeId().equals(myId);
            model.addRow(new Object[]{i + 1, s.fullName() + (me ? "  (tú)" : ""), s.level(), s.points(), s.currentStreak()});
            if (me) position.setText("Estás en la posición " + (i + 1) + " de " + ranking.size());
        }
    }
}
