package com.mzcheckpoint.valdoria;

/** Formas de los arboles (sin clases de Minecraft). El tronco nace en (x, y, z), con y = primer bloque sobre el suelo. */
public final class Trees {
    private Trees() {}

    public static final int OAK = 0, BIRCH = 1, SPRUCE = 2, DARK = 3, ELDER = 4, GIANT = 5;

    /** Las hojas solo ocupan huecos; la madera tambien atraviesa hojas y plantas. */
    public interface Sink { void set(int x, int y, int z, String state); }

    public static void grow(Sink out, int x, int y, int z, int kind, int seed) {
        switch (kind) {
            case BIRCH -> round(out, x, y, z, "birch", 6 + seed % 4, 2.6, seed);
            case SPRUCE -> spruce(out, x, y, z, 9 + seed % 6, seed);
            case DARK -> dark(out, x, y, z, 7 + seed % 4, seed);
            case ELDER -> elder(out, x, y, z, seed);
            case GIANT -> giant(out, x, y, z, seed);
            default -> round(out, x, y, z, "oak", 5 + seed % 4, 3.2, seed);
        }
    }

    private static void trunk(Sink out, int x, int y, int z, String wood, int height) {
        for (int i = -3; i < height; i++) out.set(x, y + i, z, wood + "_log");
    }

    private static void blob(Sink out, int x, int y, int z, double r, double h, String wood, int seed) {
        String leaves = wood + "_leaves[persistent=true]";
        for (int dx = (int) -r - 1; dx <= r + 1; dx++)
            for (int dy = (int) -h - 1; dy <= h + 1; dy++)
                for (int dz = (int) -r - 1; dz <= r + 1; dz++) {
                    double d = (dx * dx + dz * dz) / (r * r) + dy * dy / (h * h);
                    if (d <= 1 && (d < 0.7 || ValdoriaModel.hash(x + dx, z + dz, seed + dy) % 4 != 0)) out.set(x + dx, y + dy, z + dz, leaves);
                }
    }

    private static void round(Sink out, int x, int y, int z, String wood, int height, double r, int seed) {
        trunk(out, x, y, z, wood, height);
        blob(out, x, y + height, z, r, 2.6, wood, seed);
    }

    private static void spruce(Sink out, int x, int y, int z, int height, int seed) {
        trunk(out, x, y, z, "spruce", height);
        for (int i = 3; i <= height + 1; i++) {
            int r = i > height ? 0 : Math.max(1, (height - i) / 3 + (i % 2));
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    if (dx * dx + dz * dz <= r * r + 1) out.set(x + dx, y + i, z + dz, "spruce_leaves[persistent=true]");
        }
    }

    private static void dark(Sink out, int x, int y, int z, int height, int seed) {
        for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) trunk(out, x + dx, y, z + dz, "dark_oak", height);
        blob(out, x, y + height, z, 4.6, 2.5, "dark_oak", seed);
        out.set(x - 1, y, z, "dark_oak_wood");
        out.set(x + 1, y, z - 1, "dark_oak_wood");
    }

    /** Roble viejo: tronco grueso en la base y copa doble. */
    private static void elder(Sink out, int x, int y, int z, int seed) {
        trunk(out, x, y, z, "oak", 10);
        for (int[] s : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            out.set(x + s[0], y, z + s[1], "oak_wood");
            out.set(x + s[0], y - 1, z + s[1], "oak_wood");
            out.set(x + s[0], y + 1, z + s[1], "oak_wood");
        }
        blob(out, x + 1, y + 10, z, 4.5, 3, "oak", seed);
        blob(out, x - 2, y + 8, z + 1, 3, 2, "oak", seed + 9);
    }

    /** Arbol excepcional: 30 a 40 bloques, tronco grueso con raices, ramas y copa en racimos. */
    private static void giant(Sink out, int x, int y, int z, int seed) {
        int height = 30 + seed % 11;
        String wood = seed % 3 == 0 ? "spruce" : seed % 3 == 1 ? "oak" : "dark_oak";
        for (int i = -4; i < height; i++) {
            double r = i < 3 ? 3.0 - i * 0.25 : i < height - 8 ? 2.2 : 1.4;
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++)
                    if (dx * dx + dz * dz <= r * r) out.set(x + dx, y + i, z + dz, wood + "_wood");
        }
        for (int k = 0; k < 6; k++) {   // raices
            double a = k * Math.PI / 3 + (seed % 10) / 10.0;
            for (int i = 2; i <= 6; i++)
                for (int down = 0; down <= 2; down++)
                    out.set(x + (int) Math.round(Math.cos(a) * i), y + Math.max(-1, 3 - i) - down, z + (int) Math.round(Math.sin(a) * i), wood + "_wood");
        }
        for (int k = 0; k < 5; k++) {   // ramas
            double a = k * 2 * Math.PI / 5 + (seed % 7);
            int from = height - 12 + k * 2;
            for (int i = 1; i <= 6; i++) out.set(x + (int) Math.round(Math.cos(a) * i), y + from + i / 2, z + (int) Math.round(Math.sin(a) * i), wood + "_wood");
            blob(out, x + (int) Math.round(Math.cos(a) * 6), y + from + 4, z + (int) Math.round(Math.sin(a) * 6), 5, 2.6, wood, seed + k);
        }
        blob(out, x, y + height + 1, z, 7, 4, wood, seed + 20);
    }
}
