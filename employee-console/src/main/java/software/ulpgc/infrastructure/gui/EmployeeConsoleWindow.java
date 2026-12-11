package software.ulpgc.infrastructure.gui;

import software.ulpgc.architecture.domain.EmployeeDashboardLoader;
import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.Toolbar;
import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.ports.AttendanceQueries;
import software.ulpgc.employee.client.ports.EmployeeAuthentication;

import javax.swing.*;
import java.awt.*;

/** Employee view: after logging in, the employee sees their attendance, points, the ranking and the rules. */
public class EmployeeConsoleWindow {
    private final LoginDialog loginDialog;
    private final EmployeeDashboardLoader loader;
    private final JFrame frame = new JFrame("Mi asistencia");
    private final EmployeeDashboardPanel dashboard = new EmployeeDashboardPanel();
    private Employee employee;

    public EmployeeConsoleWindow(EmployeeAuthentication authentication, AttendanceQueries attendance) {
        this.loginDialog = new LoginDialog(authentication);
        this.loader = new EmployeeDashboardLoader(attendance);
    }

    public void show() {
        SwingUtilities.invokeLater(() -> {
            build();
            loginDialog.login(this::onLogin);
        });
    }

    private void build() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(new Toolbar(FlowLayout.RIGHT)
                .button("Actualizar", this::load)
                .button("Cerrar sesión", this::logout), BorderLayout.NORTH);
        frame.add(dashboard, BorderLayout.CENTER);
        frame.setSize(1000, 640);
        frame.setLocationRelativeTo(null);
    }

    private void onLogin(Employee employee) {
        this.employee = employee;
        frame.setTitle("Mi asistencia - " + employee.fullName());
        frame.setVisible(true);
        load();
    }

    private void logout() {
        employee = null;
        frame.setVisible(false);
        loginDialog.login(this::onLogin);
    }

    private void load() {
        if (employee == null) return;
        String id = employee.id();
        BackgroundTask.run(frame, () -> loader.load(id), data -> dashboard.show(data, id));
    }
}
