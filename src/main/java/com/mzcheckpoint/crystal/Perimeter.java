package com.mzcheckpoint.crystal;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * One identified perimeter: an axis-aligned rectangle (x0,z0)-(x1,z1) given by its corner crystals, the level it was built for and the crystals that belong to it.
 * An inactive record ("ghost") keeps its remaining crystals so the player can repair it by placing the missing one.
 */
public final class Perimeter {
    public final UUID id;
    public final int x0, z0, x1, z1;
    int segs;
    boolean active;
    final Set<CPos> members = new LinkedHashSet<>();

    Perimeter(UUID id, int x0, int z0, int x1, int z1, int segs) { this.id = id; this.x0 = x0; this.z0 = z0; this.x1 = x1; this.z1 = z1; this.segs = segs; }

    public int segs() { return segs; }
    public int level() { return CrystalRules.levelOf(segs); }
    public boolean active() { return active; }
    public Set<CPos> members() { return java.util.Collections.unmodifiableSet(members); }
    public int expectedCrystals() { return CrystalRules.crystalsOf(segs); }
    public int width() { return x1 - x0; }
    public int depth() { return z1 - z0; }
    /** Effective protected area computed from the real crystal positions (distance between corner crystals). */
    public long area() { return (long) width() * depth(); }
    /** Block columns covered: the closed rectangle including the border line. */
    public boolean contains(int bx, int bz) { return bx >= x0 && bx <= x1 && bz >= z0 && bz <= z1; }
    boolean onBoundary(int bx, int bz) {
        return ((bz == z0 || bz == z1) && bx >= x0 && bx <= x1) || ((bx == x0 || bx == x1) && bz >= z0 && bz <= z1);
    }
    String rectKey() { return x0 + "," + z0 + "," + x1 + "," + z1; }
}
