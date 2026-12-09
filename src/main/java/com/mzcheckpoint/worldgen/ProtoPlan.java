package com.mzcheckpoint.worldgen;

import java.util.Random;

/** Pure maths of the natural-generation prototype (Petelgeuse temple). No Minecraft classes: tested by tools/proto_test. */
public final class ProtoPlan {
    private ProtoPlan() {}
    public static final int VERSION = 2;
    /** Most common ground height inside the exported temple (tools/worldgen_plan/analisis.json, suelo_moda). */
    public static final int GROUND_IN_TEMPLATE = 7;

    /** name, offsetX, offsetY, offsetZ, sizeX, sizeZ (ESTRUCTURAS_MANIFEST.json). */
    public record Piece(String name, int x, int y, int z, int sx, int sz) {
        public boolean touches(int originX, int originZ, int chunkX, int chunkZ) {
            int x0 = originX + x, z0 = originZ + z, cx = chunkX << 4, cz = chunkZ << 4;
            return x0 <= cx + 15 && x0 + sx - 1 >= cx && z0 <= cz + 15 && z0 + sz - 1 >= cz;
        }
    }

    public static final Piece[] PIECES = {
        new Piece("p00_00", 0, 0, 0, 48, 48), new Piece("p00_01", 0, 1, 48, 48, 48), new Piece("p00_02", 0, 15, 96, 48, 30),
        new Piece("p01_00", 48, 0, 0, 48, 48), new Piece("p01_01", 48, 4, 48, 48, 48), new Piece("p01_02", 48, 3, 96, 48, 30),
        new Piece("p02_00", 96, 1, 0, 48, 48), new Piece("p02_01", 96, 4, 48, 48, 48), new Piece("p02_02", 96, 0, 96, 48, 30)};

    public static final int WIDTH = 144, DEPTH = 126, SKIRT = 48;

    /** Ground height of a column outside the temple: smooth ramp from the edge of the export (d=0) to the natural ground (d=SKIRT). */
    public static int slope(int edge, int natural, double d) {
        double t = Math.max(0, Math.min(1, d / SKIRT));
        t = t * t * (3 - 2 * t);
        return (int) Math.round(edge + (natural - edge) * t);
    }

    public static final int CANDIDATES = 24;
    public static final int SEA_LEVEL = 63;

    /** Candidate i: chunk-aligned {x, z}, 1500 to 6000 blocks from 0,0, fixed by the seed. */
    public static int[] candidate(long seed, int i) {
        Random r = new Random((seed ^ 0x5245_5A45_524FL) + i * 0x9E37_79B9_7F4AL);
        double angle = r.nextDouble() * Math.PI * 2, radius = 1600 + r.nextDouble() * 4300;
        return new int[] {((int) Math.round(Math.cos(angle) * radius) >> 4) << 4, ((int) Math.round(Math.sin(angle) * radius) >> 4) << 4};
    }

    /** Lower is better: each sample under the sea weighs far more than relief. Takes the ground heights of the footprint. */
    public static int score(int[] ground) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, wet = 0;
        for (int g : ground) { min = Math.min(min, g); max = Math.max(max, g); if (g < SEA_LEVEL - 1) wet++; }
        return wet * 1000 + (max - min);
    }
}
