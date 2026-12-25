package com.mzcheckpoint.worldgen;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Keep-out around the regions: other structures blocked inside and near them, ours never, omitted road stretches free. */
public final class RegionKeepOutSim {
    static int checks;
    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        var town = new RegionData.Structure("town", "f", 0, 0, 0, 160, 50, 160, 0, List.of());
        var roads = new RegionData.Structure("augria_roads", "f", 0, 0, 0, 2000, 10, 2000, 0,
            List.of(new RegionData.Piece("a", 0, 0, 0, 48, 10, 48), new RegionData.Piece("b", 960, 0, 960, 48, 10, 48)));
        var groups = List.of(new RegionData.Group("g", "overworld", 160, 160, List.of(town)),
            new RegionData.Group("r", "overworld", 2000, 2000, List.of(roads)),
            new RegionData.Group("n", "nether_roof", 160, 160, List.of(town)));
        var placed = Map.of("g", new RegionPlanner.Placement("g", 3200, 3200, Map.of(), Set.of(), 0),
            "r", new RegionPlanner.Placement("r", 8000, 8000, Map.of(), Set.of("t5_5"), 0),
            "n", new RegionPlanner.Placement("n", -3200, -3200, Map.of(), Set.of(), 0));
        check(RegionKeepOut.blocks("towns_and_towers:village", 205, 205, groups, placed::get), "inside");
        check(RegionKeepOut.blocks("minecraft:village_plains", 193, 205, groups, placed::get), "inside the margin");
        check(!RegionKeepOut.blocks("ctov:village", 190, 205, groups, placed::get), "beyond the margin");
        check(!RegionKeepOut.blocks("mzcheckpoint:anything", 205, 205, groups, placed::get), "our own structures");
        check(!RegionKeepOut.blocks("ctov:village", -198, -198, groups, placed::get), "nether roof groups do not block the overworld");
        check(RegionKeepOut.blocks("ctov:village", 500, 500, groups, placed::get), "road piece");
        check(!RegionKeepOut.blocks("ctov:village", 560, 500, groups, placed::get), "empty part of the roads box (960,960 stretch omitted)");
        check(!RegionKeepOut.blocks("ctov:village", 561, 561, groups, placed::get), "omitted stretch");
        check(!RegionKeepOut.blocks("ctov:village", 205, 205, groups, name -> null), "nothing placed");
        System.out.println("RegionKeepOutSim: " + checks + " comprobaciones OK");
    }
}
