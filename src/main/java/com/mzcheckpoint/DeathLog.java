
package com.mzcheckpoint;

import java.util.ArrayDeque;

public final class DeathLog {

    public static final long QUIET_MS = 300000L;
    public static final int LOOP_DEATHS = 10;
    public static final long LOOP_WINDOW_MS = 180000L;

    private final ArrayDeque<Long> times = new ArrayDeque<>();
    private long lastDeath = Long.MIN_VALUE / 2;

    public DeathLog() {
    }

    public Result record(long now) {
        long diff = now - lastDeath;
        lastDeath = now;

        // Eliminar muertes que quedaron fuera de los 3 minutos.
        while (!times.isEmpty()
                && now - times.peekFirst() > LOOP_WINDOW_MS) {
            times.pollFirst();
        }

        times.addLast(now);

        boolean loop = times.size() >= LOOP_DEATHS;

        if (loop) {
            times.clear();
        }

        return new Result(
            loop,
            diff >= QUIET_MS
        );
    }

    public void clear() {
        times.clear();
        lastDeath = Long.MIN_VALUE / 2;
    }

    public static record Result(
        boolean loop,
        boolean quiet
    ) {
    }
}
