package com.mzcheckpoint.worldgen;

import java.util.List;
import java.util.function.Function;

/** Pure rule: where surface structures that are not ours must not start, so villages and the like never share ground with a region. */
public final class RegionKeepOut {
    private RegionKeepOut() {}
    /** The margin (blocks around each construction, 128 by default) covers villages started outside that spread inwards. */
    public static boolean blocks(String structureId, int chunkX, int chunkZ, List<RegionData.Group> groups, Function<String, RegionPlanner.Placement> placements) {
        IntegrationConfig config = IntegrationConfig.get();
        if (!config.keepOut() || structureId == null || structureId.startsWith("mzcheckpoint:")) return false;
        int colon = structureId.indexOf(':');
        if (colon > 0 && config.keepOutExceptions().contains(structureId.substring(0, colon))) return false;
        int margin = config.keepOutMargin();
        for (RegionData.Group g : groups) {
            if (g.nether()) continue;
            RegionPlanner.Placement pl = placements.apply(g.name());
            if (pl == null) continue;
            for (RegionData.Structure s : g.structures()) {
                if (!s.touches(pl.x(), pl.z(), chunkX, chunkZ, margin)) continue;
                if (!s.id().equals("augria_roads")) return true;
                // the roads cross a very large box that is mostly empty: protect the stretches that are really built
                for (RegionData.Piece p : s.pieces()) {
                    if (pl.omitted().contains(p.segment())) continue;
                    int x0 = pl.x() + s.rx() + p.x() - margin, z0 = pl.z() + s.rz() + p.z() - margin, cx = chunkX << 4, cz = chunkZ << 4;
                    if (x0 <= cx + 15 && x0 + p.sx() + 2 * margin - 1 >= cx && z0 <= cz + 15 && z0 + p.sz() + 2 * margin - 1 >= cz) return true;
                }
            }
        }
        return false;
    }
}
