package com.example.librarymanagement.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AppExecutors {
    private static volatile AppExecutors instance;

    private final ExecutorService diskIo = Executors.newSingleThreadExecutor();
    private final ExecutorService networkIo = Executors.newFixedThreadPool(3);
    private final Executor mainThread = command ->
            new Handler(Looper.getMainLooper()).post(command);

    private AppExecutors() {
    }

    public static AppExecutors getInstance() {
        if (instance == null) {
            synchronized (AppExecutors.class) {
                if (instance == null) {
                    instance = new AppExecutors();
                }
            }
        }
        return instance;
    }

    public ExecutorService diskIo() {
        return diskIo;
    }

    public ExecutorService networkIo() {
        return networkIo;
    }

    public Executor mainThread() {
        return mainThread;
    }
}
