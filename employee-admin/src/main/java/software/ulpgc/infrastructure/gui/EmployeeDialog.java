package software.ulpgc.infrastructure.gui;

import software.ulpgc.employee.client.gui.Formats;
import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.model.EmployeeForm;

import javax.swing.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** Dialog to create or edit an employee. It checks the format before sending it to the service. */
class EmployeeDialog {
    private static final String DEFAULT_START = "08:00";
    private static final String DEFAULT_END = "14:00";
    private static final String PIN_FORMAT = "\\d{4,8}";

    private final boolean editing;
    private final JTextField id = new JTextField(18);
    private final JTextField name = new JTextField(18);
    private final JTextField surname = new JTextField(18);
    private final JTextField job = new JTextField(18);
    private final JTextField start = new JTextField(DEFAULT_START, 6);
    private final JTextField end = new JTextField(DEFAULT_END, 6);
    private final JPasswordField pin = new JPasswordField(8);
    private final JCheckBox active = new JCheckBox("Activo", true);

    /** @param employee the employee to edit, or null for a new one */
    EmployeeDialog(Employee employee) {
        editing = employee != null;
        if (!editing) return;
        id.setText(employee.id());
        id.setEditable(false);
        name.setText(employee.name());
        surname.setText(employee.surname());
        job.setText(employee.job());
        start.setText(Formats.time(employee.startTime()));
        end.setText(Formats.time(employee.endTime()));
        active.setSelected(employee.active());
    }

    /** Shows the dialog until the data is valid or the user cancels. */
    boolean ask(Component parent, String title) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
        addRow(panel, "Identificador:", id);
        addRow(panel, "Nombre:", name);
        addRow(panel, "Apellidos:", surname);
        addRow(panel, "Puesto:", job);
        addRow(panel, "Hora de entrada (HH:mm):", start);
        addRow(panel, "Hora de salida (HH:mm):", end);
        addRow(panel, editing ? "Nuevo PIN (vacío = no cambiar):" : "PIN (4-8 dígitos):", pin);
        addRow(panel, "", active);
        while (JOptionPane.showConfirmDialog(parent, panel, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String error = validationError();
            if (error == null) return true;
            JOptionPane.showMessageDialog(parent, error);
        }
        return false;
    }

    EmployeeForm value() {
        return new EmployeeForm(id.getText().trim(), name.getText().trim(), surname.getText().trim(),
                job.getText().trim(), LocalTime.parse(start.getText().trim()), LocalTime.parse(end.getText().trim()),
                active.isSelected(), new String(pin.getPassword()));
    }

    private String validationError() {
        if (id.getText().isBlank() || name.getText().isBlank()) return "El identificador y el nombre son obligatorios";
        LocalTime from;
        LocalTime to;
        try {
            from = LocalTime.parse(start.getText().trim());
            to = LocalTime.parse(end.getText().trim());
        } catch (DateTimeParseException e) {
            return "Las horas deben tener el formato HH:mm";
        }
        if (!to.isAfter(from)) return "La hora de salida debe ser posterior a la de entrada";
        String p = new String(pin.getPassword());
        if ((!editing || !p.isEmpty()) && !p.matches(PIN_FORMAT)) return "El PIN debe tener entre 4 y 8 dígitos";
        return null;
    }

    private static void addRow(JPanel panel, String label, JComponent field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }
}
