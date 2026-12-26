package com.mzcheckpoint.worldgen.priestella;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** P7, parte sin Minecraft: que hay dentro de una huella. Solo lee. */
public final class PriestellaSurveyMath {
    private PriestellaSurveyMath() {}

    /** Margen alrededor de la huella (diseno, seccion 11). */
    public static final int MARGIN = 256;
    /** Radio de la ciudad con su lago. */
    public static final int CITY_RADIUS = 1500;

    /** Rectangulo de bloques, bordes incluidos, o circulo si radius > 0 (en ese caso x0, z0 es el centro). */
    public record Area(int x0, int z0, int x1, int z1, int radius) {
        public static Area circle(int x, int z, int radius) { return new Area(x, z, x, z, radius); }
        public static Area rect(int x0, int z0, int x1, int z1) { return new Area(x0, z0, x1, z1, 0); }

        public Area grow(int m) { return radius > 0 ? circle(x0, z0, radius + m) : rect(x0 - m, z0 - m, x1 + m, z1 + m); }

        /** Si toca el rectangulo dado. */
        public boolean touches(int ax, int az, int bx, int bz) {
            if (radius == 0) return ax <= x1 && bx >= x0 && az <= z1 && bz >= z0;
            double dx = Math.max(0, Math.max(ax - x0, x0 - bx)), dz = Math.max(0, Math.max(az - z0, z0 - bz));
            return dx * dx + dz * dz <= (double) radius * radius;
        }

        public boolean chunk(int cx, int cz) { return touches(cx << 4, cz << 4, (cx << 4) + 15, (cz << 4) + 15); }

        public int minX() { return radius > 0 ? x0 - radius : x0; }
        public int maxX() { return radius > 0 ? x0 + radius : x1; }
        public int minZ() { return radius > 0 ? z0 - radius : z0; }
        public int maxZ() { return radius > 0 ? z0 + radius : z1; }
    }

    private static final Pattern REGION = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

    /**
     * Chunks de la huella que ya existen en disco, segun la tabla de 4096 bytes de cada archivo .mca (no se cargan chunks).
     * Un chunk a medio generar tambien cuenta.
     */
    public static int generated(Path regionDir, Area area) throws IOException {
        if (!Files.isDirectory(regionDir)) return 0;
        int count = 0;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(regionDir, "r.*.mca")) {
            for (Path file : files) {
                Matcher m = REGION.matcher(file.getFileName().toString());
                if (!m.matches()) continue;
                int rx = Integer.parseInt(m.group(1)), rz = Integer.parseInt(m.group(2));
                if (!area.touches(rx << 9, rz << 9, (rx << 9) + 511, (rz << 9) + 511)) continue;
                byte[] header = new byte[4096];
                try (RandomAccessFile in = new RandomAccessFile(file.toFile(), "r")) {
                    if (in.length() < header.length) continue;
                    in.readFully(header);
                }
                ByteBuffer table = ByteBuffer.wrap(header);
                for (int i = 0; i < 1024; i++)
                    if (table.getInt(i * 4) != 0 && area.chunk((rx << 5) + (i & 31), (rz << 5) + (i >> 5))) count++;
            }
        }
        return count;
    }
}
