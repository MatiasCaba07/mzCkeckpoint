package com.mzcheckpoint.cinematic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Mientras un jugador mira una cinemática (o un diálogo de la historia) las criaturas no lo dañan ni lo persiguen, y los
 * monstruos comunes que tenga cerca desaparecen. Solo cubre el daño de criaturas: las muertes del guion, que no vienen de
 * ninguna, siguen funcionando. Nunca quita criaturas del mod, con nombre, persistentes, marcadas ni jefes.
 */
public final class SceneShield {
    private SceneShield() {}

    private static final double CLEAR = 24.0;
    /** Por jugador: tick del servidor hasta el que dura. */
    private static final Map<UUID, Long> until = new HashMap<>();

    /** Protege durante "ticks" desde ahora; 0 la termina (cinemática cancelada). */
    public static void on(ServerPlayer p, int ticks) {
        MinecraftServer s = p.level().getServer();
        if (ticks <= 0) until.remove(p.getUUID());
        else until.merge(p.getUUID(), (long) s.getTickCount() + ticks, Math::max);
    }

    static boolean active(ServerPlayer p) {
        Long end = until.get(p.getUUID());
        return end != null && p.level().getServer().getTickCount() < end;
    }

    static void clear() { until.clear(); }

    static void forget(UUID id) { until.remove(id); }

    static void tick(MinecraftServer server) {
        if (until.isEmpty() || server.getTickCount() % 10 != 0) return;
        until.values().removeIf(end -> server.getTickCount() >= end);
        for (UUID id : until.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(CLEAR))) {
                if (common(m)) m.discard();
                else if (m.getTarget() == p) m.setTarget(null);
            }
        }
    }

    private static boolean common(Mob m) {
        return m instanceof Enemy && "minecraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace())
            && m.getTags().isEmpty() && !m.hasCustomName() && !m.isPersistenceRequired() && m.getMaxHealth() <= 100.0F;
    }
}
