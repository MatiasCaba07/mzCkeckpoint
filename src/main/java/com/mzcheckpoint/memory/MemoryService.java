package com.mzcheckpoint.memory;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Stage 2: remembers cycles and discoveries per player, per world (server side).
 *
 * It is deliberately independent of {@code ZeroCheckpoint}: it only LISTENS to the same Fabric events (death,
 * respawn, join, disconnect) and never changes checkpoint, Return by Death or cinematic state. If anything here
 * throws, it is caught and logged; the checkpoint system keeps working.
 *
 * Files: {@code <world>/mzcheckpoint/memories/<uuid>.zcm}.
 */
public final class MemoryService implements ModInitializer {

    private static final int SAMPLE_TICKS = 20 * 5;      // look at where the player is every 5 s
    private static final int FLUSH_TICKS = 20 * 60;      // write dirty books every 60 s
    /** The checkpoint restore teleports the player a few ticks after respawn (see ZeroCheckpoint.PLAYER_REAPPLY_TICK). */
    private static final int BEGIN_DELAY_TICKS = 12;

    private static MemoryService instance;

    private MemoryStore store;
    private final Map<UUID, MemoryBook> books = new HashMap<>();
    private final Map<UUID, Integer> beginAtTick = new HashMap<>();

    /** The book of an online player, or null (used by later stages: UI, events, progression). */
    public static MemoryBook bookOf(UUID player) {
        return instance == null ? null : instance.books.get(player);
    }

    @Override
    public void onInitialize() {
        instance = this;

        // same rule as ZeroCheckpoint: every world starts and ends with a clean slate (the mod instance outlives worlds)
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            reset();
            try {
                store = new MemoryStore(server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("memories"));
            } catch (Throwable t) {
                log("sin almacenamiento: " + t);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> saveAll());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> safe(() -> onJoin(handler.getPlayer())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> safe(() -> onLeave(handler.getPlayer())));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p) safe(() -> onDeath(p, source));
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive) return; // coming back from the End is not a death
            safe(() -> beginAtTick.put(newPlayer.getUUID(), newPlayer.level().getServer().getTickCount() + BEGIN_DELAY_TICKS));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> safe(() -> onTick(server)));
    }

    // ------------------------------------------------------------------ events

    private void onJoin(ServerPlayer p) {
        if (store == null) return;
        MemoryBook b = store.load(p.getUUID());
        books.put(p.getUUID(), b);
        if (b.current() == null) {
            b.beginCycle(System.currentTimeMillis(), dimOf(p), (int) p.getX(), (int) p.getY(), (int) p.getZ(), false);
        }
        observe(p, b);
    }

    private void onLeave(ServerPlayer p) {
        UUID id = p.getUUID();
        beginAtTick.remove(id);
        MemoryBook b = books.remove(id);
        if (b != null && store != null && b.isDirty()) store.save(id, b);
    }

    private void onDeath(ServerPlayer p, net.minecraft.world.damagesource.DamageSource source) {
        MemoryBook b = books.get(p.getUUID());
        if (b == null) return;
        String cause = source.getMsgId();
        int x = (int) p.getX(), y = (int) p.getY(), z = (int) p.getZ();
        String dim = dimOf(p);
        try { com.mzcheckpoint.divergence.DivergenceService.beforeDeath(p, b); }
        catch (Throwable t) { log("divergencia: " + t); }
        CycleRecord ended = b.endCycleByDeath(System.currentTimeMillis(), dim, x, y, z, cause);
        b.addScentOnDeath();   // the miasma of the Witch of Envy thickens with every return (witch/ScentModel)
        b.learn(MemoryType.DEATH, cause, MemoryKeys.label(cause), dim, x, y, z, true);
        if (source.getEntity() != null) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(source.getEntity().getType()).toString();
            b.learn(MemoryType.CREATURE, id, MemoryKeys.label(id), dim, x, y, z, true);
        }
        // the world will be rewound, but where the player died is something they now know
        b.learn(MemoryType.PLACE, "pos:" + dim + ":" + (x >> 6) + ":" + (z >> 6), null, dim, x, y, z, true);
        if (store != null) store.save(p.getUUID(), b);   // a death is the important moment: write it right away
    }

    private void onTick(MinecraftServer server) {
        int now = server.getTickCount();

        if (!beginAtTick.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> it = beginAtTick.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> e = it.next();
                if (now < e.getValue()) continue;
                it.remove();
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                MemoryBook b = p == null ? null : books.get(e.getKey());
                if (b == null) continue;
                // the player is now where the checkpoint put them
                b.beginCycle(System.currentTimeMillis(), dimOf(p), (int) p.getX(), (int) p.getY(), (int) p.getZ(), true);
                observe(p, b);
            }
        }

        if (now % SAMPLE_TICKS == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                MemoryBook b = books.get(p.getUUID());
                if (b != null && p.getHealth() > 0.0F && b.current() != null) observe(p, b);
            }
        }

        if (now % FLUSH_TICKS == 0) saveAll();
    }

    // ------------------------------------------------------------------ helpers

    /** Learns where the player is: dimension and biome (one memory each, never repeated). */
    private void observe(ServerPlayer p, MemoryBook b) {
        String dim = dimOf(p);
        int x = (int) p.getX(), y = (int) p.getY(), z = (int) p.getZ();
        b.learn(MemoryType.PLACE, "dim:" + dim, MemoryKeys.label(dim), dim, x, y, z, true);
        String biome = MemoryKeys.cleanId(p.level().getBiome(p.blockPosition()).unwrapKey().map(Object::toString).orElse(""));
        if (!biome.isEmpty()) b.learn(MemoryType.PLACE, "biome:" + biome, MemoryKeys.label(biome), dim, x, y, z, true);
    }

    private static String dimOf(ServerPlayer p) {
        return MemoryKeys.cleanId(p.level().dimension().toString());
    }

    private void saveAll() {
        if (store == null) return;
        for (Map.Entry<UUID, MemoryBook> e : books.entrySet()) {
            if (e.getValue().isDirty()) store.save(e.getKey(), e.getValue());
        }
    }

    private void reset() {
        books.clear();
        beginAtTick.clear();
        store = null;
    }

    private static void safe(Runnable r) {
        try { r.run(); } catch (Throwable t) { log("error: " + t); }
    }

    private static void log(String s) { System.out.println("[mzcheckpoint] memorias: " + s); }
}
