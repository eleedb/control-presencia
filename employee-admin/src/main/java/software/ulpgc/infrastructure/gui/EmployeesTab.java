package software.ulpgc.infrastructure.gui;

import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.Toolbar;
import software.ulpgc.employee.client.model.AttendanceRecord;
import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.model.ScoreReport;
import software.ulpgc.employee.client.ports.AttendanceQueries;
import software.ulpgc.employee.client.ports.EmployeeManagement;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Employee management tab: create, edit, delete and see their attendance and points. */
class EmployeesTab extends JPanel {
    private record Detail(ScoreReport score, List<AttendanceRecord> history) {
    }

    private final EmployeeManagement employees;
    private final AttendanceQueries attendance;
    private final JLabel status;
    private final Runnable onChange;
    private final EmployeeTable table = new EmployeeTable(this::showDetail);

    /** @param onChange called after creating, updating or deleting an employee (to reload the data) */
    EmployeesTab(EmployeeManagement employees, AttendanceQueries attendance, JLabel status, Runnable onChange) {
        super(new BorderLayout());
        this.employees = employees;
        this.attendance = attendance;
        this.status = status;
        this.onChange = onChange;
        add(new Toolbar()
                .button("Nuevo", this::createEmployee)
                .button("Editar", this::editEmployee)
                .button("Eliminar", this::deleteEmployee)
                .button("Ver asistencia y puntos", this::showDetail)
                .button("Recargar", onChange), BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
    }

    void reload() {
        call(employees::list, list -> {
            table.show(list);
            status.setText(list.size() + " empleados");
        });
    }

    private void createEmployee() {
        EmployeeDialog dialog = new EmployeeDialog(null);
        if (dialog.ask(this, "Nuevo empleado")) call(() -> employees.create(dialog.value()), e -> onChange.run());
    }

    private void editEmployee() {
        Employee selected = table.selected();
        if (selected == null) return;
        EmployeeDialog dialog = new EmployeeDialog(selected);
        if (dialog.ask(this, "Editar " + selected.fullName())) call(() -> employees.update(dialog.value()), e -> onChange.run());
    }

    private void deleteEmployee() {
        Employee selected = table.selected();
        if (selected == null) return;
        int answer = JOptionPane.showConfirmDialog(this,
                "¿Eliminar a " + selected.fullName() + "? También se borrará su historial de fichajes.",
                "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) call(() -> {
            employees.delete(selected.id());
            return null;
        }, x -> onChange.run());
    }

    private void showDetail() {
        Employee selected = table.selected();
        if (selected == null) return;
        call(() -> new Detail(attendance.score(selected.id()), attendance.attendance(selected.id())), detail ->
                ScoreDialog.open(this, "Asistencia de " + selected.fullName(), detail.score(), detail.history()));
    }

    /** Calls the service without blocking the window; on failure it shows the error in the status bar and in a dialog. */
    private <T> void call(Supplier<T> action, Consumer<T> onSuccess) {
        BackgroundTask.run(this, status, action, onSuccess);
    }
}
