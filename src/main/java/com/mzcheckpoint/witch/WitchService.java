package com.mzcheckpoint.witch;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mzcheckpoint.memory.CycleRecord;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryEntry;
import com.mzcheckpoint.memory.MemoryKeys;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.memory.MemoryType;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 3 (server side): the Witch's presence and scent. Reads the scent from the player's MemoryBook (two layers, see
 * {@link ScentModel}), thins the fresh layer while the player lives and sends each player their own scent
 * ({@link ScentPayload}) so the client can show the Witch's shadow. Independent of the checkpoint system:
 * every entry point is wrapped so an error here can never reach it.
 *
 * Canon rules applied here (sources in OLOR_DE_LA_BRUJA.md):
 *  - the scent is perceived by others (mabeasts, the Cult, some people), never by the one who carries it: the
 *    reactions of the mabeasts live in mabeast/ and ecosystem/, the Cult's in cult/.
 *  - Echidna's Garden is shielded from the Witch of Envy's influence: nothing of the Witch happens there.
 * Removed (M1): vanilla monsters targeting the player and vanilla animals fleeing because of the scent. Nothing in
 * the canon says ordinary creatures smell the Witch; the scent's effect on creatures is the mabeasts' (canon).
 *
 * Debug commands (single-player / LAN only): /zerowitch status | scent <0-1000> | event <name>
 */
public final class WitchService implements ModInitializer {

    private static final int SYNC_TICKS = 20;
    private static final int SYNC_FORCE_TICKS = 600;
    private static final String[] MESSAGES = {
        "...el aire huele a ceniza...", "...ya estuviste aqui...", "...algo te sigue...", "...no estas solo..."
    };

    private final Map<UUID, WitchModel.State> states = new HashMap<>();
    private final Map<UUID, PresenceModel.State> presence = new HashMap<>();
    private final Map<UUID, Apparition> apparitions = new HashMap<>();
    /** Last values sent to each player (total, fresh bucket, shielded, tick). */
    private final Map<UUID, int[]> lastSent = new HashMap<>();
    private final Random rng = new Random();

    private static final class Apparition {
        final ServerLevel level;
        final double x, y, z, awayX, awayZ, phase;
        final int life;
        int age;
        Apparition(ServerLevel level, double x, double y, double z, double awayX, double awayZ, double phase, int life) {
            this.level = level; this.x = x; this.y = y; this.z = z;
            this.awayX = awayX; this.awayZ = awayZ; this.phase = phase; this.life = life;
        }
    }

    @Override
    public void onInitialize() {
        WitchSounds.init();
        WitchEntities.init();
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(ScentPayload.TYPE, ScentPayload.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(PresencePayload.TYPE, PresencePayload.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(s -> clear());
        ServerLifecycleEvents.SERVER_STARTED.register(s -> safe(() -> loadConfig(s)));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> clear());
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
            UUID id = h.getPlayer().getUUID();
            states.remove(id);
            apparitions.remove(id);
            lastSent.remove(id);
            presence.remove(id);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> safe(() -> onTick(server)));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerowitch")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    MemoryBook b = MemoryService.bookOf(p.getUUID());
                    String msg = b == null ? "Sin memorias cargadas."
                        : "Olor: " + b.scent() + " (nivel " + WitchModel.levelOf(b.scent()) + "/4) | sedimento "
                          + b.scentSediment() + "/" + ScentModel.SEDIMENT_CAP + " | fresco " + b.scentFresh()
                          + " (vida media " + ScentModel.freshHalfLifeMin() + " min, adaptacion)"
                          + (shielded(p) ? " | protegido de la Bruja (Jardin)" : "");
                    ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                    return 1;
                }))
                .then(Commands.literal("scent").then(Commands.argument("n", IntegerArgumentType.integer(0, MemoryBook.MAX_SCENT))
                    .executes(ctx -> {
                        if (!debugAllowed(ctx.getSource().getServer())) return deny(ctx.getSource());
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        MemoryBook b = MemoryService.bookOf(p.getUUID());
                        if (b == null) return 0;
                        b.setScent(IntegerArgumentType.getInteger(ctx, "n"));
                        ctx.getSource().sendSuccess(() -> Component.literal("Olor = " + b.scent()
                            + " (nivel " + WitchModel.levelOf(b.scent()) + ")"), false);
                        return 1;
                    })))
                .then(Commands.literal("hand").executes(ctx -> {
                    if (!debugAllowed(ctx.getSource().getServer())) return deny(ctx.getSource());
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    handRises(p, (ServerLevel) p.level());
                    return 1;
                }))
                .then(Commands.literal("event").then(Commands.argument("name", StringArgumentType.word())
                    .executes(ctx -> {
                        if (!debugAllowed(ctx.getSource().getServer())) return deny(ctx.getSource());
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        MemoryBook b = MemoryService.bookOf(p.getUUID());
                        WitchModel.Event e = parse(StringArgumentType.getString(ctx, "name"));
                        if (b == null || e == null) {
                            ctx.getSource().sendFailure(Component.literal("Eventos: whisper, pulse, near, visited, message"));
                            return 0;
                        }
                        trigger(p, b, e);
                        return 1;
                    })))));
    }

    private static boolean debugAllowed(MinecraftServer server) { return server.isSingleplayer(); }

    private static int deny(net.minecraft.commands.CommandSourceStack src) {
        src.sendFailure(Component.literal("Solo disponible en mundos de un jugador."));
        return 0;
    }

    private static WitchModel.Event parse(String s) {
        return switch (s.toLowerCase()) {
            case "whisper" -> WitchModel.Event.WHISPER;
            case "pulse" -> WitchModel.Event.DARK_PULSE;
            case "near" -> WitchModel.Event.APPARITION_NEAR;
            case "visited" -> WitchModel.Event.APPARITION_VISITED;
            case "message" -> WitchModel.Event.MESSAGE;
            default -> null;
        };
    }

    // ------------------------------------------------------------------ tick

    private void onTick(MinecraftServer server) {
        int now = server.getTickCount();
        tickApparitions(server);

        boolean check = now % WitchModel.CHECK_TICKS == 0;
        boolean decay = now % WitchModel.DECAY_TICKS == 0;
        boolean sync = now % SYNC_TICKS == 0;
        if (!check && !decay && !sync) return;

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            MemoryBook b = MemoryService.bookOf(p.getUUID());
            if (sync && b != null) safe(() -> sync(p, b, now));
            CycleRecord cyc = b == null ? null : b.current();
            if (b == null || cyc == null || p.getHealth() <= 0.0F || p.isSpectator()) continue;
            try {
                if (decay) b.decayScentMinute();
                if (check && !shielded(p)) {
                    PresenceModel.State ps = presence.computeIfAbsent(p.getUUID(), k -> new PresenceModel.State());
                    ServerLevel plv = (ServerLevel) p.level();
                    boolean hostile = !plv.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, p.getBoundingBox().inflate(16.0), m -> m.isAlive()).isEmpty();
                    if (PresenceModel.decide(b.scent(), System.currentTimeMillis(), cyc.id, cyc.startMs, ps, p.getHealth(), hostile, rng)) handRises(p, plv);
                }
                if (check && ambientOn && !shielded(p)) {   // M2: the random ambient director is not canon, off by default
                    WitchModel.State st = states.computeIfAbsent(p.getUUID(), k -> new WitchModel.State());
                    WitchModel.Event e = WitchModel.decide(b.scent(), System.currentTimeMillis(), cyc.id, cyc.startMs, st,
                        p.getHealth(), findVisitedSpot(p, b) != null, rng);
                    if (e != null) trigger(p, b, e);
                }
            } catch (Throwable t) {
                System.out.println("[mzcheckpoint] bruja: error: " + t);
            }
        }
    }

    // ------------------------------------------------------------------ the scent, as each client sees it

    /** Echidna's Garden is shielded from the Witch of Envy (canon: there Subaru can speak of Return by Death). */
    static boolean shielded(ServerPlayer p) {
        return p.level().dimension().equals(com.mzcheckpoint.garden.GardenService.DIM);
    }

    /** Sends the player their own scent when it changes enough to matter, or at least every 30 s. */
    private void sync(ServerPlayer p, MemoryBook b, int now) {
        int total = b.scent(), fresh = b.scentFresh(), sh = shielded(p) ? 1 : 0;
        int[] last = lastSent.get(p.getUUID());
        boolean changed = last == null || Math.abs(last[0] - total) >= 10 || Math.abs(last[1] - fresh) >= 10 || last[2] != sh
            || (total == 0) != (last[0] == 0) || now - last[3] >= SYNC_FORCE_TICKS;
        if (!changed || !net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, ScentPayload.TYPE)) return;
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new ScentPayload(total, fresh, sh == 1));
        lastSent.put(p.getUUID(), new int[] {total, fresh, sh, now});
    }

    // ------------------------------------------------------------------ events

    private void trigger(ServerPlayer p, MemoryBook b, WitchModel.Event e) {
        ServerLevel lv = (ServerLevel) p.level();
        switch (e) {
            case WHISPER -> lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_NEARBY_CLOSE,
                SoundSource.AMBIENT, 0.5F, 0.6F + rng.nextFloat() * 0.3F);
            case DARK_PULSE -> {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
                lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.7F, 0.8F);
                lv.sendParticles(ParticleTypes.ASH, p.getX(), p.getY() + 1.0, p.getZ(), 30, 2.0, 1.0, 2.0, 0.01);
            }
            case MESSAGE -> {
                p.displayClientMessage(Component.literal(MESSAGES[rng.nextInt(MESSAGES.length)]), true);
                lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.4F, 0.7F);
            }
            case APPARITION_NEAR -> {
                if (!spawnNear(p, lv)) return;
            }
            case APPARITION_VISITED -> {
                MemoryEntry spot = findVisitedSpot(p, b);
                if (spot == null || !spawnAt(p, lv, spot.x + 0.5, spot.z + 0.5)) {
                    if (!spawnNear(p, lv)) return;
                }
            }
        }
        String id = "witch:" + e.name().toLowerCase();
        String dim = MemoryKeys.cleanId(lv.dimension().toString());
        b.recordEvent(id);
        b.learn(MemoryType.EVENT, id, label(e), dim, (int) p.getX(), (int) p.getY(), (int) p.getZ(), true);
    }

    private static String label(WitchModel.Event e) {
        return switch (e) {
            case WHISPER -> "Un susurro sin dueno";
            case DARK_PULSE -> "La oscuridad respiro";
            case MESSAGE -> "Una voz en el aire";
            case APPARITION_NEAR -> "Una sombra te observo";
            case APPARITION_VISITED -> "Una sombra en un lugar conocido";
        };
    }

    /** M2 (adaptation of the canon hand on the heart; harmless): creatures nearby stand still, a heartbeat, the client draws the arms. */
    private void handRises(ServerPlayer p, ServerLevel lv) {
        int dur = PresenceModel.DURATION_TICKS;
        for (net.minecraft.world.entity.LivingEntity e : lv.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(24.0),
                x -> !(x instanceof net.minecraft.world.entity.player.Player) && x.isAlive()))
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, dur + 10, 9, false, false, false));
        lv.playSound(null, p.getX(), p.getY(), p.getZ(), WitchSounds.HEARTBEAT, SoundSource.AMBIENT, 1.0F, 1.0F);
        if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, PresencePayload.TYPE))
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new PresencePayload(dur));
    }

    // ------------------------------------------------------------------ apparitions (the shadow figure)

    private boolean spawnNear(ServerPlayer p, ServerLevel lv) {
        for (int tries = 0; tries < 6; tries++) {
            double side = (rng.nextBoolean() ? 1 : -1) * (70 + rng.nextInt(41)); // periphery, never straight ahead
            double[] o = WitchModel.peripheralOffset(p.getYRot(), side, 12 + rng.nextInt(7));
            if (spawnAt(p, lv, p.getX() + o[0], p.getZ() + o[1])) return true;
        }
        return false;
    }

    private boolean spawnAt(ServerPlayer p, ServerLevel lv, double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int top = (int) p.getY() + 4;
        for (int y = top; y > top - 12; y--) {
            BlockPos pos = new BlockPos(bx, y, bz);
            if (!lv.hasChunkAt(pos)) return false;
            BlockState here = lv.getBlockState(pos), up = lv.getBlockState(pos.above()), below = lv.getBlockState(pos.below());
            if (here.isAir() && up.isAir() && !below.isAir() && below.getFluidState().isEmpty()) {
                double dx = p.getX() - x, dz = p.getZ() - z, len = Math.sqrt(dx * dx + dz * dz);
                if (len < 1.0E-3) return false;
                // hair streams AWAY from the player
                apparitions.put(p.getUUID(), new Apparition(lv, x, y, z, -dx / len, -dz / len,
                    rng.nextDouble() * 6.28, 70 + rng.nextInt(50)));
                lv.playSound(null, x, y, z, SoundEvents.WARDEN_NEARBY_CLOSE, SoundSource.AMBIENT, 0.35F, 0.5F);
                return true;
            }
        }
        return false;
    }

    private MemoryEntry findVisitedSpot(ServerPlayer p, MemoryBook b) {
        String dim = MemoryKeys.cleanId(p.level().dimension().toString());
        MemoryEntry pick = null;
        int seen = 0;
        for (MemoryEntry m : b.memories()) {
            if (!m.hasPos || !m.dim.equals(dim)) continue;
            double dx = m.x - p.getX(), dz = m.z - p.getZ(), d2 = dx * dx + dz * dz;
            if (d2 < 12 * 12 || d2 > 48 * 48) continue;
            if (rng.nextInt(++seen) == 0) pick = m; // uniform choice without allocating a list
        }
        return pick;
    }

    private void tickApparitions(MinecraftServer server) {
        if (apparitions.isEmpty()) return;
        Iterator<Map.Entry<UUID, Apparition>> it = apparitions.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Apparition> en = it.next();
            Apparition a = en.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            try {
                boolean gone = p == null || p.getHealth() <= 0.0F || p.level() != a.level || ++a.age >= a.life;
                if (!gone && a.age > 12) {
                    Vec3 to = new Vec3(a.x - p.getX(), a.y + 1.2 - p.getEyeY(), a.z - p.getZ());
                    if (to.lengthSqr() > 1.0E-4 && p.getLookAngle().dot(to.normalize()) > 0.96) gone = true; // it vanishes when looked at
                }
                if (gone) {
                    a.level.sendParticles(ParticleTypes.SMOKE, a.x, a.y + 1.0, a.z, 25, 0.3, 0.8, 0.3, 0.02);
                    it.remove();
                    continue;
                }
                if (a.age % 2 == 0) {
                    for (double[] o : WitchModel.silhouette(a.age, a.phase, a.awayX, a.awayZ)) {
                        a.level.sendParticles(ParticleTypes.SQUID_INK, a.x + o[0], a.y + o[1], a.z + o[2], 1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
            } catch (Throwable t) {
                System.out.println("[mzcheckpoint] bruja: error en aparicion: " + t);
                it.remove();
            }
        }
    }

    /** Reads (or creates with the defaults) {@code <world>/mzcheckpoint/witch.properties}. Adaptation values only. */
    private static volatile boolean ambientOn;

    private static void loadConfig(MinecraftServer server) {
        java.nio.file.Path f = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
            .resolve("mzcheckpoint").resolve("witch.properties");
        ScentConfig cfg;
        try {
            if (java.nio.file.Files.isRegularFile(f)) {
                cfg = ScentConfig.parse(new String(java.nio.file.Files.readAllBytes(f), java.nio.charset.StandardCharsets.UTF_8));
            } else {
                cfg = ScentConfig.defaults();
                java.nio.file.Files.createDirectories(f.getParent());
                java.nio.file.Files.write(f, cfg.toText().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            System.out.println("[mzcheckpoint] bruja: configuracion ilegible, valores por defecto: " + e);
            cfg = ScentConfig.defaults();
        }
        ScentModel.setFreshHalfLifeMin(cfg.freshHalfLifeMinutes);
        ambientOn = cfg.ambientManifestations;
    }

    private void clear() {
        states.clear();
        presence.clear();
        apparitions.clear();
        lastSent.clear();
    }

    private static void safe(Runnable r) {
        try { r.run(); } catch (Throwable t) { System.out.println("[mzcheckpoint] bruja: error: " + t); }
    }
}
