package com.mzcheckpoint.worldgen;

import java.util.Random;

/** Pure maths of the natural-generation prototype (Petelgeuse temple). No Minecraft classes: tested by tools/proto_test. */
public final class ProtoPlan {
    private ProtoPlan() {}
    public static final int VERSION = 1;
    /** Top solid block of the flat preset (1 bedrock + 123 stone + 3 dirt + 1 grass from y=-64). */
    public static final int SURFACE_Y = 63;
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

    /** Chunk-aligned origin {x, z}, 1500 to 6000 blocks from 0,0, fixed by the seed. */
    public static int[] origin(long seed) {
        Random r = new Random(seed ^ 0x5245_5A45_524FL);
        double angle = r.nextDouble() * Math.PI * 2, radius = 1600 + r.nextDouble() * 4300;
        return new int[] {((int) Math.round(Math.cos(angle) * radius) >> 4) << 4, ((int) Math.round(Math.sin(angle) * radius) >> 4) << 4};
    }
}
