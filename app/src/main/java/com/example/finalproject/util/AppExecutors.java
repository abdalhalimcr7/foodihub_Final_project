package com.example.finalproject.util;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Centralized ExecutorService for all background tasks (database, network callbacks).
 * Uses a single-threaded executor to serialize DB writes and avoid concurrent modification issues.
 */
public class AppExecutors {

    private static final Object LOCK = new Object();
    private static AppExecutors sInstance;
    private final Executor diskIO;

    private AppExecutors() {
        diskIO = Executors.newSingleThreadExecutor();
    }

    public static AppExecutors getInstance() {
        synchronized (LOCK) {
            if (sInstance == null) {
                sInstance = new AppExecutors();
            }
            return sInstance;
        }
    }

    public Executor diskIO() {
        return diskIO;
    }

    /**
     * Runs a task on the main thread (UI thread).
     * Convenience wrapper around Handler(Looper.getMainLooper()).
     */
    public interface MainThreadExecutor extends Executor {}

    public static class MainThreadExecutorImpl implements MainThreadExecutor {
        private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());

        @Override
        public void execute(Runnable command) {
            handler.post(command);
        }
    }
}