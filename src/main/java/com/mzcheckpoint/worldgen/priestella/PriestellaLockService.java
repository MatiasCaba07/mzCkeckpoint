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
 * Mueve las esclusas cuando un jugador en barca se queda en una de sus zonas (PriestellaLocks).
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
    /** Clave: via * 4 + escalon. */
    private static final Map<Integer, Cycle> CYCLES = new HashMap<>();

    static void forget() {
        VISITS.clear();
        CYCLES.clear();
    }

    /** Centro de la ciudad en el mundo abierto; se fija en cada tick antes de usarlo. */
    private static PriestellaSite.Origin origin = new PriestellaSite.Origin(0, 0);

    static void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();
        PriestellaSite.Origin site = PriestellaSite.origin(server);
        if (site == null) return;
        origin = site;
        for (ServerPlayer player : level.players()) {
            Entity boat = player.getVehicle();
            PriestellaLocks.Spot spot = null;
            PriestellaFrame frame = PriestellaFrame.SUR;
            if (boat instanceof AbstractBoat) {
                double bx = boat.getX() - site.x(), bz = boat.getZ() - site.z();   // relativo al centro de la ciudad
                frame = PriestellaFrame.at(bx, bz);
                spot = PriestellaLocks.spot(frame.localU(bx, bz), boat.getY(), frame.localV(bx, bz));
                if (spot != null) spot = new PriestellaLocks.Spot(frame.ordinal() * PriestellaLocks.LOCKS.size() + spot.lock(), spot.zone());
            }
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
            request(level, spot.lock(), spot.zone());
        }
        CYCLES.entrySet().removeIf(e -> step(level, frame(e.getKey()), lock(e.getKey()), e.getValue()));
    }

    private static PriestellaFrame frame(int key) { return PriestellaFrame.values()[key / PriestellaLocks.LOCKS.size()]; }
    private static PriestellaLocks.Lock lock(int key) { return PriestellaLocks.LOCKS.get(key % PriestellaLocks.LOCKS.size()); }

    private static void request(ServerLevel level, int index, PriestellaLocks.Zone zone) {
        if (CYCLES.containsKey(index)) return;
        PriestellaFrame frame = frame(index);
        PriestellaLocks.Lock lock = lock(index);
        int current = waterLevel(level, frame, lock);
        boolean lowerOpen = !gate(level, frame, lock.low(), lock.r0()), upperOpen = !gate(level, frame, lock.high(), lock.upperGate());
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
    private static boolean step(ServerLevel level, PriestellaFrame frame, PriestellaLocks.Lock lock, Cycle cycle) {
        if (--cycle.wait > 0) return false;
        cycle.wait = STEP;
        int current = waterLevel(level, frame, lock);
        boolean lowerOpen = !gate(level, frame, lock.low(), lock.r0()), upperOpen = !gate(level, frame, lock.high(), lock.upperGate());
        if (lowerOpen || upperOpen) {
            boolean arrived = current == cycle.target && (cycle.target == lock.low() ? lowerOpen : upperOpen);
            if (arrived) return true;
            // no se cierra una compuerta con una barca encima
            if (boatOn(level, frame, lock, lock.r0()) || boatOn(level, frame, lock, lock.upperGate())) return false;
            apply(level, frame, PriestellaLocks.state(lock, current, false, false));
        } else if (current != cycle.target) {
            int next = current + Integer.signum(cycle.target - current);
            // al subir, las barcas suben antes que el agua para no quedar sumergidas; al bajar caen solas
            if (next > current)
                for (AbstractBoat boat : level.getEntitiesOfClass(AbstractBoat.class, chamber(frame, lock)))
                    move(level, boat, new Vec3(boat.getX(), next + 1, boat.getZ()));
            apply(level, frame, PriestellaLocks.state(lock, next, false, false));
        } else {
            apply(level, frame, PriestellaLocks.state(lock, current, current == lock.low(), current == lock.high()));
            sound(level, at(frame, current, current == lock.low() ? lock.r0() : lock.upperGate()));
            return true;
        }
        sound(level, at(frame, current, lock.r0() + 5));
        return false;
    }

    /** Bloque central del cauce de la esclusa a la altura y, en la fila v. */
    private static BlockPos at(PriestellaFrame frame, int y, int v) {
        int u = PriestellaLocks.X0 + 4;
        return new BlockPos(origin.x() + frame.x(u, v), y, origin.z() + frame.z(u, v));
    }

    private static AABB box(PriestellaFrame frame, PriestellaLocks.Lock lock, double v0, double v1) {
        double u0 = PriestellaLocks.X0, u1 = PriestellaLocks.X1 + 1;
        return new AABB(origin.x() + frame.worldX(u0, v0), lock.bed(), origin.z() + frame.worldZ(u0, v0),
            origin.x() + frame.worldX(u1, v1), lock.high() + 3, origin.z() + frame.worldZ(u1, v1));
    }

    private static AABB chamber(PriestellaFrame frame, PriestellaLocks.Lock lock) { return box(frame, lock, lock.r0() + 1, lock.upperGate()); }

    private static boolean boatOn(ServerLevel level, PriestellaFrame frame, PriestellaLocks.Lock lock, int v) {
        return !level.getEntitiesOfClass(AbstractBoat.class, box(frame, lock, v, v + 1)).isEmpty();
    }

    private static int waterLevel(ServerLevel level, PriestellaFrame frame, PriestellaLocks.Lock lock) {
        int y = lock.high();
        while (y > lock.low() && !level.getBlockState(at(frame, y, lock.r0() + 5)).is(Blocks.WATER)) y--;
        return y;
    }

    private static boolean gate(ServerLevel level, PriestellaFrame frame, int y, int v) {
        return level.getBlockState(at(frame, y, v)).is(Blocks.DARK_OAK_PLANKS);
    }

    /** Sin avisar a los vecinos (el agua no debe fluir) y sin entrar en el diario de Volver por la Muerte. */
    private static void apply(ServerLevel level, PriestellaFrame frame, java.util.List<PriestellaLocks.Change> changes) {
        BlockJournal.unrecorded(() -> {
            for (PriestellaLocks.Change c : changes) {
                BlockState state = (switch (c.cell()) {
                    case GATE -> Blocks.DARK_OAK_PLANKS;
                    case WATER -> Blocks.WATER;
                    case AIR -> Blocks.AIR;
                }).defaultBlockState();
                BlockPos pos = new BlockPos(origin.x() + frame.x(c.x(), c.z()), c.y(), origin.z() + frame.z(c.x(), c.z()));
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
