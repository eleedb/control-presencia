package software.ulpgc.infrastructure;

import com.google.gson.Gson;
import software.ulpgc.architecture.ports.in.DeviceReader;

import javax.swing.*;
import java.awt.*;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class MockDeviceReader implements DeviceReader {
    private final BlockingQueue<String> queue = new LinkedBlockingQueue<>();
    private final Gson gson = new Gson();

    private JTextField buildingIdField;
    private JTextField buildingNameField;
    private JTextField employeeNameField;
    private JTextField employeeSurnameField;
    private JTextField employeeJobField;

    @Override
    public String read() {
        // Lanzamos la ventana gráfica en el hilo de eventos de Swing
        SwingUtilities.invokeLater(this::createAndShowGUI);

        try {
            // El hilo se pausa aquí (bloqueante) hasta que el usuario pulse un botón de la interfaz
            return queue.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Lectura interrumpida", e);
        }
    }

    private void createAndShowGUI() {
        JFrame frame = new JFrame("Terminal de Asistencia - Fichaje");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(400, 350);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());

        // Panel de formulario (campos)
        JPanel formPanel = new JPanel(new GridLayout(5, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        formPanel.add(new JLabel("ID Edificio:"));
        buildingIdField = new JTextField("B1");
        formPanel.add(buildingIdField);

        formPanel.add(new JLabel("Nombre Edificio:"));
        buildingNameField = new JTextField("Informatica");
        formPanel.add(buildingNameField);

        formPanel.add(new JLabel("Nombre Empleado:"));
        employeeNameField = new JTextField("Elena");
        formPanel.add(employeeNameField);

        formPanel.add(new JLabel("Apellido Empleado:"));
        employeeSurnameField = new JTextField("García");
        formPanel.add(employeeSurnameField);

        formPanel.add(new JLabel("Puesto / Job:"));
        employeeJobField = new JTextField("Desarrolladora");
        formPanel.add(employeeJobField);

        frame.add(formPanel, BorderLayout.CENTER);

        // Panel de botones inferiores
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));

        JButton btnIn = new JButton("Firmar Entrada (In)");
        JButton btnOut = new JButton("Firmar Salida (Out)");

        // Estilos rápidos para distinguir los botones
        btnIn.setBackground(new Color(46, 204, 113));
        btnIn.setForeground(Color.WHITE);
        btnOut.setBackground(new Color(231, 76, 60));
        btnOut.setForeground(Color.WHITE);

        btnIn.addActionListener(e -> submitData(frame, "In"));
        btnOut.addActionListener(e -> submitData(frame, "Out"));

        buttonPanel.add(btnIn);
        buttonPanel.add(btnOut);

        frame.add(buttonPanel, BorderLayout.SOUTH);
        frame.setVisible(true);
    }

    private void submitData(JFrame frame, String type) {
        // Construimos el mapa con los datos introducidos en la interfaz
        Map<String, Object> eventMap = Map.of(
                "ts", Instant.now().toString(),
                "building", Map.of("id", buildingIdField.getText(), "name", buildingNameField.getText()),
                "employee", Map.of("name", employeeNameField.getText(), "surname", employeeSurnameField.getText(), "job", employeeJobField.getText()),
                "type", type
        );

        String jsonPayload = gson.toJson(eventMap);

        // Cerramos la ventana gráfica
        frame.dispose();

        // Enviamos el JSON a la cola bloqueante para que el caso de uso lo reciba y continúe
        try {
            queue.put(jsonPayload);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}