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

    private final Map<UUID, ArrayDeque<Checkpoint>> history = new HashMap<>();
    private final Map<UUID, DeathLog> deathLogs = new HashMap<>();
    private final Set<UUID> loopPending = new HashSet<>();
    private final Map<UUID, Integer> noSaveUntilTick = new HashMap<>();
    private final Map<UUID, Job> jobs = new HashMap<>();
    private int tickCounter = 0;

    @Override
    public void onInitialize() {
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
                save(p);
                ctx.getSource().sendSuccess(() -> Component.literal("Checkpoint saved."), false);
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
                ArrayDeque<Checkpoint> h = history.get(id);
                if (h != null && !h.isEmpty()) com.mzcheckpoint.cinematic.RbdService.begin(p, r.loop(), r.quiet(), source);
            }
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive) return; // came back from the End, not a death
            MinecraftServer server = newPlayer.level().getServer();
            server.execute(() -> restore(server, newPlayer));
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
                    ServerLevel level = server.getLevel(j.cp.world().dim);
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

    private void save(ServerPlayer p) {
        // while a restore is still putting blocks back the world is half-way between two states: a checkpoint
        // taken now would freeze that inconsistent world as if it were a good one
        if (jobs.containsKey(p.getUUID())) return;
        ServerLevel level = (ServerLevel) p.level();
        Inventory inv = p.getInventory();
        List<ItemStack> items = new ArrayList<>(inv.getContainerSize());
        for (int i = 0; i < inv.getContainerSize(); i++) items.add(inv.getItem(i).copy());
        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance e : p.getActiveEffects()) effects.add(new MobEffectInstance(e));

        Rewind.WorldSnap world = Rewind.capture(level, p.getX(), p.getY(), p.getZ());
        Rewind.capturePlayer(world, p);
        Checkpoint cp = new Checkpoint(level.dimension(), p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(),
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
            CheckpointPolicy.Pick<Checkpoint> pick = CheckpointPolicy.select(h, loop);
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


