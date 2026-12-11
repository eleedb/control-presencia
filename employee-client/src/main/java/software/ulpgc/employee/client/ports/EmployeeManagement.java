package software.ulpgc.employee.client.ports;

import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.model.EmployeeForm;

import java.util.List;

/** Employee management (used by the administrator). */
public interface EmployeeManagement {
    List<Employee> list();

    Employee create(EmployeeForm form);

    Employee update(EmployeeForm form);

    void delete(String id);
}
