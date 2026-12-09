package com.mzcheckpoint.leviathan;

import com.mzcheckpoint.lifaus.LifausService;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Environmental cleanup after the White Whale is defeated (spec 17). Idempotent and run once per server session (the "defeated" fact itself is persisted by
 * FinaleState step DONE in whale_finale.txt and re-applied at server start and on join). Touches ONLY what the encounter created: its rain (restored from the
 * persisted pre-encounter weather, see LeviathanIntro.restoreWeather) and its special mist (LifausService.encounterOver). Other weather / mist systems are untouched.
 */
public final class WhaleAftermath {
    private WhaleAftermath() {}
    private static boolean applied;

    public static boolean applied() { return applied; }

    /** Runs the cleanup once. force = also when already applied (used by /zerowhale reset to re-arm, never needed otherwise). */
    public static void run(MinecraftServer s) {
        if (applied || s == null) return;
        applied = true;
        LifausService.setEncounterOver(true);
        try { LeviathanClones.clear(); LeviathanRide.clearAll(); } catch (Throwable ignored) { }
        ServerLevel ow = s.overworld();
        LeviathanIntro.restoreWeather(ow);            // rain of the encounter off (no-op when the weather was not ours)
        LifausService.resetFogNow(null);              // every online participant gets fog 0 immediately
    }

    /** A player (re)joins after the victory: stale fog is cleared for them. */
    public static void onJoin(ServerPlayer p) { if (LifausService.encounterOver()) LifausService.resetFogNow(p); }

    /** /zerowhale reset: the encounter may happen again. */
    public static void rearm() { applied = false; LifausService.setEncounterOver(false); }

    public static void serverStopped() { applied = false; }
}
