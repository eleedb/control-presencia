package software.ulpgc.common.ui;

import javax.swing.*;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Runs a slow call (for example, to a REST service) outside the Swing thread and delivers
 * the result, or the error, back on the Swing thread. This way the window does not freeze.
 */
public final class BackgroundTask {
    private BackgroundTask() {
    }

    public static <T> void run(Supplier<T> call, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return call.get();
            }

            @Override
            protected void done() {
                T result;
                try {
                    result = get();
                } catch (ExecutionException e) {
                    onError.accept(e.getCause() != null ? e.getCause() : e);
                    return;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    onError.accept(e);
                    return;
                }
                onSuccess.accept(result);
            }
        }.execute();
    }

    /** Variant that shows the error in a dialog. */
    public static <T> void run(java.awt.Component parent, Supplier<T> call, Consumer<T> onSuccess) {
        run(call, onSuccess, error -> showError(parent, error));
    }

    /** Variant that, besides the dialog, writes the error in the window's status bar. */
    public static <T> void run(java.awt.Component parent, JLabel status, Supplier<T> call, Consumer<T> onSuccess) {
        run(call, onSuccess, error -> {
            status.setText("Error: " + error.getMessage());
            showError(parent, error);
        });
    }

    public static void showError(java.awt.Component parent, Throwable error) {
        String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
