package software.ulpgc.employee.client.gui;

import software.ulpgc.employee.client.model.ScoreReport;

import javax.swing.*;
import java.awt.*;

/** Score header: name, points, level, progress to the next level and statistics. */
class ScoreHeader extends JPanel {
    private final JLabel name = new JLabel(" ");
    private final JLabel level = new JLabel(" ");
    private final JLabel points = new JLabel(" ");
    private final JLabel stats = new JLabel(" ");
    private final JProgressBar progress = new JProgressBar();

    ScoreHeader() {
        super(new BorderLayout(10, 6));
        name.setFont(name.getFont().deriveFont(Font.BOLD, 20f));
        setLevel();
        points.setFont(points.getFont().deriveFont(Font.BOLD, 28f));
        progress.setStringPainted(true);

        JPanel left = createLeftPanel();
        JPanel right = createRightPanel();

        add(left, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        add(progress, BorderLayout.SOUTH);
    }

    private JPanel createRightPanel() {
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.add(points);
        right.add(level);
        return right;
    }

    private JPanel createLeftPanel() {
        JPanel left = new JPanel(new GridLayout(2, 1));
        left.add(name);
        left.add(stats);
        return left;
    }

    private void setLevel() {
        level.setFont(level.getFont().deriveFont(Font.BOLD, 18f));
        level.setOpaque(true);
        level.setForeground(Color.WHITE);
        level.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
    }

    void show(ScoreReport report) {
        setTexts(report);
        if (report.nextLevel() == null) {
            maxLevel();
        } else {
            nextLevel(report);
        }
    }

    private void nextLevel(ScoreReport report) {
        progress.setMaximum(Math.max(1, report.points() + report.pointsToNextLevel()));
        progress.setValue(report.points());
        progress.setString("Faltan " + report.pointsToNextLevel() + " puntos para " + report.nextLevel());
    }

    private void maxLevel() {
        progress.setMaximum(1);
        progress.setValue(1);
        progress.setString("Nivel máximo alcanzado");
    }

    private void setTexts(ScoreReport report) {
        name.setText(report.fullName() + "  (" + report.employeeId() + ")");
        points.setText(report.points() + " pts");
        level.setText(report.level());
        level.setBackground(Formats.levelColor(report.level()));
        stats.setText(statsText(report.stats(), report.currentStreak()));
    }

    private static String statsText(ScoreReport.Stats s, int streak) {
        return "<html>Días trabajados: " + s.workedDays() + " &nbsp; Puntual: " + s.onTime()
                + " &nbsp; Retrasos: " + s.lateArrivals() + " &nbsp; Faltas: " + s.absences()
                + " &nbsp; Salidas anticipadas: " + s.earlyExits() + " &nbsp; Sin salida: " + s.missingExits()
                + "<br>Horas trabajadas: " + Formats.hours(s.workedMinutes()) + " de " + Formats.hours(s.expectedMinutes()) + " esperadas"
                + " &nbsp; Horas extra: " + Formats.hours(s.overtimeMinutes())
                + " &nbsp; Jornadas extraordinarias: " + s.extraordinaryDays() + " (" + Formats.hours(s.extraordinaryMinutes()) + ")"
                + " &nbsp; Racha actual: " + streak + "</html>";
    }
}
