package com.mzcheckpoint.worldgen.priestella;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RegionData;
import com.mzcheckpoint.worldgen.RegionLayout;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Random;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Donde esta el centro de Priestella en cada mundo. En el preset propio, en 0,0. En RezeroMap (regiones), lejos del origen:
 * se elige una vez segun la semilla y el terreno, sin pisar regiones ni chunks ya generados, y se guarda en mzcheckpoint/priestella.properties.
 * La clase PriestellaTerrain y compania trabajan siempre con coordenadas relativas a este centro.
 */
public final class PriestellaSite {
    private PriestellaSite() {}

    public record Origin(int x, int z) {}

    /** Distancia del centro a 0,0 en RezeroMap: las regiones se ubican entre 1500 y 10000. */
    private static final int MIN_DIST = 13_000, MAX_DIST = 18_000, CANDIDATES = 96, SEPARATION = 256;
    /** Radio que ocupa la ciudad con su lago y la rampa. */
    private static final int RADIUS = PriestellaPlan.LAKE_RADIUS + PriestellaTerrain.REACH;

    private static Path loaded;
    private static Origin origin;

    /** null si este mundo no lleva Priestella. Se llama desde los hilos de generacion. */
    public static synchronized Origin origin(MinecraftServer server) {
        if (server.overworld().getChunkSource().getGenerator().getBiomeSource() instanceof PriestellaBiomeSource) return new Origin(0, 0);
        if (!NaturalWorldgen.regionsActive(server)) return null;
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("priestella.properties");
        if (file.equals(loaded)) return origin;
        try {
            Properties p = new Properties();
            if (Files.isRegularFile(file)) {
                try (var in = Files.newBufferedReader(file)) { p.load(in); }
                origin = p.getProperty("status", "").equals("placed")
                    ? new Origin(Integer.parseInt(p.getProperty("x")), Integer.parseInt(p.getProperty("z"))) : null;
            } else {
                origin = choose(server);
                p.setProperty("status", origin == null ? "unplaced" : "placed");
                if (origin != null) {
                    p.setProperty("x", Integer.toString(origin.x()));
                    p.setProperty("z", Integer.toString(origin.z()));
                }
                Files.createDirectories(file.getParent());
                try (var out = Files.newBufferedWriter(file)) { p.store(out, "ZeroCheckpoint Priestella"); }
                System.out.println("[mzcheckpoint] Priestella " + (origin == null ? "sin sitio libre" : "en x=" + origin.x() + " z=" + origin.z()));
            }
        } catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] priestella.properties ilegible: " + file, e); }
        loaded = file;
        return origin;
    }

    /** El candidato con el terreno mas parejo y cerca del nivel del lago. */
    private static Origin choose(MinecraftServer server) throws IOException {
        var atlas = NaturalWorldgen.atlas(server);
        if (atlas != null) {
            int[] c = atlas.priestella();
            return new Origin(c[0], c[1]);
        }
        RegionLayout.ensure(server);
        ServerLevel level = server.overworld();
        Path regions = server.getWorldPath(LevelResource.ROOT).resolve("region");
        Random random = new Random(level.getSeed() ^ 0x5072696573746CL);
        Origin best = null;
        double bestScore = Double.MAX_VALUE;
        for (int i = 0; i < CANDIDATES; i++) {
            double angle = random.nextDouble() * Math.PI * 2, dist = MIN_DIST + random.nextDouble() * (MAX_DIST - MIN_DIST);
            // multiplo de 16: la ciudad queda alineada con los chunks
            Origin o = new Origin((int) Math.round(Math.cos(angle) * dist / 16) * 16, (int) Math.round(Math.sin(angle) * dist / 16) * 16);
            if (overlaps(o) || PriestellaSurveyMath.generated(regions, PriestellaSurveyMath.Area.circle(o.x(), o.z(), RADIUS)) > 0) continue;
            double score = score(level, o);
            if (score < bestScore) {
                bestScore = score;
                best = o;
            }
        }
        return best;
    }

    private static boolean overlaps(Origin o) {
        var area = PriestellaSurveyMath.Area.circle(o.x(), o.z(), RADIUS + SEPARATION);
        for (RegionData.Group g : RegionLayout.groups()) {
            var p = RegionLayout.placement(g.name());
            if (p != null && !g.nether() && area.touches(p.x(), p.z(), p.x() + g.w() - 1, p.z() + g.d() - 1)) return true;
        }
        return false;
    }

    /** Desvio medio del terreno respecto de la cota 62, sin generar chunks. Menor es mejor. */
    private static double score(ServerLevel level, Origin o) {
        var source = level.getChunkSource();
        double sum = 0;
        int n = 0;
        for (int radius : new int[] {0, 400, 850, 1200, 1500})
            for (int k = 0; k < (radius == 0 ? 1 : 12); k++) {
                int x = o.x() + (int) (radius * Math.cos(k * Math.PI / 6)), z = o.z() + (int) (radius * Math.sin(k * Math.PI / 6));
                int h = source.getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState()) - 1;
                sum += h < 55 ? (55 - h) * 1.5 + 10 : Math.abs(h - 64);   // el oceano cuesta mas
                n++;
            }
        return sum / n;
    }

    /** Si la ciudad ocupa este chunk (para que no arranquen aldeas u otras estructuras). */
    public static boolean covers(MinecraftServer server, int chunkX, int chunkZ) {
        Origin o = origin(server);
        return o != null && Math.hypot((chunkX << 4) + 8 - o.x(), (chunkZ << 4) + 8 - o.z()) < RADIUS + 96;
    }

    /** /rezero priestella: donde esta la ciudad. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("priestella").executes(ctx -> {
            Origin o = origin(ctx.getSource().getServer());
            String text = o == null ? "Este mundo no tiene Priestella."
                : "Priestella: centro en x=" + o.x() + " z=" + o.z() + ". Para ir: /tp @s " + (o.x() + 3) + " 120 " + (o.z() + 40);
            ctx.getSource().sendSuccess(() -> Component.literal(text), false);
            return o == null ? 0 : 1;
        });
    }
}
