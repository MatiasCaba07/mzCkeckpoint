package com.mzcheckpoint.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Layout of the prototype, created on first use (always before the first slice is placed) and never moved afterwards. */
final class ProtoLayout {
    private ProtoLayout() {}
    private static Path loadedFrom;
    private static int[] origin;

    /** Called from worldgen threads. A damaged file is an error, never silently recomputed. */
    static synchronized int[] get(MinecraftServer server, long seed) {
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("rezero_layout.properties");
        if (file.equals(loadedFrom)) return origin;
        try {
            Properties p = new Properties();
            if (Files.isRegularFile(file)) {
                try (var in = Files.newBufferedReader(file)) { p.load(in); }
                origin = new int[] {Integer.parseInt(p.getProperty("petelgeuse.x")), Integer.parseInt(p.getProperty("petelgeuse.z"))};
            } else {
                origin = ProtoPlan.origin(seed);
                p.setProperty("version", Integer.toString(ProtoPlan.VERSION));
                p.setProperty("petelgeuse.x", Integer.toString(origin[0]));
                p.setProperty("petelgeuse.z", Integer.toString(origin[1]));
                Files.createDirectories(file.getParent());
                Path tmp = file.resolveSibling("rezero_layout.tmp");
                try (var out = Files.newBufferedWriter(tmp)) { p.store(out, "ZeroCheckpoint natural layout"); }
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] layout natural ilegible: " + file, e); }
        loadedFrom = file;
        return origin;
    }

    static synchronized void forget() { loadedFrom = null; origin = null; }
}
