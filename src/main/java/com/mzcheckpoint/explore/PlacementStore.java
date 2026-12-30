package com.mzcheckpoint.explore;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Persistent state of every site instance of THIS world ({@code <mundo>/mzcheckpoint/exploracion_colocacion.properties}). The location is chosen once and stored: a restart,
 * or loading chunks from another direction, never changes it. States: RESERVED (place chosen, nothing built), BUILT, BLOCKED (cancelled for a stated reason, never retried).
 * {@code discovered}: some player already entered the site (shared by everybody). {@code exact}: the position is final (predefined or reserved by an admin), no search around it.
 * Instance id: the site id (unique sites) or {@code site#x_z} (repeatable ones).
 */
public final class PlacementStore {
    private PlacementStore() { }

    public enum State { RESERVED, BUILT, BLOCKED }

    public record Inst(State state, int x, int y, int z, boolean discovered, boolean exact, String reason) {
        public Inst with(State s, int nx, int ny, int nz, String why) { return new Inst(s, nx, ny, nz, discovered, exact, why); }
        public Inst discover() { return new Inst(state, x, y, z, true, exact, reason); }
    }

    private static final Map<String, Inst> INSTANCES = new LinkedHashMap<>();
    private static boolean loaded;

    private static Path file(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("exploracion_colocacion.properties"); }

    public static synchronized void load(MinecraftServer s) {
        INSTANCES.clear(); loaded = true;
        Path f = file(s); if (!Files.isRegularFile(f)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) { p.load(in); } catch (IOException e) { return; }
        for (String k : p.stringPropertyNames()) {
            if (k.endsWith(".motivo")) continue;
            String[] v = p.getProperty(k).split("\\|");
            try { INSTANCES.put(k, new Inst(State.valueOf(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]), v[4].equals("1"), v[5].equals("1"), p.getProperty(k + ".motivo", ""))); }
            catch (RuntimeException e) { /* línea dañada: se ignora */ }
        }
    }

    public static synchronized void forget() { INSTANCES.clear(); loaded = false; }
    public static synchronized Inst get(String id) { return INSTANCES.get(id); }
    public static synchronized Map<String, Inst> all() { return Map.copyOf(INSTANCES); }

    /** Adds a new instance only if the id is free. */
    public static synchronized boolean add(MinecraftServer s, String id, Inst i) {
        if (!loaded) load(s);
        if (INSTANCES.containsKey(id)) return false;
        INSTANCES.put(id, i); save(s); return true;
    }

    public static synchronized void put(MinecraftServer s, String id, Inst i) { INSTANCES.put(id, i); save(s); }
    public static synchronized void remove(MinecraftServer s, String id) { if (INSTANCES.remove(id) != null) save(s); }

    private static void save(MinecraftServer s) {
        try {
            Path f = file(s); Files.createDirectories(f.getParent());
            Properties p = new Properties();
            INSTANCES.forEach((k, i) -> {
                p.setProperty(k, i.state() + "|" + i.x() + "|" + i.y() + "|" + i.z() + "|" + (i.discovered() ? "1" : "0") + "|" + (i.exact() ? "1" : "0"));
                if (i.reason() != null && !i.reason().isEmpty()) p.setProperty(k + ".motivo", i.reason());
            });
            try (OutputStream out = Files.newOutputStream(f)) { p.store(out, "Instancias de sitios de exploración (ZeroCheckpoint)"); }
        } catch (IOException e) { System.out.println("[mzcheckpoint] exploración: no se pudo guardar la colocación: " + e); }
    }
}
