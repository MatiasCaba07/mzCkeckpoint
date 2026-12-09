package com.mzcheckpoint.compat;

import net.minecraft.client.Minecraft;
import java.lang.reflect.Method;

public final class RecapControllerAccessor {

    private static void invoke(String name, Class<?>... parameterTypes) {
        try {
            Class<?> target = Class.forName(
                "net.dialingspoon.respawnrecap.client.RecapController"
            );

            Method method = target.getDeclaredMethod(name, parameterTypes);
            method.setAccessible(true);
            method.invoke(null, parameterTypes.length == 0
                ? new Object[0]
                : new Object[] { Minecraft.getInstance() });

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                "No se pudo invocar RecapController." + name, e
            );
        }
    }

    public static void mzcheckpoint$invokeStopPlayback(Minecraft client) {
        try {
            Class<?> target = Class.forName(
                "net.dialingspoon.respawnrecap.client.RecapController"
            );
            Method method = target.getDeclaredMethod("stopPlayback", Minecraft.class);
            method.setAccessible(true);
            method.invoke(null, client);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                "No se pudo invocar RecapController.stopPlayback", e
            );
        }
    }

    public static void mzcheckpoint$invokeResetSkipInput() {
        invoke("resetSkipInput");
    }

    public static void mzcheckpoint$startRespawnBlink() {
        try {
            Class<?> target = Class.forName(
                "net.dialingspoon.respawnrecap.client.RecapController"
            );

            java.lang.reflect.Field field =
                target.getDeclaredField("respawnBlinkStartMillis");

            field.setAccessible(true);
            field.setLong(null, (System.nanoTime() / 1_000_000L));

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                "No se pudo iniciar el parpadeo original", e
            );
        }
    }
}
