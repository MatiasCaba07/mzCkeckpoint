package com.mzcheckpoint.valdoria;

import com.mzcheckpoint.worldgen.atlas.LugunicaBiomes;
import com.mzcheckpoint.cave.CaveSite;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RegionData;
import com.mzcheckpoint.worldgen.RegionLayout;
import com.mzcheckpoint.worldgen.priestella.PriestellaSite;
import com.mzcheckpoint.worldgen.priestella.PriestellaSurveyMath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Donde esta Valdoria: el sitio valido mas cercano al centro del mundo, desde 600 bloques. Se elige una vez, solo sobre chunks
 * nunca generados, y se guarda con sus lugares de interes en mzcheckpoint/valdoria.properties. No se mueve nunca.
 */
public final class ValdoriaSite {
    private ValdoriaSite() {}

    /** x, z del pozo de la plaza (multiplos de 16) e y del suelo del pueblo. */
    public record Site(int x, int y, int z) {
        public boolean contains(int wx, int wz, int margin) { return Math.hypot(wx - x, wz - z) <= ValdoriaModel.RADIUS + margin; }
        public BlockPos at(ValdoriaModel.Poi p, int up) { return new BlockPos(x + p.x(), y + up, z + p.z()); }
    }

    private static final int MIN_DIST = 600, MAX_DIST = 4000, STEP = 96;

    private static Path loaded;
    private static volatile Site site;
    private static boolean spawnDone;

    /** null si este mundo no tiene Valdoria. Se llama desde los hilos de generacion. */
    public static synchronized Site get(MinecraftServer server) {
        // el prototipo del templo es la prueba de regresion y no lleva Valdoria
        if (!NaturalWorldgen.regionsActive(server) && NaturalWorldgen.active(server)) return null;
        Path file = file(server);
        if (file.equals(loaded)) return site;
        try {
            if (Files.isRegularFile(file)) {
                Properties p = new Properties();
                try (var in = Files.newBufferedReader(file)) { p.load(in); }
                site = p.getProperty("status", "").equals("placed") ? new Site(Integer.parseInt(p.getProperty("x")),
                    Integer.parseInt(p.getProperty("y")), Integer.parseInt(p.getProperty("z"))) : null;
                spawnDone = Boolean.parseBoolean(p.getProperty("aparicion", "false"));
            } else {
                site = choose(server);
                spawnDone = false;
                save(file);
                System.out.println("[mzcheckpoint] Valdoria " + (site == null ? "sin sitio adecuado" : "en x=" + site.x() + " y=" + site.y() + " z=" + site.z()));
            }
        } catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] valdoria.properties ilegible: " + file, e); }
        loaded = file;
        return site;
    }

    /** El sitio ya leido, sin calcular nada (para las exclusiones). */
    public static Site cached() { return site; }

    public static synchronized boolean spawnDone() { return spawnDone; }

    public static synchronized void markSpawn(MinecraftServer server) {
        spawnDone = true;
        try { save(file(server)); } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public static synchronized void forget() {
        loaded = null;
        site = null;
        spawnDone = false;
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("valdoria.properties");
    }

    private static void save(Path file) throws IOException {
        Properties p = new Properties();
        p.setProperty("status", site == null ? "unplaced" : "placed");
        if (site != null) {
            p.setProperty("x", Integer.toString(site.x()));
            p.setProperty("y", Integer.toString(site.y()));
            p.setProperty("z", Integer.toString(site.z()));
            for (ValdoriaModel.Poi poi : ValdoriaModel.POIS) p.setProperty("lugar." + poi.id(), (site.x() + poi.x()) + " " + (site.z() + poi.z()));
        }
        p.setProperty("aparicion", Boolean.toString(spawnDone));
        Files.createDirectories(file.getParent());
        try (var out = Files.newBufferedWriter(file)) { p.store(out, "ZeroCheckpoint Valdoria"); }
    }

    private static Site choose(MinecraftServer server) throws IOException {
        if (NaturalWorldgen.regionsActive(server)) RegionLayout.ensure(server);
        var atlas = NaturalWorldgen.atlas(server);
        if (atlas != null) {   // sitio fijo, con el terreno ya nivelado por el atlas
            int[] v = atlas.valdoria();
            return new Site(v[0], v[1], v[2]);
        }
        CaveSite.Site cave = CaveSite.get(server);
        ServerLevel level = server.overworld();
        Path regions = server.getWorldPath(LevelResource.ROOT).resolve("region");
        // primero terreno llano; si no hay, se acepta uno mas quebrado (el pueblo se nivela igual)
        for (int relief : new int[] {8, 18})
            for (int dist = MIN_DIST; dist <= MAX_DIST; dist += STEP) {
                int points = Math.max(12, (int) (2 * Math.PI * dist / 160));
                for (int i = 0; i < points; i++) {
                    double a = 2 * Math.PI * i / points + (level.getSeed() & 1023) / 163.0;
                    int x = (int) Math.round(Math.cos(a) * dist / 16) * 16, z = (int) Math.round(Math.sin(a) * dist / 16) * 16;
                    if (overlaps(x, z, cave) || !biomes(level, x, z)) continue;
                    Integer y = ground(level, x, z, relief);
                    if (y == null || PriestellaSite.covers(server, x >> 4, z >> 4)) continue;
                    if (PriestellaSurveyMath.generated(regions, PriestellaSurveyMath.Area.circle(x, z, ValdoriaModel.RADIUS + 16)) == 0)
                        return new Site(x, y, z);
                }
            }
        return null;
    }

    private static boolean overlaps(int x, int z, CaveSite.Site cave) {
        if (cave != null && Math.hypot(cave.x() - x, cave.z() - z) < ValdoriaModel.RADIUS + 300) return true;
        var area = PriestellaSurveyMath.Area.circle(x, z, ValdoriaModel.RADIUS + 96);
        for (RegionData.Group g : RegionLayout.groups()) {
            var p = RegionLayout.placement(g.name());
            if (p != null && !g.nether() && area.touches(p.x(), p.z(), p.x() + g.w() - 1, p.z() + g.d() - 1)) return true;
        }
        return false;
    }

    /** El pueblo en bosque, taiga o pradera y casi nada de oceano alrededor. */
    private static boolean biomes(ServerLevel level, int x, int z) {
        var source = level.getChunkSource();
        int good = 0, ocean = 0;
        for (int i = 0; i < 9; i++) {
            int r = i == 0 ? 0 : 220;
            int px = x + (int) (r * Math.cos(i * Math.PI / 4)), pz = z + (int) (r * Math.sin(i * Math.PI / 4));
            var biome = source.getGenerator().getBiomeSource().getNoiseBiome(px >> 2, 80 >> 2, pz >> 2, source.randomState().sampler());
            boolean green = biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) || LugunicaBiomes.is(biome, Biomes.PLAINS)
                || biome.is(Biomes.SUNFLOWER_PLAINS) || biome.is(Biomes.MEADOW);
            if (i == 0 && !green) return false;
            if (green) good++;
            if (biome.is(BiomeTags.IS_OCEAN)) ocean++;
        }
        return good >= 6 && ocean == 0;
    }

    /** Altura del suelo del pueblo, o null si el terreno no sirve. No genera chunks. */
    private static Integer ground(ServerLevel level, int x, int z, int relief) {
        int[] village = new int[25];
        int n = 0;
        for (int dx = -72; dx <= 72; dx += 36)
            for (int dz = -72; dz <= 72; dz += 36) village[n++] = height(level, x + dx, z + dz);
        int[] sorted = village.clone();
        Arrays.sort(sorted);
        int base = sorted[12];
        if (base < 64 || base > 120 || base - sorted[2] > relief || sorted[22] - base > relief) return null;
        int bad = 0;
        for (int dx = -360; dx <= 360; dx += 120)
            for (int dz = -360; dz <= 360; dz += 120) {
                int h = height(level, x + dx, z + dz);
                if (h < 60 || h > base + 40) bad++;
            }
        return bad <= 6 ? base : null;
    }

    static int height(ServerLevel level, int x, int z) {
        var source = level.getChunkSource();
        return source.getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState()) - 1;
    }
}
