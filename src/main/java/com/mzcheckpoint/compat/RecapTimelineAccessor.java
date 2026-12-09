package com.mzcheckpoint.compat;

import java.lang.reflect.Method;

public final class RecapTimelineAccessor {

    private static void invokeStop() {
        try {
            Class<?> target = Class.forName(
                "net.dialingspoon.respawnrecap.client.RecapTimeline"
            );

            Method method = target.getDeclaredMethod("stop");
            method.setAccessible(true);
            method.invoke(null);

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                "No se pudo invocar RecapTimeline.stop", e
            );
        }
    }

    public static void mzcheckpoint$invokeStop() {
        invokeStop();
    }
}
