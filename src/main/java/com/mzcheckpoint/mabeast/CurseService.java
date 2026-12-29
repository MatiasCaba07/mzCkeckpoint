package com.mzcheckpoint.mabeast;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryKeys;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.memory.MemoryType;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelResource;

/**
 * The Wolgarm's curse in the world (M3). Rules: {@link CurseBook} (canon and adaptations documented there and in
 * MABEASTS_M3.md). Saved in {@code <world>/mzcheckpoint/curses.zwc}; rolled back by Return by Death through
 * {@link com.mzcheckpoint.Rewind#addListener}.
 *
 * What the player perceives (on purpose, no HUD marker: in the canon the cursed do not know until it is too late):
 *  - the bite itself shows nothing;
 *  - about half a Minecraft day later, while the caster lives: weakness and hunger, a little magic damage every
 *    10 s per active curse (at most 3 at once), and now and then the caster's distant howl FROM ITS DIRECTION when it is
 *    within hearing range: the way to break the curse is to hunt it down and kill it;
 *  - the first activation is remembered (MemoryBook EVENT "Maldicion de Wolgarm"), so later loops know.
 * Suspended in creative/spectator and in Echidna's Garden (adaptation). Casters never despawn while their curse is bound.
 */
public final class CurseService {
    private CurseService() {}

    private static final int DRAIN_TICKS = 200;
    private static final int SEEN_TICKS = 100;
    private static final int SAVE_TICKS = 1200;
    private static final float DAMAGE_PER_CURSE = 1.0F;
    private static final int MAX_DAMAGING = 3;
    private static final double HOWL_RANGE = 96.0;

    private static CurseBook book = new CurseBook();
    private static Path file;
    private static MinecraftServer server;

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> safe(() -> load(s)));
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> safe(CurseService::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { server = null; file = null; book = new CurseBook(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> safe(() -> tick(s)));
        com.mzcheckpoint.Rewind.addListener((level, owner, checkpointAt) -> {
            if (owner == null || server == null) return;
            int[] r = book.rewind(owner, checkpointAt, now());
            if (r[0] + r[1] > 0) log("Return by Death: maldiciones deshechas=" + r[0] + " devueltas=" + r[1]);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerocurse")
                .requires(src -> (src.getServer() != null && src.getServer().isSingleplayer()) || Commands.hasPermission(Commands.LEVEL_ADMINS).test(src))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    long now = now();
                    List<CurseBook.Curse> bound = book.boundFor(p.getUUID());
                    StringBuilder sb = new StringBuilder("Maldiciones de Wolgarm: " + bound.size());
                    for (CurseBook.Curse c : bound) {
                        long left = CurseBook.ACTIVATION_TICKS - (now - c.appliedAt);
                        sb.append("\n - lanzador ").append(c.caster.toString(), 0, 8)
                          .append(left > 0 ? " | se activa en " + (left / 20) + " s" : " | ACTIVA");
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    return 1;
                }))
                .then(Commands.literal("clear").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    int n = book.clear(p.getUUID());
                    ctx.getSource().sendSuccess(() -> Component.literal("Maldiciones borradas: " + n), false);
                    return 1;
                }))));
    }

    // ------------------------------------------------------------------ hooks from the Wolgarm

    /** A Wolgarm's bite landed on a player. Returns true if a new curse was laid. */
    public static boolean bite(ServerPlayer p, Wolgarm w) {
        if (server == null || p.isCreative() || p.isSpectator()) return false;
        boolean laid = book.bite(p.getUUID(), w.getUUID(), now());
        if (laid) w.setPersistenceRequired();      // the caster must stay in the world: it is the only cure
        return laid;
    }

    public static void casterDied(Wolgarm w) {
        if (server == null) return;
        int n = book.casterDied(w.getUUID(), now());
        if (n > 0) log("un lanzador murio: " + n + " maldicion(es) rota(s)");
    }

    public static void casterSeen(Wolgarm w) { if (server != null) book.casterSeen(w.getUUID(), now()); }

    /** Read-only: does this player carry at least one curse still bound to a living caster? (used by the Encyclopedia) */
    public static boolean isCursed(UUID player) { if (server == null) return false; for (CurseBook.Curse c : book.all()) if (c.player.equals(player) && c.bound()) return true; return false; }

    /** Shared-world Return by Death: this player's curses laid after that moment never happened. */
    /** True once one of the player's curses has activated (before that the victim does not feel anything). For the soul system. */
    public static boolean isCurseActive(UUID player) { return server != null && !book.activeFor(player, now()).isEmpty(); }

    public static void forgetSince(UUID player, long gameTime) { if (server != null) book.forgetSince(player, gameTime); }

    public static boolean isCaster(UUID wolgarm) { return server != null && book.isCaster(wolgarm); }

    // ------------------------------------------------------------------ the drain

    private static long now() { return server == null ? 0L : server.overworld().getGameTime(); }

    private static void tick(MinecraftServer s) {
        if (server == null) return;
        long now = now();
        if (now % DRAIN_TICKS == 0) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) safe(() -> drain(p, now));
        }
        if (now % SAVE_TICKS == 0) { book.prune(now, 24_000L * 30); safe(CurseService::save); }
    }

    private static void drain(ServerPlayer p, long now) {
        if (p.isCreative() || p.isSpectator() || p.isDeadOrDying()) return;
        if (p.level().dimension().equals(com.mzcheckpoint.garden.GardenService.DIM)) return;
        List<CurseBook.Curse> active = book.activeFor(p.getUUID(), now);
        if (active.isEmpty()) return;
        ServerLevel lv = (ServerLevel) p.level();
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DRAIN_TICKS + 40, 0, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, DRAIN_TICKS + 40, 0, false, false, true));
        com.mzcheckpoint.cinematic.DeathContext.markCurse(p);   // solo etiqueta este daño para la cinemática de muerte; no cambia la maldición
        p.hurtServer(lv, lv.damageSources().magic(), DAMAGE_PER_CURSE * Math.min(MAX_DAMAGING, active.size()));
        remember(p, lv);
        // the caster's distant howl, from where it is (only loaded casters in the same dimension, within hearing range)
        if (lv.random.nextInt(3) == 0) {
            for (CurseBook.Curse c : active) {
                Entity e = lv.getEntity(c.caster);
                if (e instanceof Wolgarm w && w.isAlive() && w.distanceToSqr(p) <= HOWL_RANGE * HOWL_RANGE) {
                    lv.playSound(null, w.getX(), w.getY(), w.getZ(), MabeastSounds.WOLGARM_HOWL_FAR, SoundSource.HOSTILE, 3.0F, 0.95F);
                    break;
                }
            }
        }
    }

    private static void remember(ServerPlayer p, ServerLevel lv) {
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b == null || b.current() == null) return;
        String id = "wolgarm_curse";
        b.recordEvent(id);
        b.learn(MemoryType.EVENT, id, "Maldicion de Wolgarm", MemoryKeys.cleanId(lv.dimension().toString()),
            (int) p.getX(), (int) p.getY(), (int) p.getZ(), true);
    }

    // ------------------------------------------------------------------ persistence

    private static void load(MinecraftServer s) {
        server = s;
        file = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("curses.zwc");
        try {
            book = Files.isRegularFile(file) ? CurseBook.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)) : new CurseBook();
        } catch (Exception e) {
            log("archivo ilegible, empiezo vacio: " + e);
            book = new CurseBook();
        }
    }

    private static void save() {
        if (file == null || !book.dirty()) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("curses.zwc.tmp");
            Files.write(tmp, book.write().getBytes(StandardCharsets.UTF_8));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            book.clean();
        } catch (Exception e) {
            log("no se pudo guardar: " + e);
        }
    }

    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }
    private static void log(String s) { System.out.println("[mzcheckpoint] maldicion: " + s); }
}
