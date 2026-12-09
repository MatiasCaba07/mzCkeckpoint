package com.mzcheckpoint.cult;

import java.util.Collection;
import java.util.UUID;

/**
 * Pure rules of the Witch Cult (no Minecraft imports; tested by CultSim).
 * Scent level = {@code WitchModel.levelOf(scent)}, 0..4 (the existing system; there is no second scent system).
 */
public final class CultRules {
    private CultRules() {}

    /** Hierarchy, lowest first. The ordinal is the seniority used to pick the acting leader of a group. A future ARCHBISHOP rank would be appended here. */
    public enum Rank { COMMON, ADEPT, LEADER, CHAMPION }

    /** Weapons a follower can carry (all drawn on the model; see weaponOf for who may carry which). The kind is a pure function of rank, sex and the entity's UUID bits, so server and client agree without syncing anything. */
    public enum Weapon { DAGGER, SWORD, GREATSWORD }
    public static Weapon weaponOf(Rank r, boolean female, long bits) {
        if (r == Rank.CHAMPION) return Weapon.GREATSWORD;                  // greatswords: only the muscular six-armed champion
        if (female && Math.floorMod(bits >>> 5, 10L) < 2) return Weapon.SWORD;   // hilted sword: only women, and rarely (about 1 in 5)
        return Weapon.DAGGER;                                              // everyone else, and most women, carry daggers
    }
    /** Rare six-armed champion: chance that a patrol is led by one. */
    public static double championChance(int scent) { return 0.025 + 0.02 * clamp(scent); }

    /** Brain states of a follower. */
    public enum State { IDLE, PATROL, INVESTIGATE, ALERT, HOSTILE, RETURN }

    /** What a site-bound follower does while IDLE. */
    public enum Activity { WANDER, GUARD, WARM, READ, MEET }

    public enum SiteType { CAMP, CELLAR, ARCHIVE, MEETING }

    // ---- detection -----------------------------------------------------------------------------
    private static final int[] BASE_DETECT = {14, 17, 20, 24};    // by rank
    private static final int[] SCENT_BONUS = {0, 1, 3, 6, 9};     // by scent level
    public static final int MAX_DETECT = 30;
    public static final int MIN_DETECT = 8;

    /** How far a follower notices a player (blocks). Sneaking halves it, never below {@link #MIN_DETECT}; hard cap {@link #MAX_DETECT}: no cultist sees half the map. */
    public static int detectRange(Rank r, int scent, boolean sneaking, boolean night) {
        int d = BASE_DETECT[r.ordinal()] + SCENT_BONUS[clamp(scent)];
        if (night) d += 2;
        if (sneaking) d /= 2;
        return Math.max(MIN_DETECT, Math.min(MAX_DETECT, d));
    }
    /** Closer than this the player is attacked at once (no investigating). */
    public static int instantRange(int scent) { return clamp(scent) >= 3 ? 10 : 6; }
    /** Scent 3+: the cult "knows the smell" and skips INVESTIGATE. */
    public static boolean knowsTheSmell(int scent) { return clamp(scent) >= 3; }
    /** Beyond this distance from the player a hostile cultist gives up. */
    public static int loseRange(Rank r) { return 28 + 4 * r.ordinal(); }
    /** Max distance from its home a follower chases (guards of important spots are leashed tighter). */
    public static int leash(Rank r, Activity a) {
        if (a == Activity.GUARD || a == Activity.READ) return 20;
        return 30 + 4 * r.ordinal();
    }
    public static final int ALERT_TICKS = 20, INVESTIGATE_MAX_TICKS = 160, LOST_SIGHT_TICKS = 160, RETURN_MAX_TICKS = 600, GROUP_RADIUS = 24;

    /** Acting leader of a group: highest rank, then lowest UUID. No stored references: a group survives any member dying, despawning or being re-created. */
    public static int leaderIndex(Rank[] ranks, UUID[] ids) {
        int best = -1;
        for (int i = 0; i < ranks.length; i++) {
            if (best < 0 || ranks[i].ordinal() > ranks[best].ordinal()
                || (ranks[i] == ranks[best] && ids[i].compareTo(ids[best]) < 0)) best = i;
        }
        return best;
    }

    // ---- brain (pure transition function) ------------------------------------------------------
    /** Everything the brain looks at, gathered by the entity every 10 ticks. */
    public record Senses(boolean seen, double dist, boolean hurt, boolean groupAlert, int scent, boolean hasTarget, boolean farFromHome,
                         boolean atHome, int ticksInState, int ticksUnseen, Rank rank, Activity act, boolean sneaking, boolean night) {}

    public static State next(State cur, Senses s) {
        int detect = detectRange(s.rank(), s.scent(), s.sneaking(), s.night());
        boolean close = s.seen() && s.dist() <= instantRange(s.scent());
        if (s.hurt()) return State.HOSTILE;
        switch (cur) {
            case IDLE, PATROL -> {
                if (s.groupAlert()) return State.ALERT;
                if (s.seen() && s.dist() <= detect) return close || knowsTheSmell(s.scent()) ? State.ALERT : State.INVESTIGATE;
                return cur;
            }
            case INVESTIGATE -> {
                if (s.groupAlert() || close || (s.seen() && s.dist() <= detect * 0.6)) return State.ALERT;
                if (s.ticksInState() > INVESTIGATE_MAX_TICKS && !s.seen()) return State.RETURN;
                return cur;
            }
            case ALERT -> {
                if (s.ticksInState() < ALERT_TICKS) return cur;
                return s.seen() || s.groupAlert() || s.hasTarget() ? State.HOSTILE : State.RETURN;
            }
            case HOSTILE -> {
                if (s.farFromHome() && !s.seen()) return State.RETURN;
                if (!s.hasTarget() && !s.seen()) return State.RETURN;
                if (s.ticksUnseen() > LOST_SIGHT_TICKS || s.dist() > loseRange(s.rank())) return State.RETURN;
                return cur;
            }
            case RETURN -> {
                if (s.seen() && s.dist() <= detect && (close || knowsTheSmell(s.scent()))) return State.ALERT;
                if (s.atHome() || s.ticksInState() > RETURN_MAX_TICKS) return s.act() == Activity.WANDER ? State.PATROL : State.IDLE;
                return cur;
            }
        }
        return cur;
    }

    // ---- population / events -------------------------------------------------------------------
    /** Max followers alive near one player (128 blocks) before encounters stop spawning more. */
    public static final int CAP_NEAR_PLAYER = 10;
    public static final int CAP_PER_SITE = 7;
    /** Encounters: game ticks. */
    public static final int ENCOUNTER_CHECK_TICKS = 200;
    public static final int ENCOUNTER_COOLDOWN_MIN = 14_000, ENCOUNTER_COOLDOWN_SPREAD = 8_000;
    public static final int SITE_REPOP_TICKS = 36_000;
    public static final int SITE_ACTIVATE_DIST = 52, SITE_BUILD_MIN = 36, SITE_BUILD_MAX = 110;
    public static final int MAX_SITES = 300, SITE_SPACING = 90, CELL = 140;
    public static final int PATROL_MAX_TICKS = 9_600;

    public static double encounterChance(int scent, boolean night) {
        double c = 0.07 + 0.025 * clamp(scent);
        return night ? c * 1.25 : c;
    }
    public enum Encounter { PATROL, TRANSPORT }
    /** @param roll 0..1 */
    public static Encounter pickEncounter(int scent, double roll) {
        double transport = clamp(scent) >= 3 ? 0.15 : 0.30;   // the closer the smell, the more they hunt instead of carry
        return roll < transport ? Encounter.TRANSPORT : Encounter.PATROL;
    }
    /** Group size (1 leader/acting leader + followers). */
    public static int patrolSize(int scent, int roll) { return 3 + (roll & 1) + (clamp(scent) >= 3 ? 1 : 0); }

    // ---- sites ---------------------------------------------------------------------------------
    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
    public static long hash(long seed, int a, int b, int salt) { return mix(seed * 31 + mix(a * 0x9E3779B97F4A7C15L + mix(b * 0xC2B2AE3D27D4EB4FL + salt))); }
    public static double unit(long h) { return (h >>> 11) / (double) (1L << 53); }

    /** Candidate site of a grid cell: type + position, or null when this cell has none. Deterministic from the world seed. */
    public record Candidate(SiteType type, int x, int z) {}
    public static Candidate candidate(long seed, int cellX, int cellZ) {
        if (unit(hash(seed, cellX, cellZ, 1)) > 0.42) return null;
        int margin = 24;
        int x = cellX * CELL + margin + (int) (unit(hash(seed, cellX, cellZ, 2)) * (CELL - 2 * margin));
        int z = cellZ * CELL + margin + (int) (unit(hash(seed, cellX, cellZ, 3)) * (CELL - 2 * margin));
        double t = unit(hash(seed, cellX, cellZ, 4));
        SiteType type = t < 0.42 ? SiteType.CAMP : t < 0.64 ? SiteType.MEETING : t < 0.88 ? SiteType.CELLAR : SiteType.ARCHIVE;
        return new Candidate(type, x, z);
    }
    public static int cellOf(int blockCoord) { return Math.floorDiv(blockCoord, CELL); }

    public static boolean isHideout(SiteType t) { return t == SiteType.CELLAR || t == SiteType.ARCHIVE; }

    /** Biome rules by biome id path (the service passes {@code minecraft:xxx}'s path and the tags it found). */
    public static boolean biomeAllowed(SiteType t, boolean forest, boolean taiga, boolean swamp, boolean darkForest) {
        return switch (t) {
            case CAMP, MEETING -> forest || taiga;
            case CELLAR -> forest || taiga || swamp;
            case ARCHIVE -> darkForest || taiga || swamp;
        };
    }
    public static boolean encounterBiome(boolean forest, boolean taiga) { return forest || taiga; }

    // ---- site population -----------------------------------------------------------------------
    /** Followers of a site: {commons, adepts, leaders, champions}. {@code roll} 0..1 varies the group; champions are rare (about 1 meeting in 7, 1 archive in 5). */
    public static int[] population(SiteType t, double roll) {
        return switch (t) {
            case CAMP -> roll < 0.3 ? new int[] {3, 0, 1, 0} : roll < 0.65 ? new int[] {3, 1, 0, 0} : new int[] {2, 1, 0, 0};
            case MEETING -> roll < 0.15 ? new int[] {3, 1, 1, 1} : new int[] {4, 1, 1, 0};
            case CELLAR -> new int[] {3, 1, 0, 0};
            case ARCHIVE -> roll < 0.2 ? new int[] {1, 2, 1, 1} : new int[] {2, 2, 1, 0};
        };
    }

    // ---- clue wording (gospels) ------------------------------------------------------------------
    private static final String[] DIRS = {"norte", "nordeste", "este", "sudeste", "sur", "sudoeste", "oeste", "noroeste"};
    /** Compass word of the vector (dx east+, dz south+). */
    public static String direction(double dx, double dz) {
        double ang = Math.toDegrees(Math.atan2(dx, -dz));          // 0 = north, 90 = east
        int i = (int) Math.floor(((ang + 360 + 22.5) % 360) / 45.0);
        return DIRS[i % 8];
    }
    public static int roundTo(double v, int step) { return (int) (Math.round(v / step) * step); }
    /** Distance rounding by gospel volume: later volumes are more precise. */
    public static int clueStep(int volume) { return volume <= 1 ? 200 : volume == 2 ? 50 : 20; }

    private static int clamp(int l) { return Math.max(0, Math.min(4, l)); }
    public static int scentLevel(int l) { return clamp(l); }
    public static boolean isLeaderOf(UUID self, Collection<UUID> others) {
        for (UUID o : others) if (o.compareTo(self) < 0) return false;
        return true;
    }
}
