package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.error.InvalidDataException;

import javax.swing.*;

/** What changes from one {@link Editor} to another: its fields and how they are read. */
interface Form<T> {
    JComponent panel();

    /** What is in the form. It throws {@link InvalidDataException} if something is badly written. */
    T value();
}
