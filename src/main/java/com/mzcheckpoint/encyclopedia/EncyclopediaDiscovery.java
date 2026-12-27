package com.mzcheckpoint.encyclopedia;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** Bestiary discovery: a creature is registered when a player SEES it (line of sight within the sheet's radius). Runs once a second, per player, only over nearby living entities. */
final class EncyclopediaDiscovery {
    private EncyclopediaDiscovery() { }

    static void init() { ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() % 20 == 7) { for (ServerPlayer p : s.getPlayerList().getPlayers()) { try { scan(p); } catch (RuntimeException e) { } } } }); }

    /** Items: the first time a mod item is in the inventory (any slot) it is registered; the recipe whose result it is gets registered with it. */
    private static void scanInventory(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var st = inv.getItem(i); if (st.isEmpty()) continue;
            var key = BuiltInRegistries.ITEM.getKey(st.getItem());
            if (key == null || !"mzcheckpoint".equals(key.getNamespace())) continue;
            if (EncyclopediaCatalog.find("item/" + key.getPath()) != null) Encyclopedia.discover(p, "item/" + key.getPath());
            if (EncyclopediaCatalog.find("recipe/" + key.getPath()) != null) Encyclopedia.discover(p, "recipe/" + key.getPath());
        }
    }

    /** Places: the Garden by being in its dimension, the Misty Crown by standing in its biome, the Sanctuary by standing near its lectern hall. Map regions have no in-world detector yet (command only). */
    private static void scanPlaces(ServerPlayer p) {
        var st = Encyclopedia.state(p);
        if (!st.has("place/garden") && p.level().dimension() == com.mzcheckpoint.garden.GardenService.DIM) Encyclopedia.discover(p, "place/garden");
        if (!st.has("place/lifaus")) {
            try { if (p.level().getBiome(p.blockPosition()).is(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.Identifier.fromNamespaceAndPath("mzcheckpoint", com.mzcheckpoint.lifaus.LifausTerrain.BIOME_ID)))) Encyclopedia.discover(p, "place/lifaus"); }
            catch (RuntimeException e) { }
        }
        if (!st.has("place/sanctuary") && p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD) {
            try {
                var c = com.mzcheckpoint.structure.StructureService.lecternPos();
                if (c != null) { double dx = p.getX() - c.getX(), dz = p.getZ() - c.getZ(); if (dx * dx + dz * dz < 40.0 * 40.0 && Math.abs(p.getY() - c.getY()) < 30) Encyclopedia.discover(p, "place/sanctuary"); }
            } catch (RuntimeException e) { }
        }
    }

    /** Magic and records: each one is registered when the player has actually met the system (a death, scent, a curse, an ability, a memory, or its items). */
    private static void scanSystems(ServerPlayer p) {
        var st = Encyclopedia.state(p);
        try {
            var book = com.mzcheckpoint.memory.MemoryService.bookOf(p.getUUID());
            if (book != null) {
                if (book.deaths() > 0) Encyclopedia.discover(p, "magic/return_by_death");
                int sc = book.scent();
                if (sc >= 150) Encyclopedia.discover(p, "magic/scent");
                if (sc >= 400) Encyclopedia.discover(p, "history/witch_envy");
                if (!book.memories().isEmpty() || book.deaths() > 0) Encyclopedia.discover(p, "history/memories");
            }
        } catch (RuntimeException e) { }
        try {
            if (com.mzcheckpoint.sloth.SlothService.isSloth(p)) { Encyclopedia.discover(p, "magic/sloth"); Encyclopedia.discover(p, "magic/powers"); Encyclopedia.discover(p, "magic/witch_factors"); }
            if (com.mzcheckpoint.mabeast.CurseService.isCursed(p.getUUID())) Encyclopedia.discover(p, "magic/wolgarm_curse");
        } catch (RuntimeException e) { }
        if (st.has("item/sages_box")) Encyclopedia.discover(p, "magic/witch_factors");
        if (st.has("item/witch_gospel_1") || st.has("item/witch_gospel_2") || st.has("item/witch_gospel_3") || st.has("item/cult_orders") || st.has("item/cult_ledger") || st.has("item/cult_map") || st.has("bestiary/cultist")
            || st.has("bestiary/cultist_adept") || st.has("bestiary/cultist_leader") || st.has("bestiary/cultist_champion")) Encyclopedia.discover(p, "history/cult");
    }

    private static void scan(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return;
        scanInventory(p); scanPlaces(p); scanSystems(p);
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
