package com.mzcheckpoint.encyclopedia;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** Bestiary discovery: a creature is registered when a player SEES it (line of sight within the sheet's radius). Runs once a second, per player, only over nearby living entities. */
final class EncyclopediaDiscovery {
    private EncyclopediaDiscovery() { }

    static void init() { ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() % 20 == 7) { for (ServerPlayer p : s.getPlayerList().getPlayers()) { try { scan(p); } catch (RuntimeException e) { } } } }); }

    private static void scan(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return;
        int max = 0; for (var sh : EncyclopediaSheets.all().values()) max = Math.max(max, sh.radius());
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(max), x -> x != p && x.isAlive())) {
            var key = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
            if (key == null || !"mzcheckpoint".equals(key.getNamespace())) continue;
            String id = "bestiary/" + key.getPath(); var sh = EncyclopediaSheets.of(id);
            if (sh == null || sh.radius() <= 0 || Encyclopedia.state(p).has(id)) continue;
            if (p.distanceTo(e) <= sh.radius() && p.hasLineOfSight(e)) Encyclopedia.discover(p, id);
        }
    }
}
