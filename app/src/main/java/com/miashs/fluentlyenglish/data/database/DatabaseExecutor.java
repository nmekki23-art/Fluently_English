package com.miashs.fluentlyenglish.data.database;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class DatabaseExecutor {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "fluently-database");
        thread.setDaemon(true);
        return thread;
    });

    private DatabaseExecutor() {
    }

    public static ExecutorService get() {
        return EXECUTOR;
    }
}
