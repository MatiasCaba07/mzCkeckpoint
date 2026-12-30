package com.mzcheckpoint.explore;

import com.mzcheckpoint.explore.PlacementStore.Inst;
import com.mzcheckpoint.explore.PlacementStore.State;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Where sites go, by world type (see docs/exploracion/DISENO_COLOCACION.md).
 * <ul>
 * <li>MANUAL (REZERO MAP, natural-generation presets, Priestella prototype): the system NEVER chooses a place. Sites are built by an administrator
 *     ({@code /zeroexplorar construir}), reserved by one ({@code /zeroexplorar reservar}) or listed in {@code <mundo>/mzcheckpoint/exploracion_ubicaciones.properties}
 *     ({@code sitio=x,y,z}, exact anchor).</li>
 * <li>AUTO (any other world): unique sites get a place reserved once, from the world seed; repeatable sites get seeded grid cells with a low chance.
 *     A reserved place is evaluated only when a player is close and the chunks are loaded, and only builds if the terrain passes every check; any doubt cancels (BLOCKED).</li>
 * </ul>
 * A built site is never touched again. Nothing here destroys existing chunks: only never-built terrain that passes {@link SiteBuilder#check} in strict mode is used.
 * UNVERIFIED (not compiled or run): Holder#is(TagKey), Holder#is(Identifier), Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ServerLevel#getSeed.
 */
public final class PlacementService {
    private PlacementService() { }

    public static final int APPROACH = 96, SEARCH = 48, STEP = 8, MAX_CHECKS = 6, SEARCH_BIG = 112, MAX_CHECKS_BIG = 10;
    /** terrain() result when a sampled chunk is not loaded yet (the spot is neither good nor bad). */
    private static final int NOT_LOADED = Integer.MIN_VALUE;
    private static int ticks;
    private static boolean exclusionAdded;

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(PlacementService::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> PlacementStore.forget());
        ServerTickEvents.END_SERVER_TICK.register(PlacementService::tick);
    }

    /** MANUAL in the REZERO MAP and every natural-generation preset of the mod; AUTO in the rest of the worlds. */
    public static boolean manual(MinecraftServer s) {
        return com.mzcheckpoint.map.RezeroMap.active() || com.mzcheckpoint.worldgen.NaturalWorldgen.active(s)
            || s.overworld().getChunkSource().getGenerator().getBiomeSource() instanceof com.mzcheckpoint.worldgen.priestella.PriestellaBiomeSource;
    }

    public static String instanceOf(String site, int x, int z) { return site + "#" + x + "_" + z; }

    private static void start(MinecraftServer s) {
        PlacementStore.load(s);
        for (var e : ExploreWorld.all().entrySet()) {                          // sites built by hand before this system, or by an older run
            String site = ExploreWorld.siteOf(e.getKey());
            if (ExploreService.SITES.containsKey(site) && PlacementStore.get(e.getKey()) == null)
                PlacementStore.add(s, e.getKey(), new Inst(State.BUILT, e.getValue().x(), e.getValue().y(), e.getValue().z(), false, true, ""));
        }
        if (manual(s)) predefined(s); else reserveUniques(s);
        if (!exclusionAdded) { exclusionAdded = true; com.mzcheckpoint.cult.CultService.addExclusion(PlacementService::occupied); }   // the Witch Cult's own camps never grow over a site (built or reserved)
    }

    /** True if (x, z) lies inside a built or reserved site (with a margin). Reserved ones count their whole search area, so a camp cannot be built where a complex will go. */
    public static boolean occupied(BlockPos pos) {
        for (var e : PlacementStore.all().entrySet()) {
            Inst i = e.getValue();
            if (i.state() == State.BLOCKED) continue;
            SiteDef d = ExploreService.SITES.get(ExploreWorld.siteOf(e.getKey())); if (d == null) continue;
            var ex = d.extent(); int m = i.state() == State.RESERVED && !i.exact() ? SEARCH_BIG + 24 : 24;
            if (pos.getX() >= i.x() + ex.x1() - m && pos.getX() <= i.x() + ex.x2() + m && pos.getZ() >= i.z() + ex.z1() - m && pos.getZ() <= i.z() + ex.z2() + m) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ reservations
    /** Predefined locations: one line per site, exact anchor. Only reserves; the build still goes through the strict checks when a player approaches. */
    private static void predefined(MinecraftServer s) {
        Path f = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("exploracion_ubicaciones.properties");
        if (!Files.isRegularFile(f)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) { p.load(in); } catch (IOException e) { return; }
        for (String site : p.stringPropertyNames()) {
            SiteDef d = ExploreService.SITES.get(site);
            if (d == null) { System.out.println("[mzcheckpoint] exploración: ubicación para un sitio desconocido: " + site); continue; }
            try {
                int[] v = Arrays.stream(p.getProperty(site).split(",")).map(String::trim).mapToInt(Integer::parseInt).toArray();
                if (v.length != 3) throw new NumberFormatException();
                PlacementStore.add(s, site, new Inst(State.RESERVED, v[0], v[1], v[2], false, true, ""));
            } catch (NumberFormatException e) { System.out.println("[mzcheckpoint] exploración: ubicación mal escrita para " + site + " (se espera x,y,z)"); }
        }
    }

    private static long seed(ServerLevel lv, String salt) { return lv.getSeed() * 0x9E3779B97F4A7C15L ^ salt.hashCode() * 0xC2B2AE3D27D4EB4FL; }

    /** Unique sites: a direction and distance (inside [minDist, maxDist] from the origin) drawn once from the world seed and stored. */
    private static void reserveUniques(MinecraftServer s) {
        ServerLevel lv = ExploreWorld.level(s);
        for (SiteDef d : ExploreService.SITES.values()) {
            var pl = d.placement; if (pl == null || !pl.unique() || PlacementStore.get(d.id) != null) continue;
            Random r = new Random(seed(lv, d.id));
            double ang = r.nextDouble() * Math.PI * 2, dist = pl.minDist() + r.nextDouble() * (pl.maxDist() - pl.minDist());
            PlacementStore.add(s, d.id, new Inst(State.RESERVED, (int) Math.round(Math.cos(ang) * dist), 0, (int) Math.round(Math.sin(ang) * dist), false, false, ""));
        }
    }

    /** Repeatable sites: seeded grid; the cells next to a player roll once ({@code chance} %) and keep the result forever (instance exists or the cell is never used again). */
    private static void reserveRepeatables(MinecraftServer s, ServerLevel lv, ServerPlayer p) {
        for (SiteDef d : ExploreService.SITES.values()) {
            var pl = d.placement; if (pl == null || pl.unique()) continue;
            int cs = pl.cell();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                int cx = Math.floorDiv(p.getBlockX(), cs) + dx, cz = Math.floorDiv(p.getBlockZ(), cs) + dz;
                Random r = new Random(seed(lv, d.id) + cx * 341873128712L + cz * 132897987541L);
                if (r.nextInt(100) >= pl.chance()) continue;
                int margin = 100, x = cx * cs + margin + r.nextInt(Math.max(1, cs - 2 * margin)), z = cz * cs + margin + r.nextInt(Math.max(1, cs - 2 * margin));
                if (Math.hypot(x, z) < pl.minDist()) continue;
                String id = instanceOf(d.id, cx, cz);
                if (PlacementStore.get(id) != null || count(d.id) >= pl.maxInstances()) continue;
                if (Math.hypot(x - p.getX(), z - p.getZ()) > APPROACH) continue;      // the instance is created lazily, near a player
                PlacementStore.add(s, id, new Inst(State.RESERVED, x, 0, z, false, false, ""));
            }
        }
    }

    private static int count(String site) {
        int n = 0; for (String k : PlacementStore.all().keySet()) if (ExploreWorld.siteOf(k).equals(site)) n++;
        return n;
    }

    /** Admin reservation at an exact place (used by /zeroexplorar reservar). Returns null if accepted, otherwise the reason. */
    public static String reserveAt(MinecraftServer s, SiteDef d, BlockPos at) {
        String id = d.placement != null && !d.placement.unique() ? instanceOf(d.id, at.getX(), at.getZ()) : d.id;
        if (!PlacementStore.add(s, id, new Inst(State.RESERVED, at.getX(), at.getY(), at.getZ(), false, true, ""))) return "Ya existe una instancia '" + id + "' en este mundo.";
        return null;
    }

    // ------------------------------------------------------------------ approach: evaluate and build
    private static void tick(MinecraftServer s) {
        if (++ticks % 40 != 0 || ExploreService.SITES.isEmpty()) return;
        ServerLevel lv = ExploreWorld.level(s);
        boolean man = manual(s);
        for (ServerPlayer p : lv.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            try {
                if (!man) reserveRepeatables(s, lv, p);
                for (var e : PlacementStore.all().entrySet()) {
                    Inst i = e.getValue();
                    if (i.state() != State.RESERVED) continue;
                    SiteDef d = ExploreService.SITES.get(ExploreWorld.siteOf(e.getKey()));
                    if (d == null) continue;
                    var ex = d.extent();                                              // the approach is measured to the CENTRE of the site: big complexes need all their chunks loaded
                    if (Math.hypot(i.x() + (ex.x1() + ex.x2()) / 2.0 - p.getX(), i.z() + (ex.z1() + ex.z2()) / 2.0 - p.getZ()) > APPROACH) continue;
                    evaluate(s, lv, e.getKey(), i, d);
                    return;                                                           // one evaluation per pass keeps the tick cheap
                }
            } catch (RuntimeException ex) { System.out.println("[mzcheckpoint] exploración: colocación: " + ex); }
        }
    }

    private static void evaluate(MinecraftServer s, ServerLevel lv, String id, Inst i, SiteDef d) {
        if (!lv.hasChunkAt(new BlockPos(i.x(), 64, i.z()))) return;                  // not loaded: try later, state unchanged
        int variant = d.placement == null || d.placement.palettes().isEmpty() ? -1 : Math.floorMod(id.hashCode(), d.placement.palettes().size());
        if (i.exact()) {
            var a = new ExploreWorld.Anchor(i.x(), i.y(), i.z());
            finish(s, lv, id, i, d, a, SiteBuilder.build(lv, d, a, true, variant));
            return;
        }
        if (d.placement == null) { PlacementStore.put(s, id, i.with(State.BLOCKED, i.x(), i.y(), i.z(), "El sitio no declara colocación automática.")); return; }
        String last = "No se encontró un terreno que cumpla lo que pide el sitio."; int checks = 0; boolean unloaded = false;
        var ex = d.extent(); boolean big = Math.max(ex.x2() - ex.x1(), ex.z2() - ex.z1()) > 80;      // big complexes search a wider area and try more spots
        for (int[] c : candidates(big)) {
            int x = i.x() + c[0], z = i.z() + c[1];
            Integer y = terrain(lv, d, x, z);
            if (y == null) continue;
            if (y.intValue() == Integer.MIN_VALUE) { unloaded = true; continue; }
            if (checks++ >= (big ? MAX_CHECKS_BIG : MAX_CHECKS)) break;
            var a = new ExploreWorld.Anchor(x, y, z);
            var r = SiteBuilder.build(lv, d, a, true, variant);
            if (r.ok()) { finish(s, lv, id, i, d, a, r); return; }
            if (r.message().startsWith(SiteBuilder.UNLOADED)) { unloaded = true; continue; }
            last = r.message();
        }
        if (unloaded) return;                                                          // some chunk is not ready: keep RESERVED and retry when the player is closer
        PlacementStore.put(s, id, i.with(State.BLOCKED, i.x(), i.y(), i.z(), last));  // doubt or no valid place: cancelled for good, never retried
        System.out.println("[mzcheckpoint] exploración: " + id + " cancelado: " + last);
    }

    private static void finish(MinecraftServer s, ServerLevel lv, String id, Inst i, SiteDef d, ExploreWorld.Anchor a, SiteBuilder.Result r) {
        if (!r.ok()) {
            if (r.message().startsWith(SiteBuilder.UNLOADED)) return;
            PlacementStore.put(s, id, i.with(State.BLOCKED, i.x(), i.y(), i.z(), r.message()));
            System.out.println("[mzcheckpoint] exploración: " + id + " cancelado: " + r.message());
            return;
        }
        try { ExploreWorld.setAnchor(s, id, a); } catch (IOException e) { System.out.println("[mzcheckpoint] exploración: no se pudo guardar el ancla de " + id + ": " + e); }
        PlacementStore.put(s, id, i.with(State.BUILT, a.x(), a.y(), a.z(), ""));
        System.out.println("[mzcheckpoint] exploración: " + id + " construido en " + a.x() + " " + a.y() + " " + a.z());
    }

    /** Offsets around the reserved point, nearest first (deterministic). */
    private static List<int[]> candidates(boolean big) {
        List<int[]> l = new ArrayList<>(); int r = big ? SEARCH_BIG : SEARCH, st = big ? 16 : STEP;
        for (int dx = -r; dx <= r; dx += st) for (int dz = -r; dz <= r; dz += st) l.add(new int[]{dx, dz});
        l.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1], b[0] * b[0] + b[1] * b[1]));
        return l;
    }

    /** Anchor Y if the terrain around (x, z) fits what the site declares, otherwise null. Cheap filters only; the strict check does the rest. */
    private static Integer terrain(ServerLevel lv, SiteDef d, int x, int z) {
        var pl = d.placement; var e = d.extent();
        int x1 = x + e.x1(), x2 = x + e.x2(), z1 = z + e.z1(), z2 = z + e.z2(), cx = (x1 + x2) / 2, cz = (z1 + z2) / 2;
        int[][] pts = {{x1, z1}, {x1, z2}, {x2, z1}, {x2, z2}, {cx, cz}, {cx, z1}, {cx, z2}, {x1, cz}, {x2, cz}};
        int[] h = new int[pts.length]; int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int k = 0; k < pts.length; k++) {
            BlockPos col = new BlockPos(pts[k][0], 0, pts[k][1]);
            if (!lv.hasChunkAt(col)) return NOT_LOADED;
            if (SiteBuilder.protectedColumn(lv, pts[k][0], pts[k][1], 16)) return null;
            h[k] = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pts[k][0], pts[k][1]);
            var top = lv.getBlockState(new BlockPos(pts[k][0], h[k] - 1, pts[k][1]));
            if (!top.getFluidState().isEmpty()) return null;                          // water: lakes, rivers, ocean
            Holder<Biome> b = lv.getBiome(new BlockPos(pts[k][0], h[k], pts[k][1]));
            if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER) || !biomeOk(b, pl.biomes())) return null;
            min = Math.min(min, h[k]); max = Math.max(max, h[k]);
        }
        if (max - min > pl.maxSlope()) return null;
        int[] sorted = h.clone(); Arrays.sort(sorted);
        int y = sorted[sorted.length / 2] - pl.sink();
        if (pl.sink() > 0 && y + e.y2() + 2 > min - 1) return null;                   // buried sites must stay under the ground (only the shaft comes out)
        return y;
    }

    private static boolean biomeOk(Holder<Biome> b, List<String> wanted) {
        if (wanted.isEmpty()) return true;
        for (String w : wanted) {
            boolean tag = w.startsWith("#"); String s = tag ? w.substring(1) : w;
            int c = s.indexOf(':'); Identifier id = Identifier.fromNamespaceAndPath(c < 0 ? "minecraft" : s.substring(0, c), c < 0 ? s : s.substring(c + 1));
            if (tag ? b.is(TagKey.create(Registries.BIOME, id)) : b.is(id)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ discovered flag
    public static void markDiscovered(MinecraftServer s, String instance) {
        Inst i = PlacementStore.get(instance);
        if (i != null && !i.discovered()) PlacementStore.put(s, instance, i.discover());
    }
}
