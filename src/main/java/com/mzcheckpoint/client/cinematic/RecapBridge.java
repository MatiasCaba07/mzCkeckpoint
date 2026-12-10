package com.mzcheckpoint.client.cinematic;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.mzcheckpoint.compat.RecapControllerAccessor;
import com.mzcheckpoint.compat.RecapSoundsAccessor;

import net.minecraft.client.Minecraft;

/**
 * Every call into Respawn Recap (an optional mod) goes through here, by reflection. A failure is logged and never
 * propagates, so a broken integration can never keep the cinematic or the game stuck.
 */
final class RecapBridge {
    private RecapBridge() {}

    private static Field state;
    private static Method finishReplay;
    private static boolean missing;

    /** If Recap is replaying the death, end it (same reflective call the old ReplayGuard used). */
    static void endReplay(Minecraft mc) {
        if (missing) return;
        try {
            if (state == null) {
                Class<?> c = Class.forName("net.dialingspoon.respawnrecap.client.RecapController");
                for (Method m : c.getDeclaredMethods()) if (m.getName().equals("finishReplay") && m.getParameterCount() == 1) finishReplay = m;
                if (finishReplay == null) throw new NoSuchMethodException("finishReplay");
                finishReplay.setAccessible(true);
                state = c.getDeclaredField("state");
                state.setAccessible(true);
            }
            if (state.get(null) instanceof Enum<?> e && e.name().equals("DEATH_REPLAY")) finishReplay.invoke(null, mc);
        } catch (ClassNotFoundException e) {
            missing = true;                                         // Recap not installed
        } catch (Throwable t) {
            missing = true;
            System.err.println("[ZeroCheckpoint] no se pudo cerrar la repeticion de Recap: " + t);
        }
    }

    static void stopSounds(Minecraft mc) {
        try { RecapSoundsAccessor.mzcheckpoint$invokeStop(mc); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] RecapSounds.stop: " + t); }
    }

    static void stopPlayback(Minecraft mc) {
        try { RecapControllerAccessor.mzcheckpoint$invokeStopPlayback(mc); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] RecapController.stopPlayback: " + t); }
    }
}
