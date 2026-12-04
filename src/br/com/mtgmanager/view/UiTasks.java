package br.com.mtgmanager.view;

import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.SwingWorker;

/** Executa operações de banco fora da Event Dispatch Thread do Swing. */
final class UiTasks {
    private UiTasks() { }

    static <T> void run(Component owner, Callable<T> task,
            Consumer<T> onSuccess, Consumer<Exception> onError) {
        Cursor previous = owner == null ? null : owner.getCursor();
        if (owner != null) owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                if (owner != null) owner.setCursor(previous == null
                        ? Cursor.getDefaultCursor() : previous);
                try {
                    T result = get();
                    if (onSuccess != null) onSuccess.accept(result);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    if (onError != null) onError.accept(ex);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    Exception error = cause instanceof Exception e
                            ? e : new Exception(cause == null ? ex.getMessage() : cause.getMessage(), cause);
                    if (onError != null) onError.accept(error);
                }
            }
        }.execute();
    }

    static void run(Component owner, ThrowingRunnable task,
            Runnable onSuccess, Consumer<Exception> onError) {
        run(owner, () -> {
            task.run();
            return Boolean.TRUE;
        }, ignored -> {
            if (onSuccess != null) onSuccess.run();
        }, onError);
    }

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }
}
