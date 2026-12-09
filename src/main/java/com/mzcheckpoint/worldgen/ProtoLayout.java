package com.mzcheckpoint.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.Arrays;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/** Layout of the prototype, created on first use (always before the first slice is placed) and never moved afterwards. */
final class ProtoLayout {
    private ProtoLayout() {}
    private static Path loadedFrom;
    private static int[] origin;

    /** Called from worldgen threads. A damaged file is an error, never silently recomputed. */
    static synchronized int[] get(ServerLevel level) {
        Path file = level.getServer().getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("rezero_layout.properties");
        if (file.equals(loadedFrom)) return origin;
        try {
            Properties p = new Properties();
            if (Files.isRegularFile(file)) {
                try (var in = Files.newBufferedReader(file)) { p.load(in); }
                origin = new int[] {Integer.parseInt(p.getProperty("petelgeuse.x")), Integer.parseInt(p.getProperty("petelgeuse.y")), Integer.parseInt(p.getProperty("petelgeuse.z"))};
            } else {
                origin = choose(level);
                p.setProperty("version", Integer.toString(ProtoPlan.VERSION));
                p.setProperty("petelgeuse.x", Integer.toString(origin[0]));
                p.setProperty("petelgeuse.y", Integer.toString(origin[1]));
                p.setProperty("petelgeuse.z", Integer.toString(origin[2]));
                Files.createDirectories(file.getParent());
                Path tmp = file.resolveSibling("rezero_layout.tmp");
                try (var out = Files.newBufferedWriter(tmp)) { p.store(out, "ZeroCheckpoint natural layout"); }
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] layout natural ilegible: " + file, e); }
        loadedFrom = file;
        return origin;
    }

    /** {x, y, z}. Heights come from the noise generator itself, so no chunk is loaded and the result depends only on the seed. */
    private static int[] choose(ServerLevel level) {
        var generator = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int[] best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int i = 0; i < ProtoPlan.CANDIDATES && bestScore > 12; i++) {
            int[] c = ProtoPlan.candidate(level.getSeed(), i);
            int[] ground = new int[25];
            for (int n = 0; n < 25; n++)
                ground[n] = generator.getBaseHeight(c[0] + (n % 5) * 35, c[1] + (n / 5) * 31, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
            int score = ProtoPlan.score(ground);
            if (score < bestScore) {
                bestScore = score;
                Arrays.sort(ground);
                best = new int[] {c[0], Math.max(ground[12], ProtoPlan.SEA_LEVEL) - ProtoPlan.GROUND_IN_TEMPLATE, c[1]};
            }
        }
        return best;
    }

    static synchronized void forget() { loadedFrom = null; origin = null; }
}
