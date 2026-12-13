package software.ulpgc.infrastructure.gui;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.URI;

/** A QR with its colored header, the code as text and a button to open it in the browser of this computer (testing). */
class QrCodePanel extends JPanel {
    private final QrCodeRenderer renderer;
    private final JLabel image = new JLabel();
    private final JLabel code = new JLabel(" ", SwingConstants.CENTER);
    private final JButton open = new JButton("Abrir en este equipo");
    private String url;

    QrCodePanel(String title, Color color, int size) {
        super(new BorderLayout());
        renderer = new QrCodeRenderer(size);
        setBorder(BorderFactory.createLineBorder(color, 4));
        add(header(title, color), BorderLayout.NORTH);
        add(qrImage(size), BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
    }

    void show(String attendanceCode, String url) {
        this.url = url;
        image.setIcon(new ImageIcon(renderer.render(url)));
        image.setToolTipText(url);
        code.setText(attendanceCode);
        open.setEnabled(true);
    }

    void clear() {
        url = null;
        image.setIcon(null);
        code.setText(" ");
        open.setEnabled(false);
    }

    private static JLabel header(String title, Color color) {
        JLabel header = new JLabel(title, SwingConstants.CENTER);
        header.setOpaque(true);
        header.setBackground(color);
        header.setForeground(Color.WHITE);
        header.setFont(header.getFont().deriveFont(Font.BOLD, 26f));
        header.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        return header;
    }

    private JLabel qrImage(int size) {
        image.setHorizontalAlignment(SwingConstants.CENTER);
        image.setPreferredSize(new Dimension(size + 20, size + 20));
        return image;
    }

    private JPanel footer() {
        code.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
        open.addActionListener(e -> browse());
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(code, BorderLayout.CENTER);
        footer.add(open, BorderLayout.SOUTH);
        return footer;
    }

    private void browse() {
        if (url == null || !Desktop.isDesktopSupported()) return;
        try {
            Desktop.getDesktop().browse(URI.create(url));
        } catch (IOException | UnsupportedOperationException e) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir el navegador:\n" + url);
        }
    }
}
