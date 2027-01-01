package com.mzcheckpoint.leviathan;

import com.mzcheckpoint.petelgeuse.ChasePackets;
import com.mzcheckpoint.petelgeuse.ChasePath;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * La huida del Arbol de Flugel antes de que estalle: la misma persecucion cinematografica que la de Petelgeuse (el cliente mueve al
 * jugador y pone la camara delante, mirando hacia atras, al arbol), con ramas que caen y QTE para esquivarlas. Fallar nunca mata.
 */
public final class TreeEscape {
    /** Empieza cuando ya ha terminado la escena de las raices (la sobrecarga aun tiene de sobra). */
    private static final int START = 30, RUN_TICKS = 210, EVERY = 45, WINDOW = 30;
    private static final Map<UUID, ChasePath> runners = new HashMap<>();
    private static final Set<UUID> dodged = new HashSet<>();
    private static int qteId = 2_000_000, qteKind, qteDue = -1, ticks;

    private TreeEscape() {}

    static void tick(ServerLevel level, int t, double axisX, double axisZ) {
        if (t == START) start(level, axisX, axisZ);
        if (runners.isEmpty() || t < START) return;
        ticks = t - START;
        boolean running = ticks < RUN_TICKS;
        for (ServerPlayer p : players(level)) {
            ChasePath path = runners.get(p.getUUID());
            double s = Math.min(path.length(), path.length() * ticks / RUN_TICKS);
            if (ticks % 5 == 0) send(p, new ChasePackets.Sync(running ? 1 : 2, (float) s, running ? (float) (path.length() / RUN_TICKS) : 0f, 0f, -1));
            double[] at = path.at(s);
            if (ticks % 20 == 10 && p.distanceToSqr(at[0], at[1], at[2]) > 49) p.teleportTo(at[0], at[1], at[2]);
        }
        if (qteDue < 0 && running && ticks % EVERY == 15 && ticks + WINDOW < RUN_TICKS) ask(level);
        if (qteDue >= 0) {
            if (ticks == qteDue - 16) dropBranches(level);
            if (ticks >= qteDue) resolve(level);
        }
    }

    private static void start(ServerLevel level, double axisX, double axisZ) {
        runners.clear();
        qteDue = -1;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            double dx = p.getX() - axisX, dz = p.getZ() - axisZ, r = Math.hypot(dx, dz);
            if (r >= WhaleFinale.SAFE_R) continue;
            if (r < 1) { dx = 1; dz = 0; r = 1; }
            ChasePath path = path(level, p.getX(), p.getY(), p.getZ(), dx / r, dz / r, WhaleFinale.SAFE_R + 30 - r);
            runners.put(p.getUUID(), path);
            send(p, new ChasePackets.Start(path.points()));
        }
    }

    /** Recto hacia fuera del tronco, siguiendo el suelo (las hojas no cuentan). */
    private static ChasePath path(ServerLevel level, double x, double y, double z, double dx, double dz, double length) {
        List<double[]> pts = new ArrayList<>();
        double ground = y;
        pts.add(new double[] {x, y, z});
        for (double d = 2; d <= length + 1; d += 2) {
            double px = x + dx * d, pz = z + dz * d;
            int from = (int) Math.floor(ground) + 5;
            for (int by = from; by > from - 18; by--) {
                BlockPos b = BlockPos.containing(px, by, pz);
                var state = level.getBlockState(b);
                if (state.is(net.minecraft.tags.BlockTags.LEAVES) || state.getCollisionShape(level, b).isEmpty()) continue;
                if (!level.getBlockState(b.above()).getCollisionShape(level, b.above()).isEmpty()) continue;
                ground = by + 1;
                break;
            }
            pts.add(new double[] {px, ground, pz});
        }
        double[] out = new double[pts.size() * 3];
        for (int i = 0; i < pts.size(); i++) System.arraycopy(pts.get(i), 0, out, i * 3, 3);
        return new ChasePath(out);
    }

    private static void ask(ServerLevel level) {
        qteId++;
        qteKind = (qteKind + 1 + level.getRandom().nextInt(3)) % 4;
        qteDue = ticks + WINDOW;
        dodged.clear();
        String[] text = {"¡SALTA EL TRONCO!", "¡ESQUIVA A LA IZQUIERDA!", "¡ESQUIVA A LA DERECHA!", "¡DESLÍZATE POR DEBAJO!"};
        for (ServerPlayer p : players(level)) {
            send(p, new ChasePackets.Qte(qteId, qteKind, WINDOW, text[qteKind]));
            level.playSound(null, p.getX(), p.getY() + 6, p.getZ(), WhaleSounds.TREE_CRACK, SoundSource.HOSTILE, 3.0F, 1.3F);
        }
    }

    /** Troncos que caen donde estara el jugador al cerrarse el aviso; no quedan puestos. */
    private static void dropBranches(ServerLevel level) {
        for (ServerPlayer p : players(level)) {
            ChasePath path = runners.get(p.getUUID());
            double[] at = path.at(path.length() * (ticks + 16) / RUN_TICKS);
            for (int i = -1; i <= 1; i++) {
                BlockPos from = BlockPos.containing(at[0] + (i == 0 ? 0 : level.getRandom().nextDouble() - 0.5), at[1] + 7 + i, at[2] + i * 0.6);
                if (!level.getBlockState(from).isAir()) continue;
                FallingBlockEntity log = FallingBlockEntity.fall(level, from, Blocks.OAK_LOG.defaultBlockState());
                log.disableDrop();
            }
        }
    }

    private static void resolve(ServerLevel level) {
        qteDue = -1;
        for (ServerPlayer p : players(level)) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()), p.getX(), p.getY() + 0.5, p.getZ(), 50, 1.2, 0.5, 1.2, 0.1);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), WhaleSounds.IMPACT, SoundSource.HOSTILE, 2.0F, 0.9F);
            if (dodged.contains(p.getUUID()) || p.getHealth() <= 5.0F) continue;
            p.hurtServer(level, level.damageSources().generic(), 4.0F);
            level.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 1, p.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    public static void press(ServerPlayer p, int id, int kind) {
        if (qteDue >= 0 && id == qteId && kind == qteKind && runners.containsKey(p.getUUID())) dodged.add(p.getUUID());
    }

    /** Fin de la huida: devuelve la camara. */
    static void stop(ServerLevel level) {
        for (ServerPlayer p : players(level)) send(p, new ChasePackets.Sync(0, 0f, 0f, 0f, -1));
        runners.clear();
        qteDue = -1;
    }

    private static List<ServerPlayer> players(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (p.isAlive() && runners.containsKey(p.getUUID())) out.add(p);
        return out;
    }

    private static void send(ServerPlayer p, CustomPacketPayload payload) {
        if (ServerPlayNetworking.canSend(p, payload.type())) ServerPlayNetworking.send(p, payload);
    }
}
