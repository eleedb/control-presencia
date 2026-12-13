package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.ui.BackgroundTask;
import software.ulpgc.common.ui.Toolbar;

import javax.swing.*;
import java.awt.*;
import java.util.function.UnaryOperator;

/** Form that creates or edits something. Its window stays open until the service accepts the data, so nothing typed is lost. */
abstract class Editor<T> extends JPanel {
    Editor(LayoutManager layout) {
        super(layout);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
    }

    /** What is in the form. It throws {@link InvalidDataException} if something is badly written. */
    abstract T value();

    /** @param save sends the value to the service */
    void open(Component parent, String title, UnaryOperator<T> save, Runnable onSaved) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.add(this, BorderLayout.CENTER);
        dialog.add(new Toolbar(FlowLayout.RIGHT)
                .button("Guardar", () -> save(dialog, save, onSaved))
                .button("Cancelar", dialog::dispose), BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private void save(JDialog dialog, UnaryOperator<T> save, Runnable onSaved) {
        try {
            T data = value();
            BackgroundTask.run(dialog, () -> save.apply(data), saved -> {
                dialog.dispose();
                onSaved.run();
            });
        } catch (InvalidDataException e) {
            BackgroundTask.showError(dialog, e);
        }
    }

    void addField(Container panel, String label, JComponent field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }
}
