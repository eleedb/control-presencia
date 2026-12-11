package software.ulpgc.employee.client.gui;

import software.ulpgc.common.ui.ReadOnlyTableModel;
import software.ulpgc.employee.client.model.AttendanceRecord;
import software.ulpgc.employee.client.model.ScoreReport;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows an employee's score: level, points, progress to the next level,
 * statistics, daily detail and attendance records. Used by both employee-admin and employee-console.
 */
public class ScorePanel extends JPanel {
    private static final int DETAIL_COLUMN = 5;

    private final ScoreHeader header = new ScoreHeader();
    private final ReadOnlyTableModel days = new ReadOnlyTableModel("Fecha", "Entrada", "Salida", "Estado", "Puntos", "Detalle");
    private final ReadOnlyTableModel records = new ReadOnlyTableModel("Fecha y hora", "Tipo", "Edificio");
    private final List<ScoreReport.Status> rowStatus = new ArrayList<>();

    public ScorePanel() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(header, BorderLayout.NORTH);

        JTable daysTable = createDaysTable();
        JTable recordsTable = new JTable(records);
        recordsTable.setRowHeight(22);

        JTabbedPane tabs = createTabs(daysTable, recordsTable);
        add(tabs, BorderLayout.CENTER);
    }

    private static JTabbedPane createTabs(JTable daysTable, JTable recordsTable) {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Asistencia por días", new JScrollPane(daysTable));
        tabs.addTab("Fichajes", new JScrollPane(recordsTable));
        return tabs;
    }

    private JTable createDaysTable() {
        JTable daysTable = new JTable(days);
        daysTable.setRowHeight(24);
        daysTable.getColumnModel().getColumn(DETAIL_COLUMN).setPreferredWidth(380);
        daysTable.setDefaultRenderer(Object.class, new StatusRenderer());
        return daysTable;
    }

    public void show(ScoreReport report, List<AttendanceRecord> history) {
        header.show(report);
        showDays(report.days());
        showRecords(history);
    }

    private void showDays(List<ScoreReport.Day> list) {
        days.setRowCount(0);
        rowStatus.clear();
        for (ScoreReport.Day d : list) {
            rowStatus.add(d.status());
            days.addRow(new Object[]{d.date(), Formats.time(d.entry()), Formats.time(d.exit()), Formats.label(d.status()),
                    Formats.signed(d.points()), String.join(" · ", d.events())});
        }
    }

    private void showRecords(List<AttendanceRecord> history) {
        records.setRowCount(0);
        for (AttendanceRecord r : history) {
            records.addRow(new Object[]{Formats.DATE_TIME.format(r.ts()),
                    r.type() == AttendanceRecord.Type.IN ? "Entrada" : "Salida",
                    r.buildingId() + " - " + r.buildingName()});
        }
    }

    /** Colors each row according to the status of the day. */
    private class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, col);
            if (!selected) {
                int modelRow = table.convertRowIndexToModel(row);
                c.setBackground(modelRow < rowStatus.size() ? Formats.color(rowStatus.get(modelRow)) : Color.WHITE);
                c.setForeground(Color.BLACK);
            }
            return c;
        }
    }
}
