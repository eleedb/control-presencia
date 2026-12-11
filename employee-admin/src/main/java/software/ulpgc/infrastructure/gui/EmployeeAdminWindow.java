package software.ulpgc.infrastructure.gui;

import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.Toolbar;
import software.ulpgc.employee.client.ports.AttendanceQueries;
import software.ulpgc.employee.client.ports.EmployeeManagement;

import javax.swing.*;
import java.awt.*;

/**
 * Administrator/manager view with two tabs: employee management ({@link EmployeesTab})
 * and points ranking ({@link RankingTable}).
 */
public class EmployeeAdminWindow {
    private final AttendanceQueries attendance;
    private final JFrame frame = new JFrame("Administración de empleados");
    private final JLabel status = new JLabel(" ");
    private final EmployeesTab employeesTab;
    private final RankingTable rankingTable = new RankingTable();

    public EmployeeAdminWindow(EmployeeManagement employees, AttendanceQueries attendance) {
        this.attendance = attendance;
        this.employeesTab = new EmployeesTab(employees, attendance, status, this::reload);
    }

    public void show() {
        SwingUtilities.invokeLater(() -> {
            build();
            reload();
        });
    }

    private void build() {
        JPanel rankingTab = new JPanel(new BorderLayout());
        rankingTab.add(new Toolbar().button("Recargar", this::reload), BorderLayout.NORTH);
        rankingTab.add(rankingTable, BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Empleados", employeesTab);
        tabs.addTab("Ranking", rankingTab);
        tabs.addChangeListener(e -> reload());

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(tabs, BorderLayout.CENTER);
        status.setBorder(BorderFactory.createEmptyBorder(4, 8, 6, 8));
        frame.add(status, BorderLayout.SOUTH);
        frame.setSize(1000, 560);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void reload() {
        employeesTab.reload();
        BackgroundTask.run(frame, status, attendance::ranking, rankingTable::show);
    }
}
