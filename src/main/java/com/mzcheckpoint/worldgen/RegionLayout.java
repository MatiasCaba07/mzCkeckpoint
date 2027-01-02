package com.mzcheckpoint.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/** Persistent layout of all RezeroMap regions: chosen once from the seed and the real terrain, saved in mzcheckpoint/rezero_regions.properties, never moved. */
public final class RegionLayout {
    private RegionLayout() {}
    public static final int VERSION = 1;
    private static Path loadedFrom;
    private static List<RegionData.Group> groups;
    private static final Map<String, RegionPlanner.Placement> placed = new HashMap<>();
    private static final Set<String> unplaced = new HashSet<>(), generated = new HashSet<>();
    /** Why a group has no site (persisted) and how many manual retries it had (the next retry searches a wider ring with new candidates). */
    private static final Map<String, String> reasons = new HashMap<>();
    private static final Map<String, Integer> retries = new HashMap<>();
    /** Groups whose first slice was written with RegionBlending on: only those (and groups not generated yet) are blended, so older regions are never altered. */
    private static final Set<String> blended = new HashSet<>();
    /** Same rule for the hills continued by MountainSlope. */
    private static final Set<String> sloped = new HashSet<>();
    private static Path file;

    public static synchronized List<RegionData.Group> groups() {
        if (groups == null) {
            try (var in = RegionLayout.class.getResourceAsStream("/data/mzcheckpoint/regions/regions.tsv")) {
                groups = RegionData.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
        return groups;
    }

    /** Called from worldgen threads and from commands. A damaged file is an error, never silently recomputed. */
    public static synchronized void ensure(MinecraftServer server) {
        Path f = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("rezero_regions.properties");
        if (f.equals(loadedFrom)) return;
        placed.clear(); unplaced.clear(); generated.clear(); reasons.clear(); retries.clear(); blended.clear(); sloped.clear();
        file = f;
        try {
            Properties p = new Properties();
            if (Files.isRegularFile(f)) {
                try (var in = Files.newBufferedReader(f)) { p.load(in); }
                for (RegionData.Group g : groups()) {
                    String st = p.getProperty(g.name() + ".status", "unplaced");
                    if (st.equals("placed")) {
                        Map<String, Integer> ys = new HashMap<>();
                        for (RegionData.Structure s : g.structures()) ys.put(s.id(), Integer.parseInt(p.getProperty(g.name() + ".y." + s.id())));
                        placed.put(g.name(), new RegionPlanner.Placement(g.name(), Integer.parseInt(p.getProperty(g.name() + ".x")), Integer.parseInt(p.getProperty(g.name() + ".z")), ys,
                            new HashSet<>(Arrays.asList(p.getProperty(g.name() + ".omitted", "").split(","))), 0));
                    } else {
                        unplaced.add(g.name());
                        reasons.put(g.name(), p.getProperty(g.name() + ".reason", "sin informacion (layout guardado antes de registrar el motivo)"));
                        retries.put(g.name(), Integer.parseInt(p.getProperty(g.name() + ".retries", "0")));
                    }
                    if (Boolean.parseBoolean(p.getProperty(g.name() + ".generated", "false"))) generated.add(g.name());
                    if (Boolean.parseBoolean(p.getProperty(g.name() + ".blend", "false"))) blended.add(g.name());
                    if (Boolean.parseBoolean(p.getProperty(g.name() + ".slope", "false"))) sloped.add(g.name());
                }
                // una expansion del atlas puede dar sitio a un grupo que antes no lo tenia; los ya ubicados no se mueven
                var atlas = NaturalWorldgen.atlas(server);
                if (atlas != null) {
                    boolean added = false;
                    for (RegionData.Group g : groups()) {
                        boolean known = g.nether() ? atlas.netherSites().containsKey(g.name()) : atlas.sites().containsKey(g.name());
                        if (placed.containsKey(g.name()) || !known) continue;
                        unplaced.remove(g.name()); reasons.remove(g.name());
                        fromAtlas(atlas, g);
                        added = true;
                    }
                    if (added) save();
                }
            } else if (NaturalWorldgen.atlas(server) != null) {
                fromAtlas(NaturalWorldgen.atlas(server));
                save();
            } else {
                var result = RegionPlanner.plan(server.overworld().getSeed(), groups(), new LiveProbe(server.overworld()));
                placed.putAll(result.placed()); unplaced.addAll(result.unplaced()); reasons.putAll(result.reasons());
                save();
                for (var pl : placed.values()) System.out.println("[mzcheckpoint] region " + pl.group() + " en x=" + pl.x() + " z=" + pl.z() + " (intento " + pl.attempt() + ")");
                for (var pl : placed.values()) for (RegionData.Group g : groups()) if (g.name().equals(pl.group()) && g.name().equals("augria")) {
                    var roads = roadSegments(g);
                    roads.removeAll(pl.omitted());
                    System.out.println("[mzcheckpoint] caminos de Augria, tramos colocados " + roads.size() + ": " + roads);
                    System.out.println("[mzcheckpoint] caminos de Augria, tramos omitidos " + pl.omitted().size() + ": " + pl.omitted());
                }
                if (Boolean.getBoolean("mzcheckpoint.diag")) for (RegionData.Group g : groups()) for (RegionData.Structure st : g.structures())
                    if (st.id().equals("augria_roads") && placed.containsKey(g.name())) {
                        var pl = placed.get(g.name());
                        for (var seg : RegionPlanner.roadReport(st, pl.x(), pl.z(), pl.y().get(st.id()) + st.ground(), new LiveProbe(server.overworld())))
                            System.out.println("[mzcheckpoint] diagnostico tramo " + seg);
                    }
                if (Boolean.getBoolean("mzcheckpoint.sites")) for (RegionData.Group g : groups()) if (g.name().equals("augria"))
                    RegionPlanner.reportSites(server.overworld().getSeed(), g, new LiveProbe(server.overworld()), 20, 100_000);
                for (String u : unplaced) System.out.println("[mzcheckpoint] ADVERTENCIA: " + reasons.get(u));
                if (Boolean.getBoolean("mzcheckpoint.diag")) for (RegionData.Group g : groups()) if (unplaced.contains(g.name()))
                    System.out.println("[mzcheckpoint] diagnostico " + RegionPlanner.diagnose(server.overworld().getSeed(), g, new LiveProbe(server.overworld()), RegionPlanner.ATTEMPTS));
            }
        } catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] layout de regiones ilegible: " + f, e); }
        loadedFrom = f;
    }

    /** Atlas worlds: no search. Every group stands where the atlas levelled its ground. */
    private static void fromAtlas(com.mzcheckpoint.worldgen.atlas.Atlas atlas) {
        for (RegionData.Group g : groups()) fromAtlas(atlas, g);
    }

    private static void fromAtlas(com.mzcheckpoint.worldgen.atlas.Atlas atlas, RegionData.Group g) {
        int[] at;
        int ground = 0;
        if (g.nether()) at = atlas.netherSites().get(g.name());
        else {
            var site = atlas.sites().get(g.name());
            at = site == null ? null : new int[] {site.x(), site.z()};
            if (site != null) ground = site.ground();
        }
        if (at == null) {
            unplaced.add(g.name());
            reasons.put(g.name(), "el atlas no le asigna un sitio");
            return;
        }
        Map<String, Integer> ys = new HashMap<>();
        for (RegionData.Structure s : g.structures())
            ys.put(s.id(), g.nether() ? 128 : RegionPlanner.ORIGIN_Y.getOrDefault(s.id(), ground - s.ground()));
        // same vertical offset between the Augria roads and its town as in the original map
        var roads = g.structures().stream().filter(s -> s.id().equals("augria_roads")).findFirst().orElse(null);
        var town = g.structures().stream().filter(s -> s.id().equals("augria_capital")).findFirst().orElse(null);
        if (roads != null && town != null) ys.put(roads.id(), ys.get(town.id()) + roads.ry() - town.ry());
        placed.put(g.name(), new RegionPlanner.Placement(g.name(), at[0], at[1], ys, new HashSet<>(), 0));
    }

    private static void save() throws IOException {
        Properties p = new Properties();
        p.setProperty("version", Integer.toString(VERSION));
        for (RegionData.Group g : groups()) {
            RegionPlanner.Placement pl = placed.get(g.name());
            p.setProperty(g.name() + ".status", pl == null ? "unplaced" : "placed");
            p.setProperty(g.name() + ".generated", Boolean.toString(generated.contains(g.name())));
            p.setProperty(g.name() + ".blend", Boolean.toString(blended.contains(g.name())));
            p.setProperty(g.name() + ".slope", Boolean.toString(sloped.contains(g.name())));
            if (pl == null) {
                p.setProperty(g.name() + ".reason", reasons.getOrDefault(g.name(), ""));
                p.setProperty(g.name() + ".retries", Integer.toString(retries.getOrDefault(g.name(), 0)));
                continue;
            }
            p.setProperty(g.name() + ".x", Integer.toString(pl.x()));
            p.setProperty(g.name() + ".z", Integer.toString(pl.z()));
            p.setProperty(g.name() + ".omitted", String.join(",", pl.omitted()));
            for (var e : pl.y().entrySet()) p.setProperty(g.name() + ".y." + e.getKey(), Integer.toString(e.getValue()));
        }
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling("rezero_regions.tmp");
        try (var out = Files.newBufferedWriter(tmp)) { p.store(out, "ZeroCheckpoint RezeroMap regions"); }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** All road stretches of a group (empty when it has no roads). */
    public static java.util.TreeSet<String> roadSegments(RegionData.Group g) {
        var out = new java.util.TreeSet<String>();
        for (RegionData.Structure s : g.structures()) if (s.id().equals("augria_roads")) for (RegionData.Piece p : s.pieces()) out.add(p.segment());
        return out;
    }

    public static synchronized RegionPlanner.Placement placement(String group) { return placed.get(group); }
    public static synchronized boolean isUnplaced(String group) { return unplaced.contains(group); }
    public static synchronized String reason(String group) { return reasons.getOrDefault(group, ""); }

    /**
     * Retries the search for a group without a site: wider ring and new candidates, same rules. Serialised with {@link #ensure} and with other retries, so two requests
     * never place the same region twice; a placed group is never moved. Blocks the caller (up to the retry time budget). Returns a one-line report.
     */
    public static synchronized String retry(MinecraftServer server, String group) {
        ensure(server);
        if (placed.containsKey(group)) return "La region " + group + " ya tiene sitio: x=" + placed.get(group).x() + " z=" + placed.get(group).z() + " (no se mueve).";
        RegionData.Group g = groups().stream().filter(x -> x.name().equals(group)).findFirst().orElse(null);
        if (g == null || !unplaced.contains(group)) return "Grupo desconocido: " + group;
        if (NaturalWorldgen.atlas(server) != null) return "En un mundo de atlas las posiciones son fijas: " + reason(group);
        Map<String, RegionData.Group> by = new HashMap<>();
        for (RegionData.Group x : groups()) by.put(x.name(), x);
        int round = retries.getOrDefault(group, 0);
        var out = RegionPlanner.retry(server.overworld().getSeed(), g, new HashMap<>(placed), by, new LiveProbe(server.overworld()), round);
        retries.put(group, round + 1);
        if (out.placement() != null) {
            placed.put(group, out.placement()); unplaced.remove(group); reasons.remove(group);
            System.out.println("[mzcheckpoint] region " + group + " ubicada en el reintento " + (round + 1) + ": x=" + out.placement().x() + " z=" + out.placement().z() + " (" + out.evaluated() + " candidatos)");
        } else {
            reasons.put(group, out.reason());
            System.out.println("[mzcheckpoint] ADVERTENCIA: " + out.reason());
        }
        try { save(); } catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] no se pudo guardar rezero_regions.properties", e); }
        return out.placement() != null ? "Region " + group + " ubicada en x=" + out.placement().x() + " z=" + out.placement().z() + " tras " + out.evaluated() + " candidatos; se genera al cargar sus chunks."
            : out.reason();
    }
    public static synchronized boolean isGenerated(String group) { return generated.contains(group); }
    /** True for a group not generated yet or one started with blending on; false for regions generated before RegionBlending existed (never altered). */
    public static synchronized boolean blendEnabled(String group) { return !generated.contains(group) || blended.contains(group); }

    public static synchronized boolean slopeEnabled(String group) { return !generated.contains(group) || sloped.contains(group); }

    /** First slice of a region written: remembered so that /rezero can tell "already generated" from "only located". */
    public static synchronized void markGenerated(String group) {
        if (!generated.add(group)) return;
        if (RegionBlending.ENABLED) blended.add(group);
        sloped.add(group);
        try { save(); } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public static synchronized void forget() { loadedFrom = null; placed.clear(); unplaced.clear(); generated.clear(); reasons.clear(); retries.clear(); blended.clear(); sloped.clear(); RegionCleanup.forget(); }

    /** Biomes and ground heights straight from the generator: no chunk is loaded or generated. */
    private record LiveProbe(ServerLevel level) implements RegionPlanner.Probe {
        @Override public String biome(int x, int z) {
            Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
            var holder = level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(x >> 2, 70 >> 2, z >> 2, sampler);
            String key = holder.unwrapKey().map(Object::toString).orElse("unknown");   // ResourceKey[minecraft:worldgen/biome / minecraft:plains]
            int slash = key.lastIndexOf('/'), colon = key.lastIndexOf(':');
            return key.substring(Math.max(slash + 1, colon + 1)).replace("]", "").trim();
        }
        @Override public int height(int x, int z) {
            return level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState()) - 1;
        }
    }
}
