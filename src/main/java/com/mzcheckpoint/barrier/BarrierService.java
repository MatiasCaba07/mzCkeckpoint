package com.mzcheckpoint.barrier;

import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.barrier.SignsModel.Sign;
import com.mzcheckpoint.realm.RealmProgress;
import com.mzcheckpoint.realm.RealmRules;
import com.mzcheckpoint.realm.RealmRules.Phase;
import com.mzcheckpoint.realm.RealmService;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 6.2 (server): the forest barrier and the signs that lead to it.
 *
 * - The server decides: a player whose RealmProgress phase is not WORTHY can never stay inside the circle; they are
 *   moved radially to just outside it (always outside, so no push loop; {@link PushLimiter} guards the rest).
 * - Pillars (own block, unbreakable) are placed once per slot when its chunks are loaded and a player is near.
 *   Placement skips anything that is not air/replaceable and is NOT recorded by the checkpoint BlockJournal.
 * - Signs (whispers, ash, drifting ash, a hint of direction) depend on each player's own phase.
 * Location: {@link SanctuaryLocation} (from the seed, saved in {@code <world>/mzcheckpoint/realm/location.zcl}).
 * Debug (single-player only): /zerobarrier info | tp
 */
public final class BarrierService implements ModInitializer {
    public static final String MOD_ID = "mzcheckpoint";
    public static final int PILLAR_HEIGHT = 10;
    public static Block CARVED_PILLAR;

    private static BarrierService instance;
    private static final int FLUSH_TICKS = 20 * 60;

    private SanctuaryLocation loc;
    private BarrierGeometry geo;
    private Path locFile;
    private final Map<UUID, PState> states = new HashMap<>();
    private final Random rnd = new Random();

    private static final class PState {
        final PushLimiter limiter = new PushLimiter();
        Boolean wasInside;
        long nextSign = -1, lastFx = -100, lastMsg = -100, lastHint = -100000, pausedLog = -1000;
    }

    /** Centre and radius of the barrier, or null before the world is loaded. For later stages (forest, structure). */
    public static SanctuaryLocation location() { return instance == null ? null : instance.loc; }

    @Override
    public void onInitialize() {
        instance = this;
        registerBlocks();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> safe(() -> load(server)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> safe(this::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { loc = null; geo = null; locFile = null; states.clear(); });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> states.remove(handler.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(server -> safe(() -> tick(server)));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerobarrier")
                .then(Commands.literal("info").executes(ctx -> {
                    if (!debugAllowed(ctx.getSource().getServer(), ctx.getSource())) return 0;
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    if (geo == null) { ctx.getSource().sendFailure(Component.literal("Sin ubicacion todavia.")); return 0; }
                    RealmProgress rp = RealmService.progressOf(p.getUUID());
                    double sd = geo.signedDistToEdge(p.getX(), p.getZ());
                    String msg = "Centro " + loc.cx + "," + loc.cz + " | radio " + loc.radius + " | pilares " + loc.placedCount() + "/" + loc.slots
                        + " | al borde: " + Math.round(sd) + " | validada: " + loc.isValidated() + " (intento " + loc.attempt() + ")" + " | fase " + (rp == null ? "?" : rp.phase()) + " | cruzo: " + (rp != null && rp.barrierPassed());
                    ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                    return 1;
                }))
                .then(Commands.literal("tp").executes(ctx -> {
                    if (!debugAllowed(ctx.getSource().getServer(), ctx.getSource())) return 0;
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    if (geo == null) return 0;
                    ServerLevel ow = ctx.getSource().getServer().overworld();
                    double x = geo.cx + geo.radius + 8.0, z = geo.cz;
                    int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
                    ow.getChunk(bx >> 4, bz >> 4);
                    double y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.hurtMarked = true;
                    p.teleportTo(ow, x, y, z, Set.of(), p.getYRot(), p.getXRot(), true);
                    ctx.getSource().sendSuccess(() -> Component.literal("A 8 bloques fuera de la barrera."), false);
                    return 1;
                }))));
    }

    // ------------------------------------------------------------------ blocks

    private static void registerBlocks() {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "carved_pillar");
        ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, id);
        CARVED_PILLAR = new Block(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).sound(SoundType.STONE)
            .lightLevel(s -> 5).setId(bk));
        Registry.register(BuiltInRegistries.BLOCK, bk, CARVED_PILLAR);
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(CARVED_PILLAR, new Item.Properties().setId(ik).useBlockDescriptionPrefix()));
    }

    // ------------------------------------------------------------------ location

    private void load(MinecraftServer server) {
        locFile = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("realm").resolve("location.zcl");
        SanctuaryLocation l = null;
        try {
            if (Files.isRegularFile(locFile)) l = SanctuaryLocation.read(new String(Files.readAllBytes(locFile), StandardCharsets.UTF_8));
        } catch (Exception e) { log("location.zcl ilegible: " + e); }
        if (com.mzcheckpoint.map.RezeroMap.active() && !com.mzcheckpoint.map.MapFrame.sanctuaryOn()) { log("RezeroMap: la region del Santuario no tiene sitio valido; barrera desactivada"); return; }
        if (com.mzcheckpoint.map.RezeroMap.active()) {
            // Re:Zero map: the barrier encloses the real Sanctuary (tomb ruin) and the village next to it; no seed, no terrain search. A saved location of this same circle keeps its placed pillars.
            if (l == null || l.cx != com.mzcheckpoint.map.MapZones.BARRIER_X || l.cz != com.mzcheckpoint.map.MapZones.BARRIER_Z || l.radius != com.mzcheckpoint.map.MapZones.BARRIER_RADIUS || l.slots != com.mzcheckpoint.map.MapZones.BARRIER_SLOTS)
                l = new SanctuaryLocation(com.mzcheckpoint.map.MapZones.BARRIER_X, com.mzcheckpoint.map.MapZones.BARRIER_Z, com.mzcheckpoint.map.MapZones.BARRIER_RADIUS, com.mzcheckpoint.map.MapZones.BARRIER_SLOTS);
            if (!l.isValidated()) l.markValidated(0, 0);
            log("mundo del mapa: barrera en " + l.cx + "," + l.cz + " radio " + l.radius + ", " + l.slots + " pilares");
        }
        if (l == null) {
            l = SanctuaryLocation.compute(server.overworld().getSeed());
            log("ubicacion calculada desde la semilla: " + l.cx + "," + l.cz);
        }
        if (!l.isValidated()) l = validateSite(server.overworld(), l);
        loc = l;
        geo = l.geometry();
        save();
    }

    /**
     * 6.3: the site must be real ground. Samples the world generator (no chunks are loaded) for up to 48 deterministic
     * candidates and keeps the first fit one. A built Sanctuary (pillars placed) is never moved; if sampling fails the
     * unvalidated candidate is kept and the check is retried at the next start.
     */
    private SanctuaryLocation validateSite(ServerLevel ow, SanctuaryLocation fallback) {
        try {
            var gen = ow.getChunkSource().getGenerator();
            var rs = ow.getChunkSource().randomState();
            SiteRules.Terrain t = new SiteRules.Terrain() {
                public int surface(int x, int z) { return gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ow, rs); }
                public int floor(int x, int z) { return gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ow, rs); }
                public int seaLevel() { return gen.getSeaLevel(); }
            };
            SiteRules.Choice c = SiteRules.choose(ow.getSeed(), t, 48);
            c.loc().markValidated(c.attempt(), c.penalty());
            log("ubicacion " + (c.fit() ? "validada" : "SIN terreno ideal (se uso el menos malo: " + c.reason() + ")") + " en el intento " + c.attempt()
                + ": " + c.loc().cx + "," + c.loc().cz);
            return c.loc();
        } catch (Throwable e) {
            log("no se pudo validar el terreno, se reintentara al proximo inicio: " + e);
            return fallback;
        }
    }

    private void save() {
        if (loc == null || locFile == null) return;
        try {
            Files.createDirectories(locFile.getParent());
            Path tmp = locFile.resolveSibling("location.zcl.tmp");
            Files.write(tmp, loc.write().getBytes(StandardCharsets.UTF_8));
            try { Files.move(tmp, locFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, locFile, StandardCopyOption.REPLACE_EXISTING); }
            loc.markClean();
        } catch (Exception e) { log("no se pudo guardar la ubicacion: " + e); }
    }

    // ------------------------------------------------------------------ tick

    private void tick(MinecraftServer server) {
        if (geo == null) return;
        long now = server.getTickCount();
        ServerLevel ow = server.overworld();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level() != ow || p.isSpectator() || !p.isAlive()) continue;
            PState st = states.computeIfAbsent(p.getUUID(), k -> new PState());
            RealmProgress rp = RealmService.progressOf(p.getUUID());
            Phase ph = rp == null ? Phase.NONE : rp.phase();
            boolean authorized = RealmRules.mayCross(rp);
            double sd = geo.signedDistToEdge(p.getX(), p.getZ());
            boolean inside = sd < 0;

            if (inside && !authorized) {
                reject(p, ow, st, now, ph);
                inside = false;
            } else if (inside && (Boolean.FALSE.equals(st.wasInside) || (rp != null && !rp.barrierPassed()))) {
                welcome(p, ow, rp);
            }
            st.wasInside = inside;

            if (now % 10 == 0 && Math.abs(sd) < 48.0) shimmer(p, ow, ph, sd);
            if (now % 40 == 0) placePillars(ow, p);
            ambient(p, ow, st, rp, ph, now);
        }
        if (now % FLUSH_TICKS == 0 && loc != null && loc.isDirty()) save();
    }

    // ------------------------------------------------------------------ rejecting and welcoming

    private void reject(ServerPlayer p, ServerLevel lv, PState st, long now, Phase ph) {
        int mult = st.limiter.onViolation(now);
        if (mult == 0) {
            if (now - st.pausedLog > 400) { st.pausedLog = now; log("empujes en pausa para " + p.getName().getString() + " (algo lo devuelve dentro)"); }
            return;
        }
        double[] edge = geo.edgePoint(p.getX(), p.getZ());
        double[] t = geo.pushTarget(p.getX(), p.getZ(), 1.5 * mult);
        int tx = (int) Math.floor(t[0]), tz = (int) Math.floor(t[1]);
        double ty = p.getY();
        if (lv.hasChunkAt(new BlockPos(tx, (int) ty, tz))) ty = Math.max(ty, lv.getHeight(Heightmap.Types.MOTION_BLOCKING, tx, tz));

        if (now - st.lastFx >= 8) {
            st.lastFx = now;
            curtain(lv, edge[0], edge[1], p.getY(), ParticleTypes.WITCH);
            lv.playSound(null, edge[0], p.getY(), edge[1], SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 0.8F, 0.5F);
            lv.playSound(null, edge[0], p.getY(), edge[1], SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 0.9F, 0.5F);
        }
        if (now - st.lastMsg >= 60) {
            st.lastMsg = now;
            String m = switch (ph) {
                case REACTION -> "La barrera te reconoce... pero todavia no te deja pasar.";
                case HINTS -> "Algo invisible te empuja hacia atras.";
                default -> "No puedes avanzar. La arboleda no te conoce.";
            };
            p.displayClientMessage(Component.literal(m), true);
        }
        if (p.isPassenger()) p.stopRiding();
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.teleportTo(lv, t[0], ty, t[1], Set.of(), p.getYRot(), p.getXRot(), true);
    }

    private void welcome(ServerPlayer p, ServerLevel lv, RealmProgress rp) {
        boolean first = rp != null && rp.passBarrier();
        lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 1.0F, 0.7F);
        lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.6, 1.0, 0.6, 0.03);
        if (first) {
            p.displayClientMessage(Component.literal("La arboleda te reconoce. Puedes pasar."), true);
            log(p.getName().getString() + " cruzo la barrera");
        }
    }

    private void curtain(ServerLevel lv, double ex, double ez, double y, net.minecraft.core.particles.SimpleParticleType type) {
        double ang = Math.atan2(ez - geo.cz, ex - geo.cx);
        for (int k = -4; k <= 4; k += 2) {
            double a = ang + k * 1.5 / geo.radius;
            double px = geo.cx + geo.radius * Math.cos(a), pz = geo.cz + geo.radius * Math.sin(a);
            for (int h = -1; h <= 3; h++) lv.sendParticles(type, px, y + h * 0.9 + 0.5, pz, 3, 0.1, 0.25, 0.1, 0.0);
            lv.sendParticles(ParticleTypes.PORTAL, px, y + 1.0, pz, 6, 0.2, 1.2, 0.2, 0.4);
        }
    }

    // ------------------------------------------------------------------ shimmer and signs (per player phase)

    private void shimmer(ServerPlayer p, ServerLevel lv, Phase ph, double sd) {
        int lvl = SignsModel.shimmer(ph, sd);
        if (lvl <= 0) return;
        double[] e = geo.edgePoint(p.getX(), p.getZ());
        switch (lvl) {
            case 1 -> lv.sendParticles(ParticleTypes.ASH, e[0], p.getY() + 1.5, e[1], 4, 1.5, 1.5, 1.5, 0.01);
            case 2 -> {
                curtain(lv, e[0], e[1], p.getY(), ParticleTypes.WITCH);
                int s = geo.nearestSlot(p.getX(), p.getZ());
                lv.sendParticles(ParticleTypes.PORTAL, geo.slotX(s), p.getY() + 5.0, geo.slotZ(s), 20, 0.5, 4.0, 0.5, 0.5);
            }
            default -> lv.sendParticles(ParticleTypes.END_ROD, e[0], p.getY() + 1.5, e[1], 3, 2.0, 1.5, 2.0, 0.01);
        }
    }

    private void ambient(ServerPlayer p, ServerLevel lv, PState st, RealmProgress rp, Phase ph, long now) {
        if (ph == Phase.NONE) { st.nextSign = -1; return; }
        if (st.nextSign < 0) { st.nextSign = now + SignsModel.delayTicks(ph, rnd); return; }
        if (now < st.nextSign) return;
        st.nextSign = now + SignsModel.delayTicks(ph, rnd);

        double dist = geo.dist(p.getX(), p.getZ());
        Sign s = SignsModel.pick(ph, dist, now - st.lastHint < 7200, rnd);
        if (s == null) return;
        double x = p.getX(), y = p.getY(), z = p.getZ();
        switch (s) {
            case WHISPER -> lv.playSound(null, x + rnd.nextInt(13) - 6, y, z + rnd.nextInt(13) - 6, SoundEvents.WARDEN_NEARBY_CLOSE,
                SoundSource.AMBIENT, SignsModel.whisperVolume(ph), 0.6F + rnd.nextFloat() * 0.3F);
            case ASH -> lv.sendParticles(ParticleTypes.ASH, x, y + 1.2, z, 25, 3.0, 1.5, 3.0, 0.02);
            case DRIFT -> {
                double dx = geo.cx - x, dz = geo.cz - z, d = Math.max(1.0, Math.hypot(dx, dz));
                for (int i = 0; i < 14; i++)
                    lv.sendParticles(ParticleTypes.ASH, x + rnd.nextDouble() * 6 - 3, y + 0.3 + rnd.nextDouble() * 2, z + rnd.nextDouble() * 6 - 3,
                        0, dx / d, 0.05, dz / d, 0.15);
            }
            case HINT_TEXT -> {
                st.lastHint = now;
                String where = geo.compass(x, z) + ", " + SignsModel.distanceWord(dist);
                String m = ph == Phase.REACTION ? "La ceniza insiste: " + where + "." : "Las cenizas se inclinan hacia el " + where + ".";
                p.displayClientMessage(Component.literal(m), true);
                if (rp != null) rp.addFlag("hint:direction");
            }
        }
    }

    // ------------------------------------------------------------------ pillars

    private void placePillars(ServerLevel lv, ServerPlayer p) {
        if (loc == null || CARVED_PILLAR == null) return;
        for (int i = 0; i < loc.slots; i++) {
            if (loc.isPlaced(i)) continue;
            double sx = geo.slotX(i), sz = geo.slotZ(i);
            if (Math.hypot(p.getX() - sx, p.getZ() - sz) > 96.0) continue;
            if (com.mzcheckpoint.map.RezeroMap.active() && lv.hasChunkAt(new BlockPos((int) Math.round(sx), 64, (int) Math.round(sz)))
                && com.mzcheckpoint.map.MapGuard.humanMade(lv, (int) Math.round(sx), (int) Math.round(sz), 8)) { loc.markPlaced(i); continue; }   // map: never build a pillar over someone's work
            if (placePillar(lv, (int) Math.round(sx), (int) Math.round(sz))) loc.markPlaced(i);
        }
    }

    private static boolean replaceable(BlockState s) { return s.isAir() || s.canBeReplaced(); }

    /** 3x3 plinth, 1x1 shaft, 3x3 capital. Only replaces air/replaceable. @return false if its chunks are not loaded yet. */
    private boolean placePillar(ServerLevel lv, int sx, int sz) {
        for (int dx = -1; dx <= 1; dx += 2)
            for (int dz = -1; dz <= 1; dz += 2)
                if (!lv.hasChunkAt(new BlockPos(sx + dx, 64, sz + dz))) return false;
        int hm = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
        if (hm < -50 || hm > 300) return true;
        BlockState st = CARVED_PILLAR.defaultBlockState();
        BlockJournal.unrecorded(() -> {
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    boolean centre = dx == 0 && dz == 0;
                    int down = centre ? 24 : 4;
                    for (int k = 1; k <= down; k++) {
                        BlockPos q = new BlockPos(sx + dx, hm - k, sz + dz);
                        if (!replaceable(lv.getBlockState(q))) break;
                        lv.setBlock(q, st, 3);
                    }
                    for (int h = 0; h < PILLAR_HEIGHT; h++) {
                        boolean wide = h == 0 || h == PILLAR_HEIGHT - 1;
                        if (!centre && !wide) continue;
                        BlockPos q = new BlockPos(sx + dx, hm + h, sz + dz);
                        if (replaceable(lv.getBlockState(q))) lv.setBlock(q, st, 3);
                    }
                }
        });
        return true;
    }

    // ------------------------------------------------------------------ misc

    private static boolean debugAllowed(MinecraftServer server, net.minecraft.commands.CommandSourceStack src) {
        if (!server.isSingleplayer()) { src.sendFailure(Component.literal("Solo disponible en mundos de un jugador.")); return false; }
        return true;
    }

    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }
    private static void log(String s) { System.out.println("[mzcheckpoint] barrera: " + s); }
}
