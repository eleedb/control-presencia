package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.model.EmployeeGroup;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Form of a group: its data and a check box for each employee. */
class GroupEditor implements Form<EmployeeGroup> {
    private final JPanel panel = new JPanel(new BorderLayout(6, 6));
    private final JTextField id = new JTextField(8);
    private final JTextField name = new JTextField(18);
    private final Map<String, JCheckBox> members = new LinkedHashMap<>();

    /** @param group the group to edit, or null for a new one */
    GroupEditor(EmployeeGroup group, List<Employee> employees) {
        if (group != null) {
            id.setText(group.id());
            id.setEditable(false);
            name.setText(group.name());
        }
        panel.add(createDataPanel(), BorderLayout.NORTH);
        panel.add(createScrollPane(createMembersPanel(group, employees)), BorderLayout.CENTER);
    }

    /** One check box for each employee, checked if they already belong to the group. */
    private JPanel createMembersPanel(EmployeeGroup group, List<Employee> employees) {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        for (Employee e : employees) {
            JCheckBox box = new JCheckBox(Option.of(e).text(), group != null && group.employeeIds().contains(e.id()));
            members.put(e.id(), box);
            list.add(box);
        }
        return list;
    }

    private static JScrollPane createScrollPane(JPanel list) {
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(420, 220));
        scroll.setBorder(BorderFactory.createTitledBorder("Empleados del grupo"));
        return scroll;
    }

    private JPanel createDataPanel() {
        JPanel data = new JPanel(new FlowLayout(FlowLayout.LEFT));
        Editor.addField(data, "Identificador:", id);
        Editor.addField(data, "Nombre:", name);
        return data;
    }

    @Override
    public JComponent panel() {
        return panel;
    }

    @Override
    public EmployeeGroup value() {
        return new EmployeeGroup(id.getText().trim(), name.getText().trim(), members.entrySet().stream()
                .filter(m -> m.getValue().isSelected()).map(Map.Entry::getKey).collect(Collectors.toSet()));
    }
}
