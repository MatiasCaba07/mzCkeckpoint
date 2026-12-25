package com.mzcheckpoint.worldgen;

import java.util.List;
import java.util.function.Function;

/** Pure rule: where surface structures that are not ours must not start, so villages and the like never share ground with a region. */
public final class RegionKeepOut {
    private RegionKeepOut() {}
    /** Blocks around each construction: a village started outside it can still spread this far. */
    public static final int MARGIN = 128;

    public static boolean blocks(String structureId, int chunkX, int chunkZ, List<RegionData.Group> groups, Function<String, RegionPlanner.Placement> placements) {
        if (structureId == null || structureId.startsWith("mzcheckpoint:")) return false;
        for (RegionData.Group g : groups) {
            if (g.nether()) continue;
            RegionPlanner.Placement pl = placements.apply(g.name());
            if (pl == null) continue;
            for (RegionData.Structure s : g.structures()) {
                if (!s.touches(pl.x(), pl.z(), chunkX, chunkZ, MARGIN)) continue;
                if (!s.id().equals("augria_roads")) return true;
                // the roads cross a very large box that is mostly empty: protect the stretches that are really built
                for (RegionData.Piece p : s.pieces()) {
                    if (pl.omitted().contains(p.segment())) continue;
                    int x0 = pl.x() + s.rx() + p.x() - MARGIN, z0 = pl.z() + s.rz() + p.z() - MARGIN, cx = chunkX << 4, cz = chunkZ << 4;
                    if (x0 <= cx + 15 && x0 + p.sx() + 2 * MARGIN - 1 >= cx && z0 <= cz + 15 && z0 + p.sz() + 2 * MARGIN - 1 >= cz) return true;
                }
            }
        }
        return false;
    }
}
