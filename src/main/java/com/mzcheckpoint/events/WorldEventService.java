package com.mzcheckpoint.events;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import com.mzcheckpoint.events.WorldEventBook.Ctx;
import com.mzcheckpoint.events.WorldEventBook.Kind;
import com.mzcheckpoint.mabeast.BlackWingedRat;
import com.mzcheckpoint.mabeast.MabeastEntities;
import com.mzcheckpoint.mabeast.MabeastSounds;
import com.mzcheckpoint.mabeast.PackHunt;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.witch.ShadowFigure;
import com.mzcheckpoint.witch.WitchEntities;
import com.mzcheckpoint.witch.WitchSounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Mth;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Dynamic world events (M4). Rules, budgets, memory and rollback: {@link WorldEventBook} (documented in EVENTOS_M4.md).
 * Every 10 s each survival player in the Overworld, away from the Sanctuary, is evaluated against the director: nothing
 * happens without a reason (Witch scent level, hour, biome), a budget and a cooldown. Per player, so multiplayer is fair.
 * Return by Death forgets the events (and the calm) that came after the checkpoint, through {@link com.mzcheckpoint.Rewind#addListener}.
 * The omen -> pack escalation is a transient timer: a restart in that minute loses it, which is harmless.
 */
public final class WorldEventService {
    private WorldEventService() {}

    private static final int CHECK_TICKS = 200, SAVE_TICKS = 1200;
    private static final double SANCTUARY_CLEAR = 96.0;

    private enum Step { ANSWER_HOWL, PACK }
    private record Pending(UUID player, Step step, long due, double x, double z) {}

    private static WorldEventBook book = new WorldEventBook();
    private static final List<Pending> pending = new ArrayList<>();
    private static final Random rng = new Random();
    private static Path file;
    private static MinecraftServer server;

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> safe(() -> load(s)));
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> safe(WorldEventService::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { server = null; file = null; book = new WorldEventBook(); pending.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> safe(() -> tick(s)));
        com.mzcheckpoint.Rewind.addListener((level, owner, checkpointAt) -> {
            if (owner == null || server == null) return;
            pending.removeIf(p -> p.player().equals(owner));
            int n = book.rewind(owner, checkpointAt);
            if (n > 0) log("Return by Death: " + n + " rastro(s) deshecho(s)");
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zeroevento")
                .requires(src -> (src.getServer() != null && src.getServer().isSingleplayer()) || Commands.hasPermission(Commands.LEVEL_ADMINS).test(src))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    long now = now();
                    StringBuilder sb = new StringBuilder("Eventos del mundo (tu historial, " + book.historyOf(p.getUUID()).size() + "):");
                    for (WorldEventBook.Entry e : book.historyOf(p.getUUID())) sb.append("\n - ").append(e.kind()).append(" hace ").append((now - e.at()) / 1200).append(" min");
                    sb.append("\nZonas de calma: ").append(book.calmCount()).append(book.calmAt(p.getX(), p.getZ(), now) ? " (estas en una)" : "");
                    ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    return 1;
                }))
                .then(Commands.literal("fire").then(Commands.argument("tipo", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    Kind k;
                    try { k = Kind.valueOf(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "tipo").toUpperCase()); }
                    catch (IllegalArgumentException e) { ctx.getSource().sendFailure(Component.literal("Tipos: omen_howl, watcher, stalking_pack, shadow_crossing, distant_silhouette, vanishing_presence")); return 0; }
                    execute(p, k, now(), false);
                    return 1;
                })))
                .then(Commands.literal("clear").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    book.clear(p.getUUID()); pending.removeIf(x -> x.player().equals(p.getUUID()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Historial de eventos borrado."), false);
                    return 1;
                }))));
    }

    /** A pack leader was killed: the forest quiets down around that place for a day (persistent consequence). */
    public static void leaderSlain(ServerLevel sl, BlockPos at) {
        if (server == null || !sl.dimension().equals(Level.OVERWORLD)) return;
        book.calm(at.getX(), at.getZ(), now());
    }

    // ------------------------------------------------------------------ director

    private static long now() { return server == null ? 0L : server.overworld().getGameTime(); }

    private static void tick(MinecraftServer s) {
        if (server == null) return;
        long now = now();
        if (!pending.isEmpty()) runPending(s, now);
        if (now % CHECK_TICKS == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) safe(() -> evaluate(p, now));
        if (now % SAVE_TICKS == 0) { book.prune(now); safe(WorldEventService::save); }
    }

    private static boolean eligible(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || p.isDeadOrDying() || !p.level().dimension().equals(Level.OVERWORLD)) return false;
        try {
            BlockPos l = com.mzcheckpoint.structure.StructureService.lecternPos();
            if (l != null && Math.hypot(l.getX() - p.getX(), l.getZ() - p.getZ()) < SANCTUARY_CLEAR) return false;
        } catch (RuntimeException ignored) { }
        return true;
    }

    private static Ctx ctxOf(ServerPlayer p, MemoryBook b, long now) {
        ServerLevel lv = (ServerLevel) p.level();
        long t = lv.getDayTime() % 24000L;
        var biome = lv.getBiome(p.blockPosition());
        boolean forest = biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA);
        boolean hostile = !lv.getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(24.0), m -> m.isAlive()).isEmpty();
        return new Ctx(com.mzcheckpoint.witch.WitchModel.levelOf(b.scent()), t >= 13000L && t <= 23000L, forest, hostile,
            book.calmAt(p.getX(), p.getZ(), now), p.getHealth());
    }

    private static void evaluate(ServerPlayer p, long now) {
        if (!eligible(p)) return;
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b == null) return;
        Kind k = book.decide(p.getUUID(), ctxOf(p, b, now), now, rng);
        if (k != null) execute(p, k, now, true);
    }

    // ------------------------------------------------------------------ the events

    private static void execute(ServerPlayer p, Kind k, long now, boolean natural) {
        ServerLevel lv = (ServerLevel) p.level();
        switch (k) {
            case OMEN_HOWL -> {
                double ang = rng.nextDouble() * Math.PI * 2;
                howl(lv, p.getX() + Math.cos(ang) * 55, p.getY(), p.getZ() + Math.sin(ang) * 55, 0.9F);
                double ang2 = ang + Math.toRadians(70 + rng.nextInt(50)) * (rng.nextBoolean() ? 1 : -1);
                pending.add(new Pending(p.getUUID(), Step.ANSWER_HOWL, now + 70 + rng.nextInt(60), p.getX() + Math.cos(ang2) * 70, p.getZ() + Math.sin(ang2) * 70));
                if (natural) pending.add(new Pending(p.getUUID(), Step.PACK, now + WorldEventBook.ESCALATION_MIN + rng.nextInt((int) (WorldEventBook.ESCALATION_MAX - WorldEventBook.ESCALATION_MIN)), 0, 0));
            }
            case WATCHER -> {
                BlockPos spot = PackHunt.findSpot(lv, p, 28, 40, 16.0);
                if (spot == null) return;
                BlackWingedRat rat = new BlackWingedRat(MabeastEntities.RAT, lv);
                rat.setPos(spot.getX() + 0.5, spot.getY() + 1, spot.getZ() + 0.5);
                lv.addFreshEntity(rat);
                // the rat reports: a while later a howl answers from far away (adaptation); the pack may follow on its own via escalation
                double a3 = rng.nextDouble() * Math.PI * 2;
                pending.add(new Pending(p.getUUID(), Step.ANSWER_HOWL, now + 300 + rng.nextInt(240), p.getX() + Math.cos(a3) * 65, p.getZ() + Math.sin(a3) * 65));
                if (natural) pending.add(new Pending(p.getUUID(), Step.PACK, now + 1200 + rng.nextInt(1800), 0, 0));
            }
            case STALKING_PACK -> {
                if (PackHunt.spawnStalkingPack(lv, p, 1 + rng.nextInt(2)) == 0) return;
            }
            case SHADOW_CROSSING, DISTANT_SILHOUETTE, VANISHING_PRESENCE -> { if (!spawnShadow(lv, p, k)) return; }
        }
        book.record(p.getUUID(), k, now);
        log((natural ? "" : "(manual) ") + p.getName().getString() + ": " + k);
    }

    /** One shadow per player at a time. Geometry relative to the player's look direction; the figure drives itself (ShadowFigure). */
    private static boolean spawnShadow(ServerLevel lv, ServerPlayer p, Kind k) {
        if (!lv.getEntitiesOfClass(ShadowFigure.class, p.getBoundingBox().inflate(160.0), f -> f.ownerId() == p.getId()).isEmpty()) return false;
        double yaw = Math.toRadians(p.getYRot());
        double lx = -Math.sin(yaw), lz = Math.cos(yaw);                       // horizontal look direction
        double x, z, dx = 0, dz = 0; int life; ShadowFigure.Mode mode;
        switch (k) {
            case SHADOW_CROSSING -> {
                double sign = rng.nextBoolean() ? 1 : -1, cx = p.getX() + lx * 38, cz = p.getZ() + lz * 38;
                x = cx - (-lz) * 15 * sign; z = cz - lx * 15 * sign;           // start 15 blocks to one side of the point 38 ahead
                dx = (-lz) * sign * ShadowFigure.RUN_SPEED; dz = lx * sign * ShadowFigure.RUN_SPEED;
                life = 82; mode = ShadowFigure.Mode.CROSSING;
            }
            case DISTANT_SILHOUETTE -> {
                double a = yaw + Math.toRadians(rng.nextInt(120) - 60), d = 55 + rng.nextInt(20);
                x = p.getX() - Math.sin(a) * d; z = p.getZ() + Math.cos(a) * d;
                life = 500; mode = ShadowFigure.Mode.SILHOUETTE;
            }
            default -> {
                double a = yaw + Math.toRadians((110 + rng.nextInt(70)) * (rng.nextBoolean() ? 1 : -1)), d = 20 + rng.nextInt(7);
                x = p.getX() - Math.sin(a) * d; z = p.getZ() + Math.cos(a) * d;
                life = 900; mode = ShadowFigure.Mode.VANISHING;
            }
        }
        BlockPos bp = BlockPos.containing(x, 64, z);
        if (!lv.hasChunkAt(bp)) return false;
        int y = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        if (Math.abs(y - p.getY()) > 12) return false;
        ShadowFigure f = new ShadowFigure(WitchEntities.SHADOW_FIGURE, lv);
        f.setPos(x, y, z);
        f.start(p, mode, dx, dz, life);
        if (!lv.addFreshEntity(f)) return false;
        if (k == Kind.VANISHING_PRESENCE && ServerPlayNetworking.canSend(p, com.mzcheckpoint.witch.PresencePayload.TYPE))   // the world holds its breath first
            lv.playSound(null, p.getX(), p.getY(), p.getZ(), WitchSounds.SHADOW_HUSH, SoundSource.AMBIENT, 0.6F, 1.0F);
        return true;
    }

    private static void howl(ServerLevel lv, double x, double y, double z, float pitch) {
        lv.playSound(null, x, y, z, MabeastSounds.WOLGARM_HOWL_FAR, SoundSource.HOSTILE, 6.0F, pitch);   // server only sends within 16*volume blocks: 96 covers the 55-70 block distances
    }

    private static void runPending(MinecraftServer s, long now) {
        for (Iterator<Pending> it = pending.iterator(); it.hasNext();) {
            Pending e = it.next();
            if (now < e.due()) continue;
            it.remove();
            ServerPlayer p = s.getPlayerList().getPlayer(e.player());
            if (p == null || !eligible(p)) continue;
            ServerLevel lv = (ServerLevel) p.level();
            if (e.step() == Step.ANSWER_HOWL) {
                howl(lv, e.x(), p.getY(), e.z(), 1.1F);                       // the answering howl, from another direction and a little higher
            } else {
                MemoryBook b = MemoryService.bookOf(p.getUUID());
                if (b != null && book.escalates(p.getUUID(), ctxOf(p, b, now), now, rng)) execute(p, Kind.STALKING_PACK, now, true);
            }
        }
    }

    // ------------------------------------------------------------------ persistence

    private static void load(MinecraftServer s) {
        server = s;
        file = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("events.zwe");
        try { book = Files.isRegularFile(file) ? WorldEventBook.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)) : new WorldEventBook(); }
        catch (Exception e) { log("archivo ilegible, empiezo vacio: " + e); book = new WorldEventBook(); }
    }

    private static void save() {
        if (file == null || !book.dirty()) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("events.zwe.tmp");
            Files.write(tmp, book.write().getBytes(StandardCharsets.UTF_8));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            book.clean();
        } catch (Exception e) { log("no se pudo guardar: " + e); }
    }

    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }
    private static void log(String s) { System.out.println("[mzcheckpoint] eventos: " + s); }
}
