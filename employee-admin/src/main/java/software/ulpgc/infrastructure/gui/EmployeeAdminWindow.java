package software.ulpgc.infrastructure.gui;

import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.Toolbar;
import software.ulpgc.employee.client.model.EmployeeGroup;
import software.ulpgc.employee.client.model.Incident;
import software.ulpgc.employee.client.model.Schedule;
import software.ulpgc.employee.client.model.ScheduleAssignment;
import software.ulpgc.employee.client.ports.AttendanceQueries;
import software.ulpgc.employee.client.ports.EmployeeManagement;
import software.ulpgc.employee.client.ports.Management;
import software.ulpgc.infrastructure.gui.schedule.AssignmentsTab;
import software.ulpgc.infrastructure.gui.schedule.GroupsTab;
import software.ulpgc.infrastructure.gui.schedule.IncidentsTab;
import software.ulpgc.infrastructure.gui.schedule.ManagementTab;
import software.ulpgc.infrastructure.gui.schedule.PresenceTab;
import software.ulpgc.infrastructure.gui.schedule.SchedulesTab;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Administrator/manager window: one tab for each thing that is managed or consulted. A tab reloads its data when it is chosen. */
public class EmployeeAdminWindow {
    private final AttendanceQueries attendance;
    private final JFrame frame = new JFrame("Administración de empleados");
    private final JLabel status = new JLabel(" ");
    private final JTabbedPane tabs = new JTabbedPane();
    /** How each tab is reloaded, in the order of the tabs. */
    private final List<Runnable> reloads = new ArrayList<>();
    private final RankingTable rankingTable = new RankingTable();

    public EmployeeAdminWindow(EmployeeManagement employees, AttendanceQueries attendance, Management<Schedule> schedules,
                               Management<EmployeeGroup> groups, Management<ScheduleAssignment> assignments,
                               Management<Incident> incidents) {
        this.attendance = attendance;
        EmployeesTab employeesTab = new EmployeesTab(employees, attendance, status);
        ManagementTab<Schedule> schedulesTab = new ManagementTab<>(schedules, new SchedulesTab(), status);
        ManagementTab<EmployeeGroup> groupsTab = new ManagementTab<>(groups, new GroupsTab(employees), status);
        ManagementTab<ScheduleAssignment> assignmentsTab =
                new ManagementTab<>(assignments, new AssignmentsTab(schedules, employees, groups), status);
        ManagementTab<Incident> incidentsTab = new ManagementTab<>(incidents, new IncidentsTab(employees), status);
        PresenceTab presenceTab = new PresenceTab(attendance, employees, status);
        ChangesTab changesTab = new ChangesTab(employees, status);

        addTab("Empleados", employeesTab, employeesTab::reload);
        addTab("Horarios", schedulesTab, schedulesTab::reload);
        addTab("Grupos", groupsTab, groupsTab::reload);
        addTab("Asignaciones", assignmentsTab, assignmentsTab::reload);
        addTab("Incidencias", incidentsTab, incidentsTab::reload);
        addTab("Presencia", presenceTab, presenceTab::reload);
        addTab("Ranking", rankingTab(), this::reloadRanking);
        addTab("Cambios", changesTab, changesTab::reload);
    }

    public void show() {
        SwingUtilities.invokeLater(() -> {
            build();
            reloadSelectedTab();
        });
    }

    private void addTab(String title, JPanel tab, Runnable reload) {
        tabs.addTab(title, tab);
        reloads.add(reload);
    }

    private JPanel rankingTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new Toolbar().button("Recargar", this::reloadRanking), BorderLayout.NORTH);
        panel.add(rankingTable, BorderLayout.CENTER);
        return panel;
    }

    private void build() {
        tabs.addChangeListener(e -> reloadSelectedTab());
        status.setBorder(BorderFactory.createEmptyBorder(4, 8, 6, 8));
        showFrame();
    }

    private void showFrame() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(tabs, BorderLayout.CENTER);
        frame.add(status, BorderLayout.SOUTH);
        frame.setSize(1000, 560);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void reloadSelectedTab() {
        reloads.get(tabs.getSelectedIndex()).run();
    }

    private void reloadRanking() {
        BackgroundTask.run(frame, status, attendance::ranking, ranking -> {
            rankingTable.show(ranking);
            status.setText(ranking.size() + " empleados activos");
        });
    }
}
