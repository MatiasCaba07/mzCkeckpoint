package com.mzcheckpoint;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Zero Checkpoint 2.0 (server side).
 *
 * The player really dies (so Respawn Recap plays). When the client asks to respawn we go back in time to the
 * last checkpoint: position, inventory, XP, health, hunger, effects, blocks (+ chest contents), mobs,
 * dropped items, time of day and weather.
 *
 * Death loop (see DeathLog): the newest checkpoint is a trap, so we go one checkpoint further back each time
 * (see CheckpointPolicy) and forget the newer one; the history is never cleared.
 * The chime / animation sounds are handled by the client classes (ClientPolicy, ReplayGuard, SfxPlayer).
 *
 * SHARED WORLD (two or more players connected): nothing of the world is rewound, because the block journal and the
 * entity snapshot cannot tell whose changes they are undoing. The dead player only goes back to a saved position, keeps
 * inventory and XP, and drops nothing. See docs/arco1/RETURN_BY_DEATH_MODOS.md.
 */
public class ZeroCheckpoint implements ModInitializer {

    public static final String MOD_ID = "mzcheckpoint";
    private static final int AUTO_INTERVAL_TICKS = 20 * 60;
    private static final int HISTORY_SIZE = 10;
    private static final int NO_AUTOSAVE_AFTER_RESPAWN_TICKS = 20 * 30;
    /** Max time per tick spent putting blocks back. */
    private static final long BLOCK_BUDGET_NS = 10_000_000L;
    /** Ticks to wait after the respawn before touching entities (blocks must be back first). */
    private static final int ENTITY_DELAY_TICKS = 10;
    private static final int PLAYER_REAPPLY_TICK = 3;
    private static final int GIVE_UP_TICKS = 200;

    public static Identifier LOOP_BREAK_ID;

    private record Checkpoint(ResourceKey<Level> dim, double x, double y, double z, float yRot, float xRot,
                              List<ItemStack> items, int xpLevel, float xpProgress, int xpTotal,
                              float health, int food, float saturation, List<MobEffectInstance> effects,
                              Rewind.WorldSnap world) {}

    private static final class Job {
        final UUID player;
        final Checkpoint cp;
        List<BlockJournal.Op> ops;
        int idx, age, waited;
        boolean entitiesDone, playerReapplied;
        boolean playerReappliedSuccess;
        Job(UUID player, Checkpoint cp) { this.player = player; this.cp = cp; }
    }

    /** Shared world: only where to stand again. */
    private record SafePoint(ResourceKey<Level> dim, double x, double y, double z, float yRot, float xRot, long gameTime) {}

    private static ZeroCheckpoint instance;

    private final Map<UUID, ArrayDeque<Checkpoint>> history = new HashMap<>();
    private final Map<UUID, ArrayDeque<SafePoint>> safePoints = new HashMap<>();
    /** Players who died in a shared world and are waiting to respawn (their belongings were not dropped). */
    private final Set<UUID> sharedDeaths = new HashSet<>();
    private boolean shared = false;
    private final Map<UUID, DeathLog> deathLogs = new HashMap<>();
    private final Set<UUID> loopPending = new HashSet<>();
    private final Map<UUID, Integer> noSaveUntilTick = new HashMap<>();
    private final Map<UUID, Job> jobs = new HashMap<>();
    private int tickCounter = 0;

    @Override
    public void onInitialize() {
        instance = this;
        PayloadTypeRegistry.playS2C().register(
            RestoreDonePayload.TYPE,
            RestoreDonePayload.CODEC
        );

        register("death_chime");
        register("loop_break");
        LOOP_BREAK_ID = Identifier.fromNamespaceAndPath(MOD_ID, "loop_break");

        // All state lives in this (single) mod instance, which survives from one world to the next inside the same
        // game session: start and end every world with a clean slate, or the checkpoints, the death log and the
        // tick-based "no autosave" deadlines of the previous world leak into the next one.
        ServerLifecycleEvents.SERVER_STARTING.register(server -> resetState());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> resetState());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            refreshMode(server, handler.getPlayer());
            if (safeToSave(handler.getPlayer())) save(handler.getPlayer());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            loopPending.remove(handler.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("checkpoint").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                if (jobs.containsKey(p.getUUID())) {
                    ctx.getSource().sendFailure(Component.literal("A restore is still in progress; try again in a moment."));
                    return 0;
                }
                if (CheckpointLock.locked()) {
                    ctx.getSource().sendFailure(Component.literal("No puedes guardar un checkpoint durante este combate."));
                    return 0;
                }
                save(p);
                boolean only = shared;
                ctx.getSource().sendSuccess(() -> Component.literal(only
                        ? "Punto de regreso guardado. Con varios jugadores el mundo no retrocede." : "Checkpoint saved."), false);
                return 1;
            })));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p) {
                UUID id = p.getUUID();

                DeathLog.Result r = deathLogs.computeIfAbsent(
                    id, k -> new DeathLog()
                ).record(System.currentTimeMillis());

                if (r.loop()) {
                    loopPending.add(id);
                }

                // cinematic only when there is something to return to
                ArrayDeque<?> h = sharedDeaths.contains(id) ? safePoints.get(id) : history.get(id);
                if (h != null && !h.isEmpty()) com.mzcheckpoint.cinematic.RbdService.begin(p, r.loop(), r.quiet(), source);
            }
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive) return; // came back from the End, not a death
            MinecraftServer server = newPlayer.level().getServer();
            boolean sharedDeath = sharedDeaths.remove(newPlayer.getUUID());
            // also covers a restart while on the death screen: after a normal death the old inventory is already empty
            keepInventory(oldPlayer, newPlayer, sharedDeath);
            server.execute(() -> {
                refreshMode(server, null);
                if (sharedDeath || shared) returnShared(server, newPlayer);
                else restore(server, newPlayer);
            });
        });

        // opening a chest, furnace...: remember its contents (taking items out is not a block change)
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            try {
                if (world instanceof ServerLevel sl && !player.isSpectator()) {
                    BlockPos pos = hit.getBlockPos();
                    if (sl.getBlockEntity(pos) != null) {
                        BlockJournal.touch(sl, pos);
                        // the other half of a double chest
                        var block = sl.getBlockState(pos).getBlock();
                        for (BlockPos n : new BlockPos[] {pos.north(), pos.south(), pos.east(), pos.west()}) {
                            if (sl.getBlockState(n).is(block)) BlockJournal.touch(sl, n);
                        }
                    }
                }
            } catch (Throwable t) {
                System.out.println("[mzcheckpoint] touch: " + t);
            }
            return InteractionResult.PASS;
        });
    }

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static boolean safeToSave(ServerPlayer p) {
        try {
            return p.getHealth() > 0.0F;
        } catch (Throwable t) {
            return true;
        }
    }

    // ------------------------------------------------------------------ tick

    private void onServerTick(MinecraftServer server) {
        refreshMode(server, null);
        tickJobs(server);
        if (++tickCounter < AUTO_INTERVAL_TICKS) return;
        tickCounter = 0;
        int now = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Integer until = noSaveUntilTick.get(p.getUUID());
            if ((until != null && now < until) || jobs.containsKey(p.getUUID()) || !safeToSave(p)) continue;
            save(p);
        }
    }

    private static void sendRestoreDone(ServerPlayer player, boolean success) {
        if (ServerPlayNetworking.canSend(player, RestoreDonePayload.TYPE)) {
            ServerPlayNetworking.send(player, new RestoreDonePayload(success));
        }
    }

    private void tickJobs(MinecraftServer server) {
        if (jobs.isEmpty()) return;
        Iterator<Job> it = jobs.values().iterator();
        while (it.hasNext()) {
            Job j = it.next();
            try {
                ServerPlayer p = server.getPlayerList().getPlayer(j.player);
                if (p == null) {
                    if (++j.waited > GIVE_UP_TICKS) it.remove();
                    continue;
                }
                j.age++;
                if (!j.playerReapplied && j.age >= PLAYER_REAPPLY_TICK) {
                    j.playerReapplied = true;
                    j.playerReappliedSuccess = applyPlayer(p, j.cp); // respawn code may have reset health / effects meanwhile
                }
                if (j.ops != null && j.idx < j.ops.size()) {
                    j.idx += BlockJournal.apply(j.ops, j.idx, BLOCK_BUDGET_NS);
                    if (j.idx >= j.ops.size()) System.out.println("[mzcheckpoint] bloques revertidos (" + j.ops.size() + ")");
                }
                boolean blocksDone = j.ops == null || j.idx >= j.ops.size();
                if (!j.entitiesDone && blocksDone && j.age >= ENTITY_DELAY_TICKS) {
                    j.entitiesDone = true;
                    ServerLevel level = shared ? null : server.getLevel(j.cp.world().dim);   // someone joined meanwhile
                    if (level != null) Rewind.restoreEntities(level, j.cp.world());
                }
                if (blocksDone && j.entitiesDone && j.playerReapplied) {
                    sendRestoreDone(p, j.playerReappliedSuccess);
                    com.mzcheckpoint.cinematic.RbdService.restored(p);
                    it.remove();
                }
            } catch (Throwable t) {
                System.out.println("[mzcheckpoint] error restaurando: " + t);
                t.printStackTrace();

                ServerPlayer failedPlayer =
                    server.getPlayerList().getPlayer(j.player);
                if (failedPlayer != null) {
                    sendRestoreDone(failedPlayer, false);
                }
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------ save

    /**
     * A story checkpoint: the usual one, but the return position is the given one (where the scene must restart),
     * not where the player stands. False when nothing could be saved. No new state: RbdProbe reads the fields.
     */
    public static boolean anchor(ServerPlayer p, double x, double y, double z, float yRot, float xRot) {
        if (instance == null || instance.jobs.containsKey(p.getUUID()) || CheckpointLock.locked()) return false;
        instance.save(p, x, y, z, yRot, xRot);
        return true;
    }

    private void save(ServerPlayer p) {
        save(p, p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
    }

    private void save(ServerPlayer p, double x, double y, double z, float yRot, float xRot) {
        // while a restore is still putting blocks back the world is half-way between two states: a checkpoint
        // taken now would freeze that inconsistent world as if it were a good one
        if (jobs.containsKey(p.getUUID()) || CheckpointLock.locked()) return;
        ServerLevel level = (ServerLevel) p.level();
        if (shared) {
            CheckpointPolicy.push(safePoints.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>()),
                    new SafePoint(level.dimension(), x, y, z, yRot, xRot,
                            level.getServer().overworld().getGameTime()), HISTORY_SIZE);
            return;
        }
        Inventory inv = p.getInventory();
        List<ItemStack> items = new ArrayList<>(inv.getContainerSize());
        for (int i = 0; i < inv.getContainerSize(); i++) items.add(inv.getItem(i).copy());
        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance e : p.getActiveEffects()) effects.add(new MobEffectInstance(e));

        Rewind.WorldSnap world = Rewind.capture(level, x, y, z);
        Rewind.capturePlayer(world, p);
        Checkpoint cp = new Checkpoint(level.dimension(), x, y, z, yRot, xRot,
                items, p.experienceLevel, p.experienceProgress, p.totalExperience,
                p.getHealth(), p.getFoodData().getFoodLevel(), p.getFoodData().getSaturationLevel(), effects, world);

        ArrayDeque<Checkpoint> h = history.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        CheckpointPolicy.push(h, cp, HISTORY_SIZE);

        List<BlockJournal.Seg> keep = new ArrayList<>();
        for (ArrayDeque<Checkpoint> d : history.values()) for (Checkpoint c : d) keep.add(c.world().seg);
        BlockJournal.prune(keep);

        System.out.println("[mzcheckpoint] checkpoint guardado (" + h.size() + ") en " + (int) p.getX() + " " + (int) p.getY()
                + " " + (int) p.getZ() + " | mobs=" + world.mobs.size() + " items=" + world.items.size()
                + " diario=" + BlockJournal.totalEntries());
    }

    // ------------------------------------------------------------------ restore

    private void resetState() {
        history.clear();
        safePoints.clear();
        sharedDeaths.clear();
        shared = false;
        CheckpointLock.clear();
        deathLogs.clear();
        loopPending.clear();
        noSaveUntilTick.clear();
        jobs.clear();
        tickCounter = 0;
        BlockJournal.reset();
    }

    /**
     * The player died again while the previous restore was still putting blocks back. Those operations were
     * already taken out of the journal, so dropping the job would leave the blocks wrong for good: finish them
     * now, before the new restore reads the journal.
     */
    private void finishPendingBlocks(UUID id) {
        Job old = jobs.remove(id);
        if (old == null || old.ops == null || old.idx >= old.ops.size()) return;
        int left = old.ops.size() - old.idx;
        while (old.idx < old.ops.size()) old.idx += BlockJournal.apply(old.ops, old.idx, BLOCK_BUDGET_NS);
        System.out.println("[mzcheckpoint] restauracion anterior sin terminar: " + left + " bloques revertidos de golpe");
    }

    private void restore(MinecraftServer server, ServerPlayer p) {
        UUID id = p.getUUID();
        boolean loop = loopPending.remove(id);

        try {
            finishPendingBlocks(id);

            ArrayDeque<Checkpoint> h = history.get(id);
            int before = h == null ? 0 : h.size();
            CheckpointPolicy.Pick<Checkpoint> pick = CheckpointPolicy.select(h, loop && !CheckpointLock.locked());
            if (loop) {
                System.out.println("[mzcheckpoint] bucle de muertes: "
                    + (pick == null ? "no hay checkpoints"
                       : pick.steppedBack() ? "un checkpoint hacia atras (" + before + " -> " + h.size() + ")"
                       : "no hay un checkpoint mas antiguo, se repite el mas viejo"));
            }

            Checkpoint cp = pick == null ? null : pick.cp();
            ServerLevel level = cp == null ? null : server.getLevel(cp.dim());

            if (level != null) {
                p.clearFire();
                p.setDeltaMovement(Vec3.ZERO);
                p.hurtMarked = true;

                p.teleportTo(
                    level,
                    cp.x(), cp.y(), cp.z(),
                    Set.of(),
                    cp.yRot(),
                    cp.xRot(),
                    true
                );

                applyPlayer(p, cp);
                Rewind.restorePlayer(cp.world(), p);
                Rewind.restoreTimeAndWeather(server, cp.world());

                Job job = new Job(id, cp);

                if (BlockJournal.has(cp.world().seg)) {
                    job.ops = BlockJournal.takeRevert(cp.world().seg);
                    System.out.println("[mzcheckpoint] revirtiendo "
                        + job.ops.size() + " bloques...");
                } else {
                    System.out.println("[mzcheckpoint] el diario de ese checkpoint ya no existe: no se revierten bloques");
                }

                jobs.put(id, job);

                System.out.println("[mzcheckpoint] restaurado en "
                    + (int) cp.x() + " " + (int) cp.y() + " " + (int) cp.z()
                    + (loop ? " (bucle)" : "") + " | checkpoints=" + h.size());
            }
        } catch (Throwable t) {
            // never leave the client waiting for an answer that will not come
            System.out.println("[mzcheckpoint] error al restaurar: " + t);
            t.printStackTrace();
        }

        if (!jobs.containsKey(id)) {
            sendRestoreDone(p, false);
        }

        noSaveUntilTick.put(
            id,
            server.getTickCount() + NO_AUTOSAVE_AFTER_RESPAWN_TICKS
        );
    }

    // ------------------------------------------------------------------ for timed events (server thread)

    /** Saves a checkpoint for everyone and then forbids new ones until {@link CheckpointLock#unlock(String)}. */
    public static void anchorAndLock(MinecraftServer server, String reason) {
        ZeroCheckpoint z = instance;
        if (z != null && !CheckpointLock.locked())
            for (ServerPlayer p : server.getPlayerList().getPlayers()) if (safeToSave(p)) z.save(p);
        CheckpointLock.lock(reason);
    }

    // ------------------------------------------------------------------ shared world

    /** Switches between the individual cycle and the shared world as players come and go. */
    private void refreshMode(MinecraftServer server, ServerPlayer joining) {
        int n = server.getPlayerList().getPlayers().size();
        if (joining != null && !server.getPlayerList().getPlayers().contains(joining)) n++;
        boolean now = n >= 2;
        if (now == shared) return;
        shared = now;
        if (now) {
            // the old cycle cannot be restored any more without undoing what the newcomer does from here on
            for (Job j : jobs.values()) {                       // a restore in course: finish its blocks now
                while (j.ops != null && j.idx < j.ops.size()) j.idx += BlockJournal.apply(j.ops, j.idx, BLOCK_BUDGET_NS);
            }
            history.clear();
            BlockJournal.reset();
            System.out.println("[mzcheckpoint] mundo compartido: Return by Death ya no revierte el mundo");
        } else {
            safePoints.clear();
            System.out.println("[mzcheckpoint] un solo jugador: vuelve el ciclo individual");
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p != joining && safeToSave(p)) save(p);
    }

    /** Called (mixin) when a player dies: true = shared world, so nothing may be dropped. */
    public static boolean keepBelongings(ServerPlayer p) {
        ZeroCheckpoint z = instance;
        if (z == null || p.level().getServer() == null) return false;
        z.refreshMode(p.level().getServer(), null);
        if (!z.shared) return false;
        z.sharedDeaths.add(p.getUUID());
        return true;
    }

    private static void keepInventory(ServerPlayer from, ServerPlayer to, boolean withXp) {
        try {
            Inventory a = from.getInventory(), b = to.getInventory();
            for (int i = 0; i < a.getContainerSize() && i < b.getContainerSize(); i++) {
                if (!a.getItem(i).isEmpty() && b.getItem(i).isEmpty()) b.setItem(i, a.getItem(i).copy());
            }
            if (withXp) {
                to.experienceLevel = from.experienceLevel;
                to.experienceProgress = from.experienceProgress;
                to.totalExperience = from.totalExperience;
            }
            to.inventoryMenu.broadcastChanges();
        } catch (Throwable t) {
            System.out.println("[mzcheckpoint] no se pudo conservar el inventario: " + t);
        }
    }

    /** Shared world: move the dead player back to a safe point. Blocks, entities, time and other players are untouched. */
    private void returnShared(MinecraftServer server, ServerPlayer p) {
        UUID id = p.getUUID();
        boolean loop = loopPending.remove(id);
        boolean moved = false;
        try {
            ArrayDeque<SafePoint> h = safePoints.get(id);
            CheckpointPolicy.Pick<SafePoint> pick = CheckpointPolicy.select(h, loop && !CheckpointLock.locked());
            // a loop with nothing older left: stay at the normal respawn point, because the danger was not rewound
            boolean trapped = loop && !CheckpointLock.locked() && pick != null && !pick.steppedBack();
            ServerLevel level = pick == null || trapped ? null : server.getLevel(pick.cp().dim());
            if (level != null) {
                SafePoint s = pick.cp();
                p.teleportTo(level, s.x(), s.y(), s.z(), Set.of(), s.yRot(), s.xRot(), true);
                com.mzcheckpoint.mabeast.CurseService.forgetSince(id, s.gameTime());
                moved = true;
            }
        } catch (Throwable t) {
            System.out.println("[mzcheckpoint] error al volver (mundo compartido): " + t);
        }
        sendRestoreDone(p, moved);
        if (moved) com.mzcheckpoint.cinematic.RbdService.restored(p);
        if (!shared && safeToSave(p)) save(p);      // the others left while this player was dead: start a new cycle now
        noSaveUntilTick.put(id, server.getTickCount() + NO_AUTOSAVE_AFTER_RESPAWN_TICKS);
    }

    /** Inventory, XP, health, hunger, effects. */
    private static boolean applyPlayer(ServerPlayer p, Checkpoint cp) {
        try {
            Inventory inv = p.getInventory();
            inv.clearContent();
            for (int i = 0; i < inv.getContainerSize() && i < cp.items().size(); i++) {
                inv.setItem(i, cp.items().get(i).copy());
            }
            p.experienceLevel = cp.xpLevel();
            p.experienceProgress = cp.xpProgress();
            p.totalExperience = cp.xpTotal();
            p.removeAllEffects();
            for (MobEffectInstance e : cp.effects()) p.addEffect(new MobEffectInstance(e));
            p.getFoodData().setFoodLevel(cp.food() <= 0 ? 20 : cp.food());
            p.getFoodData().setSaturation(cp.saturation());
            p.setHealth(Math.max(1.0F, Math.min(p.getMaxHealth(), cp.health() <= 0.0F ? p.getMaxHealth() : cp.health())));
            p.clearFire();
            p.inventoryMenu.broadcastChanges();
            return true;
        } catch (Throwable t) {
            System.out.println("[mzcheckpoint] error restaurando al jugador: " + t);
            return false;
        }
    }
}


