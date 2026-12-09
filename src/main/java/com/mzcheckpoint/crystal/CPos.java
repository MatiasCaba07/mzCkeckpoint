package com.mzcheckpoint.crystal;

/** Integer block position (pure; the Minecraft layer converts from/to BlockPos). */
public record CPos(int x, int y, int z) implements Comparable<CPos> {
    @Override public int compareTo(CPos o) {
        if (y != o.y) return Integer.compare(y, o.y);
        if (x != o.x) return Integer.compare(x, o.x);
        return Integer.compare(z, o.z);
    }
}
