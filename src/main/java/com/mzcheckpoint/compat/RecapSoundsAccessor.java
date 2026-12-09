package com.mzcheckpoint.compat;

import net.minecraft.client.Minecraft;
import java.lang.reflect.Method;

public final class RecapSoundsAccessor {

    private static void invoke(String name, Minecraft client) {
        try {
            Class<?> target = Class.forName(
                "net.dialingspoon.respawnrecap.client.RecapSounds"
            );

            Method method = target.getDeclaredMethod(name, Minecraft.class);
            method.setAccessible(true);
            method.invoke(null, client);

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                "No se pudo invocar RecapSounds." + name, e
            );
        }
    }

    public static void mzcheckpoint$invokeStop(Minecraft client) {
        invoke("stop", client);
    }

    public static void mzcheckpoint$invokeTick(Minecraft client) {
        invoke("tick", client);
    }
}
