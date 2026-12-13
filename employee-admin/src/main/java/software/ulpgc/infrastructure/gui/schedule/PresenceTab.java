package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.ReadOnlyTableModel;
import software.ulpgc.employee.client.gui.Formats;
import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.model.PresenceReport;
import software.ulpgc.employee.client.model.ScoreReport;
import software.ulpgc.employee.client.model.ScoreReport.Status;
import software.ulpgc.employee.client.ports.AttendanceQueries;
import software.ulpgc.employee.client.ports.EmployeeManagement;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** Presence tab: whether an employee was present, absent or has the exit pending during a period, and their hours. */
public class PresenceTab extends JPanel {
    private final AttendanceQueries attendance;
    private final EmployeeManagement employees;
    private final JLabel status;
    private final JComboBox<Option<String>> employee = new JComboBox<>();
    private final JTextField from = new JTextField(DateText.format(LocalDate.now().withDayOfMonth(1)), 9);
    private final JTextField to = new JTextField(DateText.format(LocalDate.now()), 9);
    private final ReadOnlyTableModel model =
            new ReadOnlyTableModel("Fecha", "Estado", "Entrada", "Salida", "Trabajado", "Esperado", "Diferencia", "Detalle");
    private final JLabel summary = new JLabel("Elige un empleado y un periodo");

    public PresenceTab(AttendanceQueries attendance, EmployeeManagement employees, JLabel status) {
        super(new BorderLayout());
        this.attendance = attendance;
        this.employees = employees;
        this.status = status;
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 14f));
        summary.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(createFilters(), BorderLayout.NORTH);
        add(new JScrollPane(createTable()), BorderLayout.CENTER);
        add(summary, BorderLayout.SOUTH);
    }

    private JPanel createFilters() {
        JButton search = new JButton("Consultar");
        search.addActionListener(e -> search());
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent c : List.of(new JLabel("Empleado:"), employee, new JLabel("Desde:"), from, new JLabel("Hasta:"), to, search))
            filters.add(c);
        return filters;
    }

    private JTable createTable() {
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(7).setPreferredWidth(300);
        return table;
    }

    /** Updates the list of employees, keeping the chosen one. */
    public void reload() {
        BackgroundTask.run(this, status, employees::list, this::showEmployees);
    }

    private void showEmployees(List<Employee> list) {
        Object selected = employee.getSelectedItem();
        employee.removeAllItems();
        list.forEach(e -> employee.addItem(Option.of(e)));
        if (selected != null) employee.setSelectedItem(selected);
        status.setText(list.size() + " empleados");
    }

    private void search() {
        try {
            String id = Option.selected(employee);
            LocalDate first = DateText.parse(from.getText());
            LocalDate last = DateText.parse(to.getText());
            BackgroundTask.run(this, status, () -> attendance.presence(id, first, last), this::show);
        } catch (InvalidDataException e) {
            BackgroundTask.showError(this, e);
        }
    }

    private void show(PresenceReport report) {
        model.setRowCount(0);
        for (ScoreReport.Day d : report.days())
            model.addRow(new Object[]{DateText.format(d.date()), label(d), Formats.time(d.entry()), Formats.time(d.exit()),
                    Formats.hours(d.workedMinutes()), Formats.hours(d.expectedMinutes()),
                    difference(d.workedMinutes() - d.expectedMinutes()), String.join(" · ", d.events())});
        summary.setText("<html>" + report.fullName() + ": presente " + report.present() + " · ausente " + report.absent()
                + " · salida pendiente " + report.pendingExit() + "<br>Horas trabajadas " + Formats.hours(report.workedMinutes())
                + " de " + Formats.hours(report.expectedMinutes()) + " esperadas ("
                + difference(report.workedMinutes() - report.expectedMinutes()) + ")</html>");
        status.setText(report.days().size() + " días");
    }

    private static String label(ScoreReport.Day day) {
        return switch (day.presence()) {
            case PRESENT -> "Presente";
            case PENDING_EXIT -> "Salida pendiente";
            case ABSENT -> day.status() == Status.JUSTIFIED ? "Ausente (justificado)" : "Ausente";
        };
    }

    private static String difference(long minutes) {
        return (minutes < 0 ? "-" : minutes > 0 ? "+" : "") + Formats.hours(Math.abs(minutes));
    }
}
