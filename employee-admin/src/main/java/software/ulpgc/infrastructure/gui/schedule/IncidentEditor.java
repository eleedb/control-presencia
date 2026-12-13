package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.employee.client.model.Incident;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** Form of an incident. Writing only the dates means whole days, both included; with the time, only those hours. */
class IncidentEditor extends Editor<Incident> {
    private final String id;
    private final JComboBox<Option<String>> employee;
    private final JComboBox<Incident.Type> type = new JComboBox<>(Incident.Type.values());
    private final JCheckBox justified = new JCheckBox("Justificada (no cuenta como falta)", true);
    private final JTextField from = new JTextField(DateText.format(LocalDate.now()), 14);
    private final JTextField to = new JTextField(DateText.format(LocalDate.now()), 14);
    private final JTextField notes = new JTextField(20);

    /** @param incident the incident to edit, or null for a new one for today */
    IncidentEditor(Incident incident, List<Option<String>> employees) {
        super(new GridLayout(0, 2, 6, 6));
        id = incident == null ? null : incident.id();
        employee = Option.combo(employees, incident == null ? null : incident.employeeId());
        if (incident != null) {
            type.setSelectedItem(incident.type());
            justified.setSelected(incident.justified());
            from.setText(DateText.formatStart(incident));
            to.setText(DateText.formatEnd(incident));
            notes.setText(incident.notes());
        }
        addFields();
    }

    private void addFields() {
        addField(this, "Empleado:", employee);
        addField(this, "Tipo:", type);
        addField(this, "", justified);
        addField(this, "Desde (dd/mm/aaaa o dd/mm/aaaa hh:mm):", from);
        addField(this, "Hasta, incluido:", to);
        addField(this, "Observaciones:", notes);
    }

    @Override
    Incident value() {
        return new Incident(id, Option.selected(employee), (Incident.Type) type.getSelectedItem(), justified.isSelected(),
                DateText.parseStart(from.getText()), DateText.parseEnd(to.getText()), notes.getText().trim());
    }
}
