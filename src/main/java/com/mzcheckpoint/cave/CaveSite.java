package com.mzcheckpoint.cave;

import com.mzcheckpoint.cult.CultService;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RegionData;
import com.mzcheckpoint.worldgen.RegionLayout;
import com.mzcheckpoint.worldgen.priestella.PriestellaSite;
import com.mzcheckpoint.worldgen.priestella.PriestellaSurveyMath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Donde esta la cueva en cada mundo de regiones: en un bosque a 200-600 bloques del territorio de Mathers. Se elige una vez
 * (semilla y terreno), solo sobre chunks nunca generados, y se guarda en mzcheckpoint/cueva_petelgeuse.properties.
 * Si no hay sitio adecuado queda registrado y no se genera nada.
 */
public final class CaveSite {
    private CaveSite() {}

    /** x, z de la boca, y del suelo de la entrada y cuartos de vuelta (0-3). */
    public record Site(int x, int y, int z, int turn, boolean wide) {
        public int worldX(int lx, int lz) { return x + switch (turn) { case 0 -> lx; case 1 -> -lz; case 2 -> -lx; default -> lz; }; }
        public int worldZ(int lx, int lz) { return z + switch (turn) { case 0 -> lz; case 1 -> lx; case 2 -> -lz; default -> -lx; }; }
        public int localX(int wx, int wz) { return switch (turn) { case 0 -> wx - x; case 1 -> wz - z; case 2 -> x - wx; default -> z - wz; }; }
        public int localZ(int wx, int wz) { return switch (turn) { case 0 -> wz - z; case 1 -> x - wx; case 2 -> z - wz; default -> wx - x; }; }
        public boolean contains(int wx, int wz) {
            int lx = localX(wx, wz), lz = localZ(wx, wz);
            return lx >= (wide ? CaveModel.WIDE_MIN_X : CaveModel.MIN_X) && lx <= (wide ? CaveModel.WIDE_MAX_X : CaveModel.MAX_X) && lz >= CaveModel.MIN_Z && lz <= CaveModel.MAX_Z;
        }
        public BlockPos at(int lx, int up, int lz) { return new BlockPos(worldX(lx, lz), y + up, worldZ(lx, lz)); }
    }

    private static final String GROUP = "mathers_group";
    private static final int CANDIDATES = 700;

    private static Path loaded;
    private static volatile Site site;
    private static boolean populated;

    /** null si este mundo no tiene cueva. Se llama desde los hilos de generacion. */
    public static synchronized Site get(MinecraftServer server) {
        if (!NaturalWorldgen.regionsActive(server)) return null;
        Path file = file(server);
        if (file.equals(loaded)) return site;
        try {
            if (Files.isRegularFile(file)) {
                Properties p = new Properties();
                try (var in = Files.newBufferedReader(file)) { p.load(in); }
                site = p.getProperty("status", "").equals("placed") ? new Site(Integer.parseInt(p.getProperty("x")), Integer.parseInt(p.getProperty("y")),
                    Integer.parseInt(p.getProperty("z")), Integer.parseInt(p.getProperty("turn")),
                    p.getProperty("version", "1").equals("2")) : null;   // las cuevas ya guardadas no cambian
                populated = Boolean.parseBoolean(p.getProperty("populated", "false"));
            } else {
                site = choose(server);
                populated = false;
                save(file);
                System.out.println("[mzcheckpoint] cueva de Petelgeuse " + (site == null ? "sin sitio adecuado" : "en x=" + site.x() + " y=" + site.y() + " z=" + site.z()));
            }
        } catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] cueva_petelgeuse.properties ilegible: " + file, e); }
        loaded = file;
        return site;
    }

    /** El sitio ya leido, sin calcular nada (para las exclusiones del Culto). */
    public static Site cached() { return site; }

    public static synchronized boolean populated() { return populated; }

    public static synchronized void markPopulated(MinecraftServer server) {
        populated = true;
        try { save(file(server)); } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public static synchronized void forget() {
        loaded = null;
        site = null;
        populated = false;
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("cueva_petelgeuse.properties");
    }

    private static void save(Path file) throws IOException {
        Properties p = new Properties();
        p.setProperty("status", site == null ? "unplaced" : "placed");
        if (site != null) {
            p.setProperty("x", Integer.toString(site.x()));
            p.setProperty("y", Integer.toString(site.y()));
            p.setProperty("z", Integer.toString(site.z()));
            p.setProperty("turn", Integer.toString(site.turn()));
            p.setProperty("version", site.wide() ? "2" : "1");
        }
        p.setProperty("populated", Boolean.toString(populated));
        Files.createDirectories(file.getParent());
        try (var out = Files.newBufferedWriter(file)) { p.store(out, "ZeroCheckpoint cueva de Petelgeuse"); }
    }

    private static Site choose(MinecraftServer server) throws IOException {
        RegionLayout.ensure(server);
        var mathers = RegionLayout.placement(GROUP);
        RegionData.Group group = RegionLayout.groups().stream().filter(g -> g.name().equals(GROUP)).findFirst().orElse(null);
        if (mathers == null || group == null) return null;
        ServerLevel level = server.overworld();
        Path regions = server.getWorldPath(LevelResource.ROOT).resolve("region");
        Random random = new Random(level.getSeed() ^ 0x43756576614CL);
        for (int i = 0; i < CANDIDATES; i++) {
            // un punto en el anillo que rodea la huella de Mathers
            int gap = 200 + random.nextInt(401), side = random.nextInt(4);
            int x = side == 0 ? mathers.x() - gap : side == 1 ? mathers.x() + group.w() + gap : mathers.x() + random.nextInt(group.w() + 1);
            int z = side == 2 ? mathers.z() - gap : side == 3 ? mathers.z() + group.d() + gap : mathers.z() + random.nextInt(group.d() + 1);
            if (!forest(level, x, z)) continue;
            int y = height(level, x, z);
            if (y < 68 || y > 150) continue;   // terreno alto y lejos del agua
            Site s = new Site(x, y, z, random.nextInt(4), true);
            if (fits(server, level, regions, s)) return s;
        }
        return null;
    }

    private static boolean fits(MinecraftServer server, ServerLevel level, Path regions, Site s) throws IOException {
        // entrada bastante pareja
        for (int lx = -8; lx <= 8; lx += 8)
            for (int lz = -12; lz <= 8; lz += 10)
                if (Math.abs(height(level, s.worldX(lx, lz), s.worldZ(lx, lz)) - s.y()) > 4) return false;
        int lo = CaveModel.WIDE_MIN_X, hi = CaveModel.WIDE_MAX_X;
        int x0 = Math.min(s.worldX(lo, CaveModel.MIN_Z), s.worldX(hi, CaveModel.MAX_Z));
        int x1 = Math.max(s.worldX(lo, CaveModel.MIN_Z), s.worldX(hi, CaveModel.MAX_Z));
        int z0 = Math.min(s.worldZ(lo, CaveModel.MIN_Z), s.worldZ(hi, CaveModel.MAX_Z));
        int z1 = Math.max(s.worldZ(lo, CaveModel.MIN_Z), s.worldZ(hi, CaveModel.MAX_Z));
        // techo de roca sobre las salas altas de la ampliacion
        for (CaveModel.Room r : CaveExpansion.ROOMS)
            if (height(level, s.worldX((int) r.x(), (int) r.z()), s.worldZ((int) r.x(), (int) r.z())) < s.y() + r.floor() + r.height() + 6) return false;
        // roca por encima de todo lo que queda bajo tierra
        for (int lx = -4; lx <= 100; lx += 13)
            for (int lz = 20; lz <= 230; lz += 15)
                if (height(level, s.worldX(lx, lz), s.worldZ(lx, lz)) < s.y() - 12) return false;
        var area = PriestellaSurveyMath.Area.rect(x0, z0, x1, z1).grow(64);
        for (RegionData.Group g : RegionLayout.groups()) {
            var p = RegionLayout.placement(g.name());
            if (p != null && !g.nether() && area.touches(p.x(), p.z(), p.x() + g.w() - 1, p.z() + g.d() - 1)) return false;
        }
        for (int x : new int[] {x0, (x0 + x1) / 2, x1})
            for (int z : new int[] {z0, (z0 + z1) / 2, z1})
                if (CultService.isExcluded(new BlockPos(x, s.y(), z)) || PriestellaSite.covers(server, x >> 4, z >> 4)) return false;
        return PriestellaSurveyMath.generated(regions, PriestellaSurveyMath.Area.rect(x0, z0, x1, z1)) == 0;
    }

    private static boolean forest(ServerLevel level, int x, int z) {
        var source = level.getChunkSource();
        var biome = source.getGenerator().getBiomeSource().getNoiseBiome(x >> 2, 80 >> 2, z >> 2, source.randomState().sampler());
        return biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA);
    }

    private static int height(ServerLevel level, int x, int z) {
        var source = level.getChunkSource();
        return source.getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState()) - 1;
    }
}
