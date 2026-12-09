package com.mzcheckpoint.crystal;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.crystal.PerimeterRegistry.Change;
import com.mzcheckpoint.mabeast.BlackWingedRat;
import com.mzcheckpoint.mabeast.Wagpig;
import com.mzcheckpoint.mabeast.Wolgarm;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.npc.villager.AbstractVillager;   // 1.21.11: villagers moved to npc.villager
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Server side of the perimeter crystals. All geometry/ownership lives in the pure {@link PerimeterRegistry}; this class connects it to the game:
 *
 * - Block events only ENQUEUE the position ({@link #notifyChanged}); the queue is drained at the end of the tick, reading the real block there. That makes
 *   it independent of call order (explosions, pistons, /setblock, Return by Death reverts all go through setBlock -> onPlace/affectNeighborsAfterRemoval).
 *   PlayerBlockBreakEvents.AFTER is a second path for players. Nothing scans blocks: a registered crystal is re-verified only when its chunk is loaded,
 *   2 per tick round-robin (this catches drift such as offline edits).
 * - Persistence: {@code <world>/mzcheckpoint/crystals/perimeters.zcc} (CrystalCodec), atomic, flushed at most every 5 s when dirty and on shutdown.
 *   Crystals of unloaded chunks stay registered, so perimeters that are only partially loaded keep their state.
 * - Effects: ACTIVE block state (light, model), one burst of particles + sound on activation/deactivation, action-bar message to nearby players.
 * - Public API for the Mabeast ecosystem: {@link #isProtected(Level, BlockPos)}, {@link #intersectsProtected}, {@link #escapeFor}.
 * - Villagers inside an active perimeter take no damage from the three Mabeasts (ALLOW_DAMAGE).
 * Mabeasts cannot walk into an active perimeter: {@link #guardMove} is applied to their Entity#move (hard guard) on top of the steering goal.
 * Debug/info: /zeroperimeter info | list
 * UNVERIFIED APIs: PlayerBlockBreakEvents.AFTER (5 args), ServerLifecycleEvents, MinecraftServer#getAllLevels, ServerLevel#players, Level#hasChunkAt(BlockPos),
 * ServerLevel#sendParticles / playSound (same calls already used in BarrierService), LevelResource.ROOT.
 */
public final class CrystalService implements ModInitializer {
    private static CrystalService instance;
    private static final int FLUSH_TICKS = 100, VERIFY_PER_TICK = 2, NOTIFY_RANGE = 48;

    private final Map<String, PerimeterRegistry> dims = new HashMap<>();
    private final Map<String, Set<BlockPos>> pending = new HashMap<>();
    private Path file;
    private boolean dirty;
    private int ticks, cursor;
    private List<Object[]> cycle = new ArrayList<>();

    @Override
    public void onInitialize() {
        instance = this;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> safe(() -> load(s)));
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> safe(this::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { dims.clear(); pending.clear(); cycle = new ArrayList<>(); file = null; dirty = false; });
        ServerTickEvents.END_SERVER_TICK.register(s -> safe(() -> tick(s)));
        PlayerBlockBreakEvents.AFTER.register((lv, pl, pos, st, be) -> { if (st.is(CrystalBlocks.CRYSTAL) && lv instanceof ServerLevel sl) notifyChanged(sl, pos); });
        // villagers inside an active perimeter are immune to the three Mabeasts (only them; vanilla mobs are untouched)
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> !(e instanceof AbstractVillager && isMabeast(src.getEntity())
            && isProtected(e.level(), e.blockPosition())));
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(Commands.literal("zeroperimeter")
            .then(Commands.literal("info").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                ctx.getSource().sendSuccess(() -> nearestInfo((ServerLevel) p.level(), p), false);
                return 1;
            }))
            .then(Commands.literal("list").executes(ctx -> {
                int[] n = {0, 0, 0};
                dims.values().forEach(r -> { n[0] += r.crystalCount(); for (Perimeter pm : r.all()) { n[1]++; if (pm.active()) n[2]++; } });
                String m = "Cristales: " + n[0] + " | perimetros: " + n[1] + " (activos: " + n[2] + ")";
                ctx.getSource().sendSuccess(() -> Component.literal(m), false);
                return 1;
            }))));
    }

    // ------------------------------------------------------------------ public API (used by the Mabeast code)

    private static String keyOf(Level level) { return level.dimension().toString(); }
    private static PerimeterRegistry reg(Level level) { return instance == null ? null : instance.dims.get(keyOf(level)); }
    private PerimeterRegistry regOrCreate(Level level) { return dims.computeIfAbsent(keyOf(level), k -> new PerimeterRegistry()); }

    public static boolean isProtected(Level level, BlockPos pos) { return isProtected(level, pos.getX(), pos.getZ()); }
    /** True if the block column is inside an ACTIVE perimeter (any height). O(1). */
    public static boolean isProtected(Level level, int bx, int bz) {
        PerimeterRegistry r = reg(level);
        return r != null && r.isProtected(bx, bz);
    }
    /** For lair / nest / territory / event footprints: does the box touch any active perimeter? */
    public static boolean intersectsProtected(Level level, int minX, int minZ, int maxX, int maxZ) {
        PerimeterRegistry r = reg(level);
        return r != null && r.intersectsActive(minX, minZ, maxX, maxZ);
    }
    /** Where a Mabeast at (x,z) should walk to in order to leave/stay away from active perimeters, or null if it is free. */
    public static double[] escapeFor(Level level, double x, double z) {
        PerimeterRegistry r = reg(level);
        if (r == null) return null;
        List<Perimeter> near = r.activeNear((int) Math.floor(x), (int) Math.floor(z), CrystalRules.FLEE_MARGIN);
        return near.isEmpty() ? null : PerimeterGeometry.escape(near, x, z, CrystalRules.FLEE_MARGIN, CrystalRules.FLEE_PUSH);
    }
    /** Adjusted horizontal step {dx,dz} that keeps something outside active perimeters from entering them (see PerimeterGeometry#clampMove). */
    public static double[] guardMove(Level level, double x, double z, double dx, double dz, double pad) {
        if (dx == 0 && dz == 0) return new double[]{dx, dz};
        PerimeterRegistry r = reg(level);
        if (r == null) return new double[]{dx, dz};
        List<Perimeter> near = r.activeNear((int) Math.floor(x + dx), (int) Math.floor(z + dz), 2);
        return near.isEmpty() ? new double[]{dx, dz} : PerimeterGeometry.clampMove(near, x, z, dx, dz, pad);
    }
    /** Automatic spawn origins that must never put a Mabeast inside an active perimeter. COMMAND (/summon), spawn items, LOAD (saved mobs), dispensers, breeding and conversion are allowed. */
    public static boolean blocksSpawn(EntitySpawnReason r) {
        return r == EntitySpawnReason.NATURAL || r == EntitySpawnReason.CHUNK_GENERATION || r == EntitySpawnReason.STRUCTURE || r == EntitySpawnReason.JOCKEY
            || r == EntitySpawnReason.EVENT || r == EntitySpawnReason.REINFORCEMENT || r == EntitySpawnReason.TRIGGERED || r == EntitySpawnReason.PATROL
            || r == EntitySpawnReason.TRIAL_SPAWNER || r == EntitySpawnReason.SPAWNER;
    }
    /** Used by the three Mabeasts' Mob#checkSpawnRules: second, independent layer on top of the SpawnPlacements predicates. */
    public static boolean spawnAllowed(LevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
        return !(blocksSpawn(reason) && level instanceof ServerLevelAccessor sla && isProtected(sla.getLevel(), pos));
    }
    /** Only the three Mabeasts of the mod are affected by the crystals. */
    public static boolean isMabeast(Entity e) { return e instanceof Wolgarm || e instanceof BlackWingedRat || e instanceof Wagpig; }

    public static void notifyChanged(ServerLevel level, BlockPos pos) {
        if (instance != null) instance.pending.computeIfAbsent(keyOf(level), k -> new LinkedHashSet<>()).add(pos.immutable());
    }

    // ------------------------------------------------------------------ tick

    private void tick(MinecraftServer server) {
        if (!pending.isEmpty()) {
            Map<String, Set<BlockPos>> snap = new HashMap<>(pending);
            pending.clear();
            for (Map.Entry<String, Set<BlockPos>> e : snap.entrySet()) {
                ServerLevel lv = levelOf(server, e.getKey());
                if (lv != null) for (BlockPos p : e.getValue()) process(lv, p);
            }
        }
        verifyStep(server);
        if (dirty && ++ticks >= FLUSH_TICKS) { ticks = 0; save(); }
    }

    private static ServerLevel levelOf(MinecraftServer server, String key) {
        for (ServerLevel l : server.getAllLevels()) if (keyOf(l).equals(key)) return l;
        return null;
    }

    /** Reads the real block and brings the registry (and the visual state) in line with it. */
    private void process(ServerLevel lv, BlockPos pos) {
        if (!lv.hasChunkAt(pos)) return;
        BlockState st = lv.getBlockState(pos);
        boolean present = st.is(CrystalBlocks.CRYSTAL);
        PerimeterRegistry r = regOrCreate(lv);
        CPos c = new CPos(pos.getX(), pos.getY(), pos.getZ());
        if (r.has(c) != present) dirty = true;
        List<Change> ch = present ? r.add(c) : r.remove(c);
        if (!ch.isEmpty()) { dirty = true; apply(lv, r, ch); }
        if (present) {
            Perimeter o = r.ownerOf(c);
            setVisual(lv, pos, o != null && o.active());
        }
    }

    /** 2 registered crystals per tick (round-robin over all dimensions); crystals in unloaded chunks are skipped, never loaded. */
    private void verifyStep(MinecraftServer server) {
        if (cursor >= cycle.size()) {
            cycle = new ArrayList<>(); cursor = 0;
            for (Map.Entry<String, PerimeterRegistry> e : dims.entrySet()) for (CPos c : e.getValue().allCrystals()) cycle.add(new Object[]{e.getKey(), c});
            if (cycle.isEmpty()) return;
        }
        for (int i = 0; i < VERIFY_PER_TICK && cursor < cycle.size(); i++) {
            Object[] o = cycle.get(cursor++);
            ServerLevel lv = levelOf(server, (String) o[0]);
            CPos c = (CPos) o[1];
            if (lv != null) process(lv, new BlockPos(c.x(), c.y(), c.z()));
        }
    }

    // ------------------------------------------------------------------ effects

    private void setVisual(ServerLevel lv, BlockPos pos, boolean on) {
        if (!lv.hasChunkAt(pos)) return;
        BlockState st = lv.getBlockState(pos);
        if (st.is(CrystalBlocks.CRYSTAL) && st.getValue(ProtectionCrystalBlock.ACTIVE) != on)
            BlockJournal.unrecorded(() -> lv.setBlock(pos, st.setValue(ProtectionCrystalBlock.ACTIVE, on), 2));   // visual only: never part of a Return by Death cycle
    }

    private void apply(ServerLevel lv, PerimeterRegistry r, List<Change> changes) {
        for (Change ch : changes) {
            Perimeter p = ch.p();
            switch (ch.kind()) {
                case ACTIVATED -> { paint(lv, p, true); burst(lv, p, true); tell(lv, p, "Barrera de cristales ACTIVA - nivel " + p.level() + " (" + p.width() + "x" + p.depth() + " bloques)"); }
                case UPGRADED -> { paint(lv, p, true); burst(lv, p, true); tell(lv, p, "Barrera ampliada - nivel " + p.level() + " (" + p.width() + "x" + p.depth() + " bloques)"); }
                case DEACTIVATED -> { paint(lv, p, false); burst(lv, p, false);
                    tell(lv, p, "La barrera de cristales se ha roto: faltan " + r.missingPoints(p).size() + " cristales (nivel " + p.level() + ")"); }
                default -> { }
            }
        }
    }

    private void paint(ServerLevel lv, Perimeter p, boolean on) {
        for (CPos c : p.members()) setVisual(lv, new BlockPos(c.x(), c.y(), c.z()), on);
    }

    /** One burst, nothing animated: particles at every crystal, sound only at the four corners (or the first crystal when switching off). */
    private void burst(ServerLevel lv, Perimeter p, boolean on) {
        List<CPos> ms = new ArrayList<>(p.members());
        for (CPos c : ms) {
            if (!lv.hasChunkAt(new BlockPos(c.x(), c.y(), c.z()))) continue;
            if (on) lv.sendParticles(ParticleTypes.END_ROD, c.x() + 0.5, c.y() + 1.2, c.z() + 0.5, 8, 0.2, 0.4, 0.2, 0.03);
            else lv.sendParticles(ParticleTypes.SMOKE, c.x() + 0.5, c.y() + 1.1, c.z() + 0.5, 6, 0.2, 0.3, 0.2, 0.01);
        }
        if (ms.isEmpty()) return;
        if (on && ms.size() == p.expectedCrystals()) {
            int s = p.segs();
            for (int k = 0; k < 4; k++) { CPos c = ms.get(k * s); lv.playSound(null, c.x() + 0.5, c.y() + 0.5, c.z() + 0.5, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.3F); }
        } else if (!on) {
            CPos c = ms.get(0);
            lv.playSound(null, c.x() + 0.5, c.y() + 0.5, c.z() + 0.5, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
    }

    private void tell(ServerLevel lv, Perimeter p, String msg) {
        double cx = (p.x0 + p.x1) / 2.0, cz = (p.z0 + p.z1) / 2.0, range = Math.max(p.width(), p.depth()) / 2.0 + NOTIFY_RANGE;
        for (ServerPlayer pl : lv.players()) {
            if (Math.abs(pl.getX() - cx) <= range && Math.abs(pl.getZ() - cz) <= range) pl.displayClientMessage(Component.literal(msg), true);
        }
    }

    // ------------------------------------------------------------------ inspection

    public static void inspect(ServerLevel lv, BlockPos pos, Player player) {
        if (instance == null) return;
        PerimeterRegistry r = instance.dims.get(keyOf(lv));
        CPos c = new CPos(pos.getX(), pos.getY(), pos.getZ());
        Perimeter p = r == null ? null : r.ownerOf(c);
        String m;
        if (p == null) m = "Cristal sin perimetro. Colocalo en las esquinas y puntos de un rectangulo: 4, 8, 16 o 32 cristales (max. " + CrystalRules.MAX_SEGMENT + " bloques entre ellos).";
        else m = describe(r, p);
        player.displayClientMessage(Component.literal(m), true);
    }

    private static String describe(PerimeterRegistry r, Perimeter p) {
        String base = "Perimetro de nivel " + p.level() + " (" + p.width() + "x" + p.depth() + " bloques, " + p.members().size() + "/" + p.expectedCrystals() + " cristales): ";
        if (p.active()) return base + "ACTIVO";
        List<int[]> miss = r.missingPoints(p);
        StringBuilder sb = new StringBuilder(base).append("INACTIVO, faltan ").append(miss.size()).append(": ");
        for (int i = 0; i < Math.min(3, miss.size()); i++) sb.append(i > 0 ? ", " : "").append('(').append(miss.get(i)[0]).append(' ').append(miss.get(i)[1]).append(')');
        if (miss.size() > 3) sb.append("...");
        return sb.toString();
    }

    private Component nearestInfo(ServerLevel lv, ServerPlayer pl) {
        PerimeterRegistry r = dims.get(keyOf(lv));
        if (r == null || r.all().isEmpty()) return Component.literal("No hay perimetros en esta dimension.");
        Perimeter best = null; double bd = Double.MAX_VALUE;
        for (Perimeter p : r.all()) {
            double dx = Math.max(Math.max(p.x0 - pl.getX(), 0), pl.getX() - (p.x1 + 1)), dz = Math.max(Math.max(p.z0 - pl.getZ(), 0), pl.getZ() - (p.z1 + 1));
            double d = Math.hypot(dx, dz);
            if (d < bd) { bd = d; best = p; }
        }
        return Component.literal(describe(r, best) + " | esquinas (" + best.x0 + "," + best.z0 + ") a (" + best.x1 + "," + best.z1 + ") | dentro: " + (bd == 0) + " | area " + best.area());
    }

    // ------------------------------------------------------------------ persistence

    private void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("crystals").resolve("perimeters.zcc");
        dims.clear();
        try {
            if (Files.isRegularFile(file)) {
                Map<String, PerimeterRegistry> m = CrystalCodec.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
                if (m == null) quarantine(); else dims.putAll(m);
            }
        } catch (IOException | RuntimeException e) { log("no se pudo leer: " + e); quarantine(); }
        cursor = 0; cycle = new ArrayList<>();
        int n = 0; for (PerimeterRegistry r : dims.values()) n += r.all().size();
        log("cargados " + n + " perimetros");
    }

    private void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("perimeters.zcc.tmp");
            Files.write(tmp, CrystalCodec.write(dims).getBytes(StandardCharsets.UTF_8));
            try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
            dirty = false;
        } catch (IOException | RuntimeException e) { log("no se pudo guardar: " + e); }
    }

    private void quarantine() {
        try { Files.move(file, file.resolveSibling("perimeters.zcc.corrupt"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException | RuntimeException ignored) { }
    }

    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }
    private static void log(String s) { System.out.println("[mzcheckpoint] cristales: " + s); }
}
