package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.model.EmployeeGroup;
import software.ulpgc.employee.client.ports.EmployeeManagement;
import software.ulpgc.employee.client.ports.Management;

import javax.swing.*;
import java.util.List;
import java.util.stream.Collectors;

/** Tab of the groups of employees that share a schedule. */
public class GroupsTab extends ManagementTab<EmployeeGroup> {
    private final EmployeeManagement employees;
    private List<Employee> employeeList = List.of();

    public GroupsTab(Management<EmployeeGroup> groups, EmployeeManagement employees, JLabel status) {
        super(groups, status, "Id", "Nombre", "Empleados");
        this.employees = employees;
    }

    @Override
    void loadReferences() {
        employeeList = employees.list();
    }

    @Override
    Object[] row(EmployeeGroup group) {
        String members = employeeList.stream().filter(e -> group.employeeIds().contains(e.id()))
                .map(Employee::fullName).collect(Collectors.joining(", "));
        return new Object[]{group.id(), group.name(), members};
    }

    @Override
    Editor<EmployeeGroup> editor(EmployeeGroup group) {
        return new GroupEditor(group, employeeList);
    }
}
