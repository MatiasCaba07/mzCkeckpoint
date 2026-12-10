package com.mzcheckpoint.worldgen;

import java.util.ArrayList;
import java.util.List;

/** Region definitions parsed from data/mzcheckpoint/regions/regions.tsv (no Minecraft classes). Positions are relative to the group anchor. */
public final class RegionData {
    private RegionData() {}
    public record Piece(String name, int x, int y, int z, int sx, int sy, int sz) {
        /** Road stretch this piece belongs to: a fixed 192x192 tile of the original layout. */
        public String segment() { return "t" + x / 192 + "_" + z / 192; }
        public boolean touches(int ox, int oz, int chunkX, int chunkZ) {
            int x0 = ox + x, z0 = oz + z, cx = chunkX << 4, cz = chunkZ << 4;
            return x0 <= cx + 15 && x0 + sx - 1 >= cx && z0 <= cz + 15 && z0 + sz - 1 >= cz;
        }
    }
    public record Structure(String id, String folder, int rx, int ry, int rz, int sx, int sy, int sz, int ground, List<Piece> pieces) {
        public boolean touches(int ox, int oz, int chunkX, int chunkZ, int margin) {
            int x0 = ox + rx - margin, z0 = oz + rz - margin, cx = chunkX << 4, cz = chunkZ << 4;
            return x0 <= cx + 15 && x0 + sx + 2 * margin - 1 >= cx && z0 <= cz + 15 && z0 + sz + 2 * margin - 1 >= cz;
        }
    }
    public record Group(String name, String dimension, int w, int d, List<Structure> structures) {
        public boolean nether() { return dimension.equals("nether_roof"); }
    }

    public static List<Group> parse(List<String> lines) {
        List<Group> groups = new ArrayList<>();
        String name = null, dim = null; int w = 0, d = 0; List<Structure> ss = null;
        Structure cur = null; List<Piece> ps = null;
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            switch (f[0]) {
                case "G" -> {
                    if (name != null) groups.add(new Group(name, dim, w, d, ss));
                    name = f[1]; dim = f[2]; w = Integer.parseInt(f[3]); d = Integer.parseInt(f[4]); ss = new ArrayList<>();
                }
                case "S" -> {
                    ps = new ArrayList<>();
                    cur = new Structure(f[1], f[2], i(f, 3), i(f, 4), i(f, 5), i(f, 6), i(f, 7), i(f, 8), f.length > 9 ? i(f, 9) : 0, ps);
                    ss.add(cur);
                }
                case "P" -> ps.add(new Piece(f[1], i(f, 2), i(f, 3), i(f, 4), i(f, 5), i(f, 6), i(f, 7)));
                default -> throw new IllegalArgumentException("regions.tsv: " + line);
            }
        }
        if (name != null) groups.add(new Group(name, dim, w, d, ss));
        return groups;
    }
    private static int i(String[] f, int k) { return Integer.parseInt(f[k]); }
}
