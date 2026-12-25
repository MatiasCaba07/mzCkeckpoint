package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.BlockJournal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Mueve las esclusas y el ascensor cuando un jugador en barca se queda en una de sus zonas (PriestellaLocks).
 * El estado de una esclusa se lee de sus bloques, asi que un ciclo cortado (cierre del servidor) se completa la proxima vez.
 */
final class PriestellaLockService {
    private PriestellaLockService() {}

    /** Ticks quieto en una zona antes de actuar, y entre pasos de un ciclo. */
    private static final int DWELL = 20, STEP = 20;

    private static final class Visit {
        PriestellaLocks.Spot spot;
        int ticks;
    }

    private static final class Cycle {
        int target, wait;
    }

    private static final Map<UUID, Visit> VISITS = new HashMap<>();
    private static final Map<Integer, Cycle> CYCLES = new HashMap<>();

    static void forget() {
        VISITS.clear();
        CYCLES.clear();
    }

    static void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (!(level.getChunkSource().getGenerator().getBiomeSource() instanceof PriestellaBiomeSource)) return;
        for (ServerPlayer player : level.players()) {
            Entity boat = player.getVehicle();
            PriestellaLocks.Spot spot = boat instanceof AbstractBoat ? PriestellaLocks.spot(boat.getX(), boat.getY(), boat.getZ()) : null;
            if (spot == null) {
                VISITS.remove(player.getUUID());
                continue;
            }
            Visit visit = VISITS.computeIfAbsent(player.getUUID(), k -> new Visit());
            if (!spot.equals(visit.spot)) {
                visit.spot = spot;
                visit.ticks = 0;
            }
            if (++visit.ticks != DWELL) continue;   // una sola vez por visita
            PriestellaLocks.Lock lock = PriestellaLocks.LOCKS.get(spot.lock());
            if (spot.elevator()) lift(level, boat, lock, spot.zone());
            else request(level, spot.lock(), lock, spot.zone());
        }
        CYCLES.entrySet().removeIf(e -> step(level, PriestellaLocks.LOCKS.get(e.getKey()), e.getValue()));
    }

    private static void lift(ServerLevel level, Entity boat, PriestellaLocks.Lock lock, PriestellaLocks.Zone from) {
        double[] to = PriestellaLocks.elevatorTarget(lock, from);
        move(level, boat, new Vec3(boat.getX(), to[0], to[1]));
        sound(level, BlockPos.containing(boat.getX(), to[0], to[1]));
    }

    private static void request(ServerLevel level, int index, PriestellaLocks.Lock lock, PriestellaLocks.Zone zone) {
        if (CYCLES.containsKey(index)) return;
        int current = waterLevel(level, lock);
        boolean lowerOpen = !gate(level, lock.low(), lock.r0()), upperOpen = !gate(level, lock.high(), lock.upperGate());
        int target = switch (zone) {
            case BAJA -> lock.low();
            case ARRIBA -> lock.high();
            // dentro de la camara: al otro lado del que esta abierto
            case CAMARA -> lowerOpen || current < lock.high() && !upperOpen ? lock.high() : lock.low();
        };
        if (zone == PriestellaLocks.Zone.BAJA && lowerOpen || zone == PriestellaLocks.Zone.ARRIBA && upperOpen) return;
        Cycle cycle = new Cycle();
        cycle.target = target;
        CYCLES.put(index, cycle);
    }

    /** Un paso del ciclo: cerrar, mover el agua un bloque, o abrir. Devuelve true al terminar. */
    private static boolean step(ServerLevel level, PriestellaLocks.Lock lock, Cycle cycle) {
        if (--cycle.wait > 0) return false;
        cycle.wait = STEP;
        int current = waterLevel(level, lock);
        boolean lowerOpen = !gate(level, lock.low(), lock.r0()), upperOpen = !gate(level, lock.high(), lock.upperGate());
        if (lowerOpen || upperOpen) {
            boolean arrived = current == cycle.target && (cycle.target == lock.low() ? lowerOpen : upperOpen);
            if (arrived) return true;
            // no se cierra una compuerta con una barca encima
            if (boatOn(level, lock, lock.r0()) || boatOn(level, lock, lock.upperGate())) return false;
            apply(level, PriestellaLocks.state(lock, current, false, false));
        } else if (current != cycle.target) {
            int next = current + Integer.signum(cycle.target - current);
            // al subir, las barcas suben antes que el agua para no quedar sumergidas; al bajar caen solas
            if (next > current)
                for (AbstractBoat boat : level.getEntitiesOfClass(AbstractBoat.class, chamber(lock)))
                    move(level, boat, new Vec3(boat.getX(), next + 1, boat.getZ()));
            apply(level, PriestellaLocks.state(lock, next, false, false));
        } else {
            apply(level, PriestellaLocks.state(lock, current, current == lock.low(), current == lock.high()));
            sound(level, new BlockPos(PriestellaLocks.X0 + 4, current, current == lock.low() ? lock.r0() : lock.upperGate()));
            return true;
        }
        sound(level, new BlockPos(PriestellaLocks.X0 + 4, current, lock.r0() + 5));
        return false;
    }

    private static AABB chamber(PriestellaLocks.Lock lock) {
        return new AABB(PriestellaLocks.X0, lock.bed(), lock.r0() + 1, PriestellaLocks.X1 + 1, lock.high() + 3, lock.upperGate());
    }

    private static boolean boatOn(ServerLevel level, PriestellaLocks.Lock lock, int z) {
        return !level.getEntitiesOfClass(AbstractBoat.class, new AABB(PriestellaLocks.X0, lock.bed(), z, PriestellaLocks.X1 + 1, lock.high() + 3, z + 1)).isEmpty();
    }

    private static int waterLevel(ServerLevel level, PriestellaLocks.Lock lock) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(PriestellaLocks.X0 + 4, lock.high(), lock.r0() + 5);
        while (pos.getY() > lock.low() && !level.getBlockState(pos).is(Blocks.WATER)) pos.setY(pos.getY() - 1);
        return pos.getY();
    }

    private static boolean gate(ServerLevel level, int y, int z) {
        return level.getBlockState(new BlockPos(PriestellaLocks.X0 + 4, y, z)).is(Blocks.DARK_OAK_PLANKS);
    }

    /** Sin avisar a los vecinos (el agua no debe fluir) y sin entrar en el diario de Volver por la Muerte. */
    private static void apply(ServerLevel level, java.util.List<PriestellaLocks.Change> changes) {
        BlockJournal.unrecorded(() -> {
            for (PriestellaLocks.Change c : changes) {
                BlockState state = (switch (c.cell()) {
                    case GATE -> Blocks.DARK_OAK_PLANKS;
                    case WATER -> Blocks.WATER;
                    case AIR -> Blocks.AIR;
                }).defaultBlockState();
                BlockPos pos = new BlockPos(c.x(), c.y(), c.z());
                if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
    }

    private static void move(ServerLevel level, Entity boat, Vec3 to) {
        boat.teleport(new TeleportTransition(level, to, Vec3.ZERO, boat.getYRot(), boat.getXRot(), TeleportTransition.DO_NOTHING));
    }

    private static void sound(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 2.0F, 0.6F);
    }
}
