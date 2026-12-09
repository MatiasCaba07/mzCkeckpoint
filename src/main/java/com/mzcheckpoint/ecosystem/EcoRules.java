package com.mzcheckpoint.ecosystem;

/**
 * Pure numbers of the ecosystem's natural events: probabilities, cooldowns, caps. Everything is checked about once per second per player and per nearby site, so
 * "chance" is the probability PER CHECK and a cooldown always gates it first. {@code scent} is {@code WitchModel.levelOf(...)} 0..4 (the existing Witch scent; there
 * is no second scent system). Times are server ticks (20 = 1 s), never wall-clock or world time, because Return by Death rewinds the world's time.
 */
public final class EcoRules {
    private EcoRules() {}

    public static final int CHECK_TICKS = 20;
    /** Sites are built/handled within this many blocks of a player; events only inside the ranges below. */
    public static final int BUILD_REGIONS = 2, EVENT_RANGE = 72;
    /** Quiet period after a new cycle begins (Return by Death), after the server starts, and between two events for one player. */
    public static final long QUIET_AFTER_CYCLE_TICKS = 600L, QUIET_AFTER_START_TICKS = 1200L, PLAYER_GAP_TICKS = 300L;

    // ---- caps (live entities counted every time, so nothing multiplies after a rewind re-creates mobs)
    public static final int DEN_POP = 4, DEN_POP_RADIUS = 40, NEST_POP = 4, NEST_POP_RADIUS = 32, GROUND_POP = 1, GROUND_POP_RADIUS = 24;

    // ---- Wolgarm den
    /** Cave: old dens (rev 0) are rebuilt as caves when a player comes within build range; wolves spawn inside the main chamber (radius 3 around the centre, always hollow). */
    public static final boolean UPGRADE_OLD_DENS = true;
    public static final int CAVE_SPAWN_RADIUS = 3;
    public static final int DEN_SPAWN_MIN = 24, DEN_SPAWN_MAX = 56, DEN_PACK_MAX_MOVERS = 5, DEN_ROAM = 32, DEN_CUE_MIN = 28, DEN_CUE_MAX = 70;
    public static final long DEN_SPAWN_COOLDOWN = 12000L, DEN_MOVE_COOLDOWN = 2400L, DEN_CUE_COOLDOWN = 2400L;
    private static final double[] DEN_SPAWN = {0.04, 0.05, 0.07, 0.09, 0.11};
    private static final double[] DEN_CUE = {0.03, 0.04, 0.06, 0.09, 0.12};
    public static final double DEN_MOVE = 0.30;

    // ---- rat nest
    public static final int NEST_SPAWN_MAX = 56, NEST_CUE_MIN = 20, NEST_CUE_MAX = 60, NEST_FLY_RADIUS = 20, NEST_PLAYER_CLEAR = 12;
    public static final long NEST_SPAWN_COOLDOWN = 9000L, NEST_FLY_COOLDOWN = 600L, NEST_CUE_COOLDOWN = 1800L;
    public static final double NEST_SPAWN = 0.05, NEST_FLY = 0.6;
    private static final double[] NEST_CUE = {0.04, 0.05, 0.07, 0.10, 0.13};

    // ---- Wagpig ground
    public static final int GROUND_WARN_RADIUS = 16, GROUND_CHARGE_RADIUS = 8, GROUND_SPAWN_MAX = 48, GROUND_SPAWN_MIN = 20;
    public static final long GROUND_WARN_COOLDOWN = 1200L, GROUND_CHARGE_WINDOW = 120L, GROUND_SPAWN_COOLDOWN = 18000L;
    public static final double GROUND_SPAWN = 0.04;

    private static int c(int s) { return Math.max(0, Math.min(4, s)); }
    public static double denSpawnChance(int scent) { return DEN_SPAWN[c(scent)]; }
    public static double denCueChance(int scent) { return DEN_CUE[c(scent)]; }
    public static double nestCueChance(int scent) { return NEST_CUE[c(scent)]; }

    /** Higher scent lets the cue be heard from a little farther (a player who smells strongly is noticed, and notices, from farther). */
    public static int cueRange(int base, int scent) { return base + c(scent) * 4; }
    /** From scent 3 a moving pack heads toward the edge of its territory on the player's side instead of a random spot. */
    public static boolean packDrawnToPlayer(int scent) { return c(scent) >= 3; }

    /** Nothing happens in the first moments of a cycle, right after the server starts, or too soon after another event for this player. */
    public static boolean quiet(long now, long cycleStartTick, long startTick, long lastEventTick) {
        return now - startTick < QUIET_AFTER_START_TICKS || now - cycleStartTick < QUIET_AFTER_CYCLE_TICKS || now - lastEventTick < PLAYER_GAP_TICKS;
    }

    /** Spawn counts: a pack of 2-3 Wolgarm / flock of 2-3 rats, never beyond the cap. */
    public static int toSpawn(int wanted, int existing, int cap) { return Math.max(0, Math.min(wanted, cap - existing)); }
}
