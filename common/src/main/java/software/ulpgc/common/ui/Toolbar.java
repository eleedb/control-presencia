package software.ulpgc.common.ui;

import javax.swing.*;
import java.awt.*;

/** Row of buttons aligned to the left (or to the right). Each button runs an action. */
public class Toolbar extends JPanel {
    public Toolbar() {
        this(FlowLayout.LEFT);
    }

    public Toolbar(int alignment) {
        super(new FlowLayout(alignment));
    }

    public Toolbar button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        add(button);
        return this;
    }
}
