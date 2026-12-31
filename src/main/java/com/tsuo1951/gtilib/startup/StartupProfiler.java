package com.tsuo1951.gtilib.startup;

import org.apache.logging.log4j.Logger;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** One sample per phase, including time waiting for asynchronous work and reload barriers. */
public enum StartupProfiler {

    BOOTSTRAP,
    FORGE_BEGIN,
    REGISTER_EVENTS,
    CLIENT_RESOURCES,
    FORGE_SETUP,
    MODEL_RELOAD,
    MODEL_JSON,
    BLOCKSTATE_JSON,
    MODEL_BAKE,
    FORGE_FINISH,
    FREEZE_REGISTRIES;

    private static final long ORIGIN = System.nanoTime();
    private static volatile boolean active = Boolean.parseBoolean(System.getProperty("gtilib.profile", "true"));

    private long start = -1;
    private long end = -1;
    private boolean watching;
    private boolean failed;

    public static boolean isActive() {
        return active;
    }

    public synchronized void begin() {
        if (active && start < 0) start = System.nanoTime() - ORIGIN;
    }

    public synchronized void end() {
        if (active && start >= 0 && end < 0) end = System.nanoTime() - ORIGIN;
    }

    // Observe completion without replacing the game's future or waiting on a reload thread.
    public void watch(CompletableFuture<?> future) {
        synchronized (this) {
            if (!active || start < 0 || watching || future == null) return;
            watching = true;
        }
        future.whenComplete((ignored, error) -> complete(error != null));
    }

    private synchronized void complete(boolean failure) {
        failed = failure;
        end();
    }

    public static synchronized void finish(Logger logger, String milestone, long now) {
        if (!active) return;
        active = false;
        logger.info("[GTI startup] {} at +{} ms from first probe. Phases overlap, do not add durations.",
                milestone, millis(now - ORIGIN));
        for (StartupProfiler phase : values()) phase.report(logger);
    }

    private synchronized void report(Logger logger) {
        if (start < 0) {
            logger.info("[GTI startup] {} unavailable", name());
        } else if (end < 0) {
            logger.info("[GTI startup] {} started at +{} ms, no completion recorded", name(), millis(start));
        } else {
            logger.info("[GTI startup] {} {} ms (+{} to +{} ms){}", name(), millis(end - start),
                    millis(start), millis(end), failed ? " FAILED" : "");
        }
    }

    private static long millis(long nanos) {
        return TimeUnit.NANOSECONDS.toMillis(nanos);
    }
}
