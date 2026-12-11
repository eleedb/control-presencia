package software.ulpgc.infrastructure.gui;

import software.ulpgc.employee.client.gui.ScorePanel;
import software.ulpgc.employee.client.model.AttendanceRecord;
import software.ulpgc.employee.client.model.ScoreReport;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Window with an employee's attendance and points. */
final class ScoreDialog {
    private ScoreDialog() {
    }

    static void open(Component parent, String title, ScoreReport score, List<AttendanceRecord> history) {
        ScorePanel panel = new ScorePanel();
        panel.show(score, history);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), title); // does not block the main window
        dialog.add(panel);
        dialog.setSize(950, 560);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}
