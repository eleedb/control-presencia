package software.ulpgc.infrastructure.gui;

import software.ulpgc.common.ui.ReadOnlyTableModel;
import software.ulpgc.employee.client.gui.Formats;
import software.ulpgc.employee.client.model.ScoreReport;

import javax.swing.*;
import java.util.List;

/** Employees ranked by points, with their statistics. */
class RankingTable extends JScrollPane {
    private final ReadOnlyTableModel model = new ReadOnlyTableModel("Posición", "Id", "Empleado", "Nivel", "Puntos",
            "Racha", "Puntual", "Retrasos", "Faltas", "Salidas antic.", "Horas extra", "Jornadas extra.");

    RankingTable() {
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);
        setViewportView(table);
    }

    void show(List<ScoreReport.Summary> ranking) {
        model.setRowCount(0);
        for (int i = 0; i < ranking.size(); i++) {
            ScoreReport.Summary s = ranking.get(i);
            ScoreReport.Stats st = s.stats();
            model.addRow(new Object[]{i + 1, s.employeeId(), s.fullName(), s.level(), s.points(),
                    s.currentStreak(), st.onTime(), st.lateArrivals(), st.absences(), st.earlyExits(),
                    Formats.hours(st.overtimeMinutes()), st.extraordinaryDays()});
        }
    }
}
