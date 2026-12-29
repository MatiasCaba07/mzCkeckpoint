package com.mzcheckpoint.explore;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Where each site was built in THIS world (Overworld only). The anchor is chosen by an administrator at build time ({@code /zeroexplorar construir}) and stored next to the world
 * ({@code mzcheckpoint/exploracion.properties}); it is never part of the mod's data, so no coordinate is invented. One anchor per site; world data, not rewound.
 */
public final class ExploreWorld {
    private ExploreWorld() { }

    public record Anchor(int x, int y, int z) {
        public BlockPos pos() { return new BlockPos(x, y, z); }
        public BlockPos at(SiteDef.Pos p) { return new BlockPos(x + p.x(), y + p.y(), z + p.z()); }
        public BlockPos at(int lx, int ly, int lz) { return new BlockPos(x + lx, y + ly, z + lz); }
    }

    private static final Map<String, Anchor> ANCHORS = new LinkedHashMap<>();
    private static boolean loaded;

    private static Path file(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("exploracion.properties"); }

    public static synchronized void load(MinecraftServer s) {
        ANCHORS.clear(); loaded = true;
        Path f = file(s); if (!Files.isRegularFile(f)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) { p.load(in); } catch (IOException e) { return; }
        for (String k : p.stringPropertyNames()) {
            String[] v = p.getProperty(k).split("\\|");
            try { ANCHORS.put(k, new Anchor(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]))); } catch (RuntimeException e) { /* línea dañada: se ignora */ }
        }
    }

    /** Anchors are keyed by instance id ({@code site} or {@code site#x_z}); this is the site definition they belong to. */
    public static String siteOf(String key) { int h = key.indexOf('#'); return h < 0 ? key : key.substring(0, h); }

    public static synchronized void forget() { ANCHORS.clear(); loaded = false; }
    public static synchronized Anchor anchor(String site) { return ANCHORS.get(site); }
    public static synchronized Map<String, Anchor> all() { return Map.copyOf(ANCHORS); }

    public static synchronized boolean setAnchor(MinecraftServer s, String site, Anchor a) throws IOException {
        if (!loaded) load(s);
        if (ANCHORS.containsKey(site)) return false;
        ANCHORS.put(site, a); save(s); return true;
    }

    public static synchronized boolean removeAnchor(MinecraftServer s, String site) throws IOException {
        if (ANCHORS.remove(site) == null) return false;
        save(s); return true;
    }

    private static void save(MinecraftServer s) throws IOException {
        Path f = file(s); Files.createDirectories(f.getParent());
        Properties p = new Properties();
        ANCHORS.forEach((k, a) -> p.setProperty(k, a.x() + "|" + a.y() + "|" + a.z()));
        try (OutputStream out = Files.newOutputStream(f)) { p.store(out, "Sitios de exploración construidos en este mundo (ZeroCheckpoint)"); }
    }

    /** Sites are only built in the Overworld. */
    public static ServerLevel level(MinecraftServer s) { return s.overworld(); }
}
