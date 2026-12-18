package software.ulpgc.infrastructure.gui.schedule;

/** What changes from one {@link ManagementTab} to another: its columns, how a row is shown and which form edits it. */
public interface TabContent<T> {
    String[] columns();

    /** The cells of {@code item}, in the order of the columns. */
    Object[] row(T item);

    /** @param item the one to edit, or null for a new one */
    Editor<T> editor(T item);

    /** Reads what the rows and the form need besides the items (names of employees, for example). It runs in the background. */
    default void loadReferences() {
    }
}
