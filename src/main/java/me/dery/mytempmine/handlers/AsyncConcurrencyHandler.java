package me.dery.mytempmine.handlers;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class AsyncConcurrencyHandler {

    private final ExecutorService executorService;

    public AsyncConcurrencyHandler() {
        ThreadFactory threadFactory = new ThreadFactory() {
            private final AtomicInteger count = new AtomicInteger(0);

            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r);
                t.setName("MinePlugin-Worker-" + count.getAndIncrement());
                t.setPriority(Thread.NORM_PRIORITY);
                return t;
            }
        };

        this.executorService = new ThreadPoolExecutor(
                2, 8,
                60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                threadFactory
        );
    }

    public ExecutorService getExecutor() {
        return executorService;
    }

    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
        }
    }
}