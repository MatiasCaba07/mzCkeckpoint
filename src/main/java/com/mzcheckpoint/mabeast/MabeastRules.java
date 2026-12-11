package com.mzcheckpoint.mabeast;

import java.util.Collection;
import java.util.UUID;

/** Pure rules of the Mabeasts (no Minecraft imports; tested by MabeastSim). Scent level = {@code WitchModel.levelOf(scent)}, 0..4. */
public final class MabeastRules {
    private MabeastRules() {}

    private static final int[] WOLGARM_DETECT = {14, 22, 30, 40, 50};
    private static final int[] RAT_CURIOSITY = {0, 0, 16, 24, 32};
    public static final int WAGPIG_WARN = 7, WAGPIG_LEASH = 14;
    /** Max natural population of each species within {@link #POP_RADIUS} blocks of a spawn candidate. */
    public static final int POP_WOLGARM = 8, POP_RAT = 10, POP_WAGPIG = 4, POP_RADIUS = 64;

    private static int clamp(int l) { return Math.max(0, Math.min(4, l)); }

    /** How far a Wolgarm notices (and hunts) a player: the more Witch scent, the farther. */
    public static int wolgarmDetect(int scent) { return WOLGARM_DETECT[clamp(scent)]; }
    /** From scent level 3 a Wolgarm follows the player's trail even without seeing them. */
    public static boolean wolgarmTracks(int scent) { return clamp(scent) >= 3; }
    /** Distance at which a Black-Winged Rat is drawn to the player out of curiosity (0 = not curious). It never attacks. */
    public static int ratCuriosity(int scent) { return RAT_CURIOSITY[clamp(scent)]; }
    /** ADAPTATION (not canon): radius within which a Black-Winged Rat that spots a heavily scented player (level >= 3) draws Wolgarms toward them. 0 = no alarm. */
    public static int ratAlarmRadius(int scent) { return clamp(scent) >= 3 ? 32 : 0; }
    /** Deterministic pack leader (lowest UUID): no stored references, so packs survive Return by Death re-creating the mobs. */
    public static boolean isLeader(UUID self, Collection<UUID> others) {
        for (UUID o : others) if (o.compareTo(self) < 0) return false;
        return true;
    }
}
