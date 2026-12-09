package com.mzcheckpoint.ecosystem;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Protected zones: places where the ecosystem must neither build sites nor run events. Pure (no Minecraft classes).
 * Today the only zone is the Sanctuary (registered by {@link EcosystemService}). The village-protection gems are NOT implemented and NOT invented here:
 * when they exist, whoever implements them only has to call {@link #register(Zone)} with a zone that answers "is this column protected?" and both
 * site generation and every event will respect it; nothing else in the ecosystem needs to change.
 */
public final class EcoProtection {
    private EcoProtection() {}

    /** @param margin extra blocks around the point that must also be free of the zone (the footprint of what is about to be built). */
    @FunctionalInterface
    public interface Zone { boolean contains(String dimension, int x, int z, int margin); }

    private static final List<Zone> ZONES = new CopyOnWriteArrayList<>();

    public static void register(Zone z) { if (z != null && !ZONES.contains(z)) ZONES.add(z); }
    public static void unregister(Zone z) { ZONES.remove(z); }
    public static int count() { return ZONES.size(); }

    public static boolean isProtected(String dimension, int x, int z, int margin) {
        for (Zone zone : ZONES) {
            try { if (zone.contains(dimension, x, z, Math.max(0, margin))) return true; }
            catch (RuntimeException e) { return true; }   // a zone that fails to answer protects (safe side)
        }
        return false;
    }

    /** A circular zone in one dimension. */
    public static Zone circle(String dimension, int cx, int cz, int radius) {
        return (dim, x, z, margin) -> dim.equals(dimension) && Math.hypot(x - cx, z - cz) <= radius + margin;
    }
}
