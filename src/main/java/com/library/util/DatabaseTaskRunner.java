package com.library.util;

import javafx.application.Platform;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/** Runs database work away from JavaFX's application thread. */
public final class DatabaseTaskRunner {
    @FunctionalInterface
    public interface Task<T> {
        T run() throws Exception;
    }

    private static final AtomicInteger THREAD_NUMBER = new AtomicInteger();
    private static final ThreadFactory THREAD_FACTORY = task -> {
        Thread thread = new Thread(task, "library-db-" + THREAD_NUMBER.incrementAndGet());
        thread.setDaemon(true);
        return thread;
    };
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3, THREAD_FACTORY);

    private DatabaseTaskRunner() { }

    public static <T> void submit(Task<T> task, Consumer<T> onSuccess, Consumer<Exception> onFailure) {
        EXECUTOR.execute(() -> {
            try {
                T result = task.run();
                Platform.runLater(() -> onSuccess.accept(result));
            } catch (Exception exception) {
                Platform.runLater(() -> onFailure.accept(exception));
            }
        });
    }
}
