package com.mzcheckpoint.fauna;

/**
 * Pure numbers and decisions of the fauna (no Minecraft imports). Time of day is the world's day time (0..23999), used ONLY to decide rhythms (who sleeps,
 * who forages); every cooldown elsewhere counts the entity's own ticks, because Return by Death rewinds the world's time.
 */
public final class FaunaRules {
    private FaunaRules() {}

    // ---- caps and rhythms
    public static final int HUNGER_MAX = 100, HUNGRY = 45, STARVING = 85, HUNGER_STEP_TICKS = 120;
    public static final int POP_RADIUS = 64;                              // live count window for breeding/placement
    public static final int PLAYER_FAUNA_CAP = 36;                        // fauna alive within 96 blocks of one player, all species together
    public static final int SERVICE_PERIOD = 100;                         // ticks between two repopulation checks per player
    public static final int SPAWN_MIN = 28, SPAWN_MAX = 64;               // ring around the player where herds appear (never in sight of the player's face)
    public static final int QUIET_AFTER_JOIN_TICKS = 600;

    public static boolean isNight(long dayTime) { long t = Math.floorMod(dayTime, 24000L); return t >= 13000 && t < 23000; }

    /** Dawn and dusk: the crepuscular species move at these hours. */
    public static boolean isTwilight(long dayTime) { long t = Math.floorMod(dayTime, 24000L); return t >= 22000 || t < 3000 || (t >= 11000 && t < 14500); }

    /** Whether a species is in its active phase. The frog also comes out in any rain. Rain does not wake nocturnal species by day (except the frog). */
    public static boolean awake(Species sp, long dayTime, boolean raining) {
        return switch (sp.active) {
            case DAY -> !isNight(dayTime);
            case NIGHT -> isNight(dayTime) || (sp == Species.GLINT_FROG && raining);
            case DUSK -> isTwilight(dayTime);
        };
    }

    /** Rain sends every species but the frog to cover. */
    public static boolean seeksShelter(Species sp, boolean raining) { return raining && sp != Species.GLINT_FROG; }

    // ---- needs
    public static int hungerAfter(int hunger, int ticks) { return Math.min(HUNGER_MAX, Math.max(0, hunger + ticks / HUNGER_STEP_TICKS)); }
    public static int eat(int hunger, int amount) { return Math.max(0, hunger - amount); }
    public static boolean hungry(int hunger) { return hunger >= HUNGRY; }
    public static boolean starving(int hunger) { return hunger >= STARVING; }

    // ---- fear
    /**
     * Distance at which an unfamiliar player makes the animal flee (SKITTISH, PREDATOR) or earns a warning (TERRITORIAL).
     * @param boldness 0..1, fixed per individual (shy ones flee from farther)
     */
    public static double alertRadius(Species sp, double boldness, int trust, boolean sneaking, boolean sprinting) {
        double r = sp.alertRadius * (1.3 - 0.6 * clamp01(boldness));
        if (sneaking) r *= 0.6;
        if (sprinting) r *= 1.4;
        if (sp.tame != Species.Tame.NONE && sp.trustNeeded > 0) r *= Math.max(0.0, 1.0 - (double) trust / sp.trustNeeded);
        return r;
    }

    /** Territorial species: they only attack when the intruder gets this close after being warned (a fraction of the warning radius). */
    public static double attackRadius(Species sp) { return sp.alertRadius * 0.45; }

    // ---- predator / prey
    /** Species-level hunting: only the fox hunts, and only small prey (the frog is rare and protected). */
    public static boolean hunts(Species hunter, Species prey) {
        return hunter == Species.ASH_FOX && (prey == Species.MOSS_HARE || prey == Species.STRIPED_PARTRIDGE);
    }
    public static boolean fears(Species prey, Species other) { return hunts(other, prey); }

    // ---- domestication
    /** Trust gained by one gift of food (shy individuals take a little longer). */
    public static int trustGain(Species sp, double boldness) {
        int base = switch (sp.tame) { case NONE -> 0; case HABITUATE -> 14; case BOND -> sp == Species.LAND_DRAGON ? 20 : 10; };
        return (int) Math.round(base * (0.7 + 0.6 * clamp01(boldness)));
    }
    public static final int TRUST_COOLDOWN_TICKS = 600;                  // between two gifts that count (stops feeding a whole stack at once)
    public static final int TRUST_HIT_PENALTY = 35;

    /**
     * A bond needs full trust AND the right moment: adult, healthy, the player crouching and calm (no weapon in hand) and no hunting danger nearby.
     * The land dragon is stricter: it must also be daytime and not raining (it does not trust anyone while sheltering).
     */
    public static boolean canBond(Species sp, int trust, boolean adult, double healthFraction, boolean sneaking, boolean armed, boolean dangerNear, boolean calmWeather) {
        if (sp.tame != Species.Tame.BOND || trust < sp.trustNeeded || !adult || sneaking == false || armed || dangerNear) return false;
        if (sp == Species.LAND_DRAGON) return healthFraction >= 0.5 && calmWeather;
        return healthFraction >= 0.3;
    }

    // ---- reproduction
    public static final int BREED_CHECK_TICKS = 400, BREED_COOLDOWN_TICKS = 6000, GROW_TICKS = 12000;

    /** An adult may go into love by itself when it is fed, the area is not full, and it is the right time. */
    public static boolean breedAllowed(Species sp, int hunger, int adultsNear, int cap, boolean awake) {
        return awake && hunger < HUNGRY && adultsNear < Math.max(2, cap);
    }

    // ---- population
    /** Target number of adults of a species within one 64x64 cell, scaled by how well the biome suits it (0..100). */
    public static int cellTarget(Species sp, int fitPercent) { return (int) Math.floor(sp.cellCap * Math.max(0, Math.min(100, fitPercent)) / 100.0 + 0.5); }

    /** Herd size for a roll 0..99. */
    public static int herdSize(Species sp, int roll) { return sp.herdMin + Math.min(sp.herdMax - sp.herdMin, Math.max(0, roll) * (sp.herdMax - sp.herdMin + 1) / 100); }

    /** The rare frog only appears when it is dark AND (raining or a swamp), and then only with a low chance per check. */
    public static boolean rareConditions(Species sp, boolean night, boolean raining, boolean swamp, boolean nearWater) {
        if (sp != Species.GLINT_FROG) return true;
        return night && nearWater && (raining || swamp);
    }
    public static final int RARE_CHANCE_PERCENT = 18;

    // ---- migration
    /** Reasons to leave the current range: too many neighbours, no food found for a long time, or a lot of fear. */
    public static boolean shouldMigrate(int adultsNear, int cap, int foragingFailures, int fear) {
        return adultsNear > cap + 1 || foragingFailures >= 4 || fear >= 6;
    }
    public static final int MIGRATE_MIN = 40, MIGRATE_MAX = 90;

    static double clamp01(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
}
