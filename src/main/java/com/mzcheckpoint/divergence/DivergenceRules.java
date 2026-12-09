package com.mzcheckpoint.divergence;

import java.util.List;

import com.mzcheckpoint.memory.MemoryBook.DecisionKind;

/**
 * Divergence points: moments where what the player DOES decides how the cycle goes, and where doing something
 * different from the previous cycle changes the outcome. Pure data and rules (no Minecraft classes).
 *
 *   villager_gift  right-click a villager with food (kind) or a weapon (threat)
 *   wild_animal    kill a passive animal (hunt) or feed one (nurture)
 *   death_echo     walk up to the place where the previous cycle ended (face) or die without ever going near it (avoid)
 */
public final class DivergenceRules {
    private DivergenceRules() {}

    public static final String VILLAGER = "villager_gift", ANIMAL = "wild_animal", ECHO = "death_echo";
    public static final String KIND = "kind", THREAT = "threat", HUNT = "hunt", NURTURE = "nurture", FACE = "face", AVOID = "avoid";

    public static final double ECHO_MIN_DISTANCE = 20.0;   // the death place must be at least this far from where the cycle began
    public static final double ECHO_REACH = 6.0;
    public static final long AVOID_MIN_LIFE_MS = 60_000L;  // dying sooner than this is not "avoiding" anything

    public record Option(String id, String label) {}
    public record Point(String id, String label, List<Option> options) {}

    /** What an outcome does. All fields are bounded by the table below. */
    public record Outcome(int heroTicks, int scentDelta, int glowTicks, String message) {
        static final Outcome NONE = new Outcome(0, 0, 0, "");
    }

    private static final List<Point> POINTS = List.of(
        new Point(VILLAGER, "Los aldeanos", List.of(new Option(KIND, "Fuiste amable"), new Option(THREAT, "Los amenazaste"))),
        new Point(ANIMAL, "Los animales", List.of(new Option(HUNT, "Cazaste"), new Option(NURTURE, "Alimentaste"))),
        new Point(ECHO, "Eco de tu muerte", List.of(new Option(FACE, "Volviste al lugar"), new Option(AVOID, "Lo evitaste"))));

    public static List<Point> all() { return POINTS; }

    public static Point point(String id) {
        for (Point p : POINTS) if (p.id().equals(id)) return p;
        return null;
    }

    public static Option option(String pointId, String optionId) {
        Point p = point(pointId);
        if (p == null) return null;
        for (Option o : p.options()) if (o.id().equals(optionId)) return o;
        return null;
    }

    /** Same choice as last time (or the first time) gives the base outcome; a different choice gives the alternative one. */
    public static Outcome outcome(String point, String option, DecisionKind kind) {
        boolean ch = kind == DecisionKind.CHANGED;
        return switch (point + ":" + option) {
            case VILLAGER + ":" + KIND -> ch
                ? new Outcome(7200, -20, 0, "Esta vez fuiste amable. Algo en ellos se afloja.")
                : new Outcome(3600, 0, 0, "Los aldeanos te recuerdan con calidez.");
            case VILLAGER + ":" + THREAT -> ch
                ? new Outcome(0, 25, 0, "Esta vez los amenazaste. Ya no te miran igual.")
                : new Outcome(0, 15, 0, "Retroceden asustados.");
            case ANIMAL + ":" + HUNT -> ch
                ? new Outcome(0, 35, 0, "Esta vez cazaste. El aire huele a sangre.")
                : new Outcome(0, 25, 0, "El aire huele a sangre.");
            case ANIMAL + ":" + NURTURE -> ch
                ? new Outcome(0, -40, 0, "Esta vez los cuidaste. Algo pesado se aleja de ti.")
                : new Outcome(0, -25, 0, "Los animales confian en ti.");
            case ECHO + ":" + FACE -> ch
                ? new Outcome(0, 0, 400, "Esta vez no huiste. Ves lo que te esperaba.")
                : new Outcome(0, 0, 200, "Recuerdas este lugar. Algo se mueve en las sombras.");
            default -> Outcome.NONE;
        };
    }

    /** The echo exists only if the previous death was in this dimension and far enough from where this cycle began. */
    public static boolean echoArmed(String curDim, int startX, int startZ, String deathDim, int deathX, int deathZ) {
        if (curDim == null || !curDim.equals(deathDim)) return false;
        double dx = deathX - startX, dz = deathZ - startZ;
        return Math.sqrt(dx * dx + dz * dz) >= ECHO_MIN_DISTANCE;
    }

    public static boolean echoReached(double px, double py, double pz, int ex, int ey, int ez) {
        double dx = px - (ex + 0.5), dz = pz - (ez + 0.5);
        return Math.sqrt(dx * dx + dz * dz) <= ECHO_REACH && Math.abs(py - ey) <= 10.0;
    }
}
