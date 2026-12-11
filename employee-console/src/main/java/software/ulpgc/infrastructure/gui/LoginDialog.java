package software.ulpgc.infrastructure.gui;

import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.employee.client.model.Employee;
import software.ulpgc.employee.client.ports.EmployeeAuthentication;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Employee login: asks for the id and PIN until they are correct.
 * The check runs in the background so the window does not freeze. Cancelling closes the application.
 */
class LoginDialog {
    private final EmployeeAuthentication authentication;

    LoginDialog(EmployeeAuthentication authentication) {
        this.authentication = authentication;
    }

    void login(Consumer<Employee> onSuccess) {
        JTextField id = new JTextField(15);
        JPasswordField pin = new JPasswordField(15);
        JPanel panel = createPanel(id, pin);
        checkAnswer(panel);

        String employeeId = id.getText().trim();
        String employeePin = new String(pin.getPassword());
        authenticate(onSuccess, employeeId, employeePin);
    }

    private void authenticate(Consumer<Employee> onSuccess, String employeeId, String employeePin) {
        BackgroundTask.run(() -> authentication.authenticate(employeeId, employeePin), result -> {
            if (result.isPresent()) {
                onSuccess.accept(result.get());
                return;
            }
            JOptionPane.showMessageDialog(null, "Identificador o PIN incorrectos", "Error", JOptionPane.ERROR_MESSAGE);
            login(onSuccess);
        }, error -> {
            BackgroundTask.showError(null, error);
            login(onSuccess);
        });
    }

    private static void checkAnswer(JPanel panel) {
        int answer = JOptionPane.showConfirmDialog(null, panel, "Iniciar sesión",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) System.exit(0);
    }

    private static JPanel createPanel(JTextField id, JPasswordField pin) {
        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("Identificador de empleado:"));
        panel.add(id);
        panel.add(new JLabel("PIN:"));
        panel.add(pin);
        return panel;
    }
}
