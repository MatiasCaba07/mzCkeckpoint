package com.mzcheckpoint.leviathan;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * What one attack DOES (server only). Its timing and odds are the pure {@link com.mzcheckpoint.leviathan.fight.AttackDef}; the director owns the stage machine
 * (APPROACH -> TELEGRAPH -> EXECUTE -> CONSEQUENCE -> RECOVERY) and calls the matching method each tick, with {@code age} = ticks since that stage began (1-based).
 * An attack steers the whale only through {@code d.s} and hurts players only through the director's damage helpers (from the real body zones).
 */
interface AttackLogic {
    /** Where the approach ends: the whale flies to (player - dir * dist) at this height above the player. */
    double approachDist();
    double approachHeight();
    /** Anticipation: recognisable warning (sound, lane/ring on the ground, pose). The aim is frozen by the director for the last 15 ticks. */
    void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len);
    /** First tick of EXECUTE (age 1). */
    default void begin(EncounterDirector d, ServerLevel sl) { }
    /** The strike. @return true when it is over. */
    boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age);
    /** Aftermath (only when the definition gives it ticks). */
    default void consequence(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) { }
    /** Slow, exposed exit: by default it climbs away (the counter-attack window). */
    default void recovery(EncounterDirector d, ServerPlayer p) { d.climbAway(p); }
    /** True while the body skims the ground on purpose (no terrain bump aborts the hit). */
    default boolean ghost() { return false; }
}
