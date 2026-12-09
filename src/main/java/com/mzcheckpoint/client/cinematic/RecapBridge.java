package com.mzcheckpoint.client.cinematic;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.mzcheckpoint.compat.RecapControllerAccessor;
import com.mzcheckpoint.compat.RecapSoundsAccessor;
import com.mzcheckpoint.compat.RecapTimelineAccessor;

import net.minecraft.client.Minecraft;

/**
 * Every call into Respawn Recap and into the mod's own legacy client policy (the compiled-only classes
 * {@code ClientPolicy} / {@code ReplayGuard} that live in resources) goes through here.
 *
 * They are reached by reflection because Respawn Recap is an optional dependency and the legacy classes have
 * no source in this project. Each call is isolated: a failure is logged once and never propagates, so a broken
 * integration can never keep the cinematic (or the game) stuck.
 */
final class RecapBridge {
    private RecapBridge() {}

    private static final String POLICY = "com.mzcheckpoint.client.ClientPolicy";
    private static final String RECAP_CONTROLLER = "net.dialingspoon.respawnrecap.client.RecapController";

    private static Method allowReplay;
    private static Field pendingChime;
    private static Method recapIsActive;
    private static boolean policyBroken, recapActiveBroken;

    /**
     * The legacy decision "does this death get the animation?" (death loop, or a quiet period). It records the
     * death once per death, so calling it here and from ReplayGuard gives the same answer. If the policy cannot
     * be reached the answer is true (animation allowed).
     */
    static boolean allowReplay() {
        if (policyBroken) return true;
        try {
            if (allowReplay == null) {
                allowReplay = Class.forName(POLICY).getDeclaredMethod("allowReplay");
                allowReplay.setAccessible(true);
            }
            return (Boolean) allowReplay.invoke(null);
        } catch (Throwable t) {
            policyBroken = true;
            System.err.println("[ZeroCheckpoint] ClientPolicy.allowReplay no disponible: " + t);
            return true;
        }
    }

    /** The cinematic already played the revive chime: the legacy "chime after the animation" must not repeat it. */
    static void markChimeHandled() {
        try {
            if (pendingChime == null) {
                pendingChime = Class.forName(POLICY).getDeclaredField("pendingChime");
                pendingChime.setAccessible(true);
            }
            pendingChime.setBoolean(null, false);
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] No se pudo marcar el chime como reproducido: " + t);
        }
    }

    static boolean recapActive() {
        if (recapActiveBroken) return false;
        try {
            if (recapIsActive == null) {
                recapIsActive = Class.forName(RECAP_CONTROLLER).getDeclaredMethod("isActive");
                recapIsActive.setAccessible(true);
            }
            return (Boolean) recapIsActive.invoke(null);
        } catch (Throwable t) {
            recapActiveBroken = true;
            return false;
        }
    }

    static void tickSounds(Minecraft mc) {
        try { RecapSoundsAccessor.mzcheckpoint$invokeTick(mc); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] RecapSounds.tick: " + t); }
    }

    static void stopSounds(Minecraft mc) {
        try { RecapSoundsAccessor.mzcheckpoint$invokeStop(mc); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] RecapSounds.stop: " + t); }
    }

    static void stopTimeline() {
        try { RecapTimelineAccessor.mzcheckpoint$invokeStop(); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] RecapTimeline.stop: " + t); }
    }

    /** What Recap's own finishRespawn would have done had the mixin not deferred it. */
    static void stopPlayback(Minecraft mc) {
        try { RecapControllerAccessor.mzcheckpoint$invokeStopPlayback(mc); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] RecapController.stopPlayback: " + t); }
    }
}
