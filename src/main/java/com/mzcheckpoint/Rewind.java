package com.mzcheckpoint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Snapshot / restore of everything that is not a block: mobs, dropped items, time and weather. */
public final class Rewind {
    private Rewind() {}

    /** Horizontal radius (blocks) around the checkpoint that is rewound. */
    static final int RADIUS = Integer.getInteger("mzcheckpoint.mobRadius", 128);
    static final int MAX_ENTITIES = 3000;
    static final int MAX_ITEMS = 10000;
    private static final Set<String> PROTECTED = Set.of(
            "villager", "wandering_trader", "armor_stand", "ender_dragon", "wither", "warden", "elder_guardian", "shadow_figure");
    private static final EquipmentSlot[] SLOTS = EquipmentSlot.values();

    static final class MobSnap {
        UUID id;
        EntityType<?> type;
        double x, y, z;
        float yaw, pitch, health, absorption;
        int fire;
        Vec3 motion = Vec3.ZERO;
        Component name;
        boolean nameVisible;
        final List<MobEffectInstance> effects = new ArrayList<>();
        ItemStack[] equipment;
        Object extra;   // RewindAware state (mod entities), null otherwise
    }

    static final class ItemSnap {
        UUID id;
        double x, y, z;
        Vec3 motion = Vec3.ZERO;
        ItemStack stack;
    }

    /** State of other systems that has to come back with the player. See {@link PlayerStateRegistry}. */
    public static final PlayerStateRegistry<net.minecraft.server.level.ServerPlayer> PLAYER_STATE = new PlayerStateRegistry<>();

    static void capturePlayer(WorldSnap s, net.minecraft.server.level.ServerPlayer p) {
        s.player = PLAYER_STATE.capture(p, (id, t) -> warn("estado del jugador: " + id, t));
    }

    static void restorePlayer(WorldSnap s, net.minecraft.server.level.ServerPlayer p) {
        PLAYER_STATE.restore(p, s.player, (id, t) -> warn("estado del jugador: " + id, t));
    }

    static final class WorldSnap {
        Map<String, Object> player = Map.of();   // snapshots from PLAYER_STATE
        ResourceKey<Level> dim;
        double cx, cy, cz;
        BlockJournal.Seg seg;
        long dayTime;
        long gameTime;        // overworld game time when the checkpoint was taken (monotonic)
        UUID owner;           // the player standing exactly at the capture point (null if none)
        boolean raining, thundering;
        boolean mobsComplete = true;
        boolean itemsComplete = true;
        final List<MobSnap> mobs = new ArrayList<>();
        final List<ItemSnap> items = new ArrayList<>();
    }

    private static boolean isProtected(EntityType<?> type) {
        try {
            return PROTECTED.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
        } catch (Throwable t) {
            return false;
        }
    }

    private static AABB box(double x, double y, double z) {
        return new AABB(x - RADIUS, y - 256, z - RADIUS, x + RADIUS, y + 256, z + RADIUS);
    }

    // ------------------------------------------------------------------ capture

    static WorldSnap capture(ServerLevel level, double x, double y, double z) {
        WorldSnap s = new WorldSnap();
        s.dim = level.dimension();
        s.cx = x;
        s.cy = y;
        s.cz = z;
        s.seg = BlockJournal.startSegment();
        try {
            ServerLevel overworld = level.getServer().overworld();
            s.gameTime = overworld.getGameTime();
            for (net.minecraft.server.level.ServerPlayer sp : level.players())
                if (sp.distanceToSqr(x, y, z) < 1.0E-4) { s.owner = sp.getUUID(); break; }
            s.dayTime = overworld.getDayTime();
            s.raining = overworld.isRaining();
            s.thundering = overworld.isThundering();
        } catch (Throwable t) {
            s.dayTime = -1L;
            warn("tiempo/clima", t);
        }
        try {
            List<Entity> list = level.getEntities((Entity) null, box(x, y, z), e -> !(e instanceof Player) && !e.isRemoved());
            int mobCount = 0;
            int itemCount = 0;
            for (Entity e : list) {
                if (e instanceof ItemEntity ie) {
                    if (++itemCount > MAX_ITEMS) { s.itemsComplete = false; continue; }
                    ItemSnap is = new ItemSnap();
                    is.id = ie.getUUID();
                    is.x = ie.getX();
                    is.y = ie.getY();
                    is.z = ie.getZ();
                    is.motion = ie.getDeltaMovement();
                    is.stack = ie.getItem().copy();
                    s.items.add(is);
                } else if (e instanceof LivingEntity le && !isProtected(le.getType()) && le.getHealth() > 0.0F) {
                    if (++mobCount > MAX_ENTITIES) { s.mobsComplete = false; continue; }
                    MobSnap m = new MobSnap();
                    m.id = le.getUUID();
                    m.type = le.getType();
                    m.x = le.getX();
                    m.y = le.getY();
                    m.z = le.getZ();
                    m.yaw = le.getYRot();
                    m.pitch = le.getXRot();
                    m.health = le.getHealth();
                    m.absorption = le.getAbsorptionAmount();
                    m.fire = le.getRemainingFireTicks();
                    m.motion = le.getDeltaMovement();
                    m.name = le.getCustomName();
                    m.nameVisible = le.isCustomNameVisible();
                    if (le instanceof RewindAware ra) {
                        try { m.extra = ra.rewindState(); } catch (Throwable t) { warn("estado propio", t); }
                    }
                    for (MobEffectInstance ef : le.getActiveEffects()) m.effects.add(new MobEffectInstance(ef));
                    m.equipment = new ItemStack[SLOTS.length];
                    for (int i = 0; i < SLOTS.length; i++) {
                        try { m.equipment[i] = le.getItemBySlot(SLOTS[i]).copy(); }
                        catch (Throwable t) { m.equipment[i] = ItemStack.EMPTY; }
                    }
                    s.mobs.add(m);
                }
            }
        } catch (Throwable t) {
            s.mobsComplete = false;
            s.itemsComplete = false;
            warn("capturar entidades", t);
        }
        return s;
    }

    // ------------------------------------------------------------------ restore

    /** Restore the overworld clock and weather directly, without relying on command permissions/source. */
    static void restoreTimeAndWeather(MinecraftServer server, WorldSnap s) {
        try {
            ServerLevel overworld = server.overworld();
            if (s.dayTime >= 0L) overworld.setDayTime(s.dayTime);
            if (com.mzcheckpoint.lifaus.LifausService.encounterOver() && s.raining) {
                // the White Whale is dead: a snapshot taken during its storm must not bring the battle rain back; current weather is left untouched
            } else if (s.thundering) {
                overworld.setWeatherParameters(0, 12000, true, true);
            } else if (s.raining) {
                overworld.setWeatherParameters(0, 12000, true, false);
            } else {
                overworld.setWeatherParameters(12000, 0, false, false);
            }
        } catch (Throwable t) {
            warn("restaurar tiempo/clima", t);
        }
    }

    /**
     * Systems with their own world state that Return by Death must roll back (e.g. the Wolgarm's curses, M3).
     * Called once per restore, after the entities, with the owner of the checkpoint (may be null) and the overworld
     * game time at which it was taken. Errors are contained.
     */
    public interface Listener { void restored(ServerLevel level, UUID owner, long checkpointGameTime); }

    private static final List<Listener> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void addListener(Listener l) { LISTENERS.add(l); }

    /** Mobs and dropped items. Call this AFTER the blocks are back. */
    static void restoreEntities(ServerLevel level, WorldSnap s) {
        try {
            restoreEntitiesImpl(level, s);
        } finally {
            for (Listener l : LISTENERS) {
                try { l.restored(level, s.owner, s.gameTime); } catch (Throwable t) { warn("oyente de restauracion", t); }
            }
        }
    }

    private static void restoreEntitiesImpl(ServerLevel level, WorldSnap s) {
        Map<UUID, MobSnap> wantedMobs = new HashMap<>();
        for (MobSnap m : s.mobs) wantedMobs.put(m.id, m);
        Map<UUID, ItemSnap> wantedItems = new HashMap<>();
        for (ItemSnap i : s.items) wantedItems.put(i.id, i);

        int moved = 0, recreated = 0, removed = 0;
        Set<UUID> seen = new HashSet<>();

        // 1) what exists now: keep / move it, or remove it if it did not exist at the checkpoint
        try {
            List<Entity> now = level.getEntities((Entity) null, box(s.cx, s.cy, s.cz), e ->
                    !(e instanceof Player) && !e.isRemoved()
                            && (e instanceof ItemEntity || e instanceof ExperienceOrb || e instanceof Projectile
                                || e instanceof LivingEntity));
            for (Entity e : now) {
                try {
                    if (isProtected(e.getType())) continue;
                    UUID id = e.getUUID();
                    if (e instanceof ItemEntity ie) {
                        if (s.itemsComplete) {
                            ie.discard(); // clear death drops and any stacks that may have merged with them
                            removed++;
                        } else if (wantedItems.containsKey(id)) {
                            applyItem(ie, wantedItems.get(id));
                            seen.add(id);
                            moved++;
                        }
                    } else if (e instanceof LivingEntity && wantedMobs.containsKey(id) && e.getType() == wantedMobs.get(id).type) {
                        applyMob(e, wantedMobs.get(id));
                        seen.add(id);
                        moved++;
                    } else if ((e instanceof ExperienceOrb || e instanceof Projectile || e instanceof LivingEntity)
                            && s.mobsComplete) {
                        e.discard(); // entity created after the checkpoint
                        removed++;
                    }
                } catch (Throwable t) {
                    warn("restaurar entidad", t);
                }
            }
        } catch (Throwable t) {
            warn("buscar entidades", t);
        }

        // 2) what existed at the checkpoint but is gone now (killed, picked up, despawned): bring it back
        for (MobSnap m : s.mobs) {
            if (seen.contains(m.id)) continue;
            try {
                Entity e = m.type.create(level, EntitySpawnReason.COMMAND);
                if (e == null) continue;
                e.setUUID(m.id);
                applyMob(e, m);
                if (!level.addFreshEntity(e)) {
                    e.setUUID(UUID.randomUUID());
                    level.addFreshEntity(e);
                }
                recreated++;
            } catch (Throwable t) {
                warn("recrear mob", t);
            }
        }
        for (ItemSnap i : s.items) {
            if (seen.contains(i.id)) continue;
            try {
                ItemEntity ie = new ItemEntity(level, i.x, i.y, i.z, i.stack.copy());
                ie.setUUID(i.id);
                ie.setDeltaMovement(i.motion);
                if (!level.addFreshEntity(ie)) {
                    ie.setUUID(UUID.randomUUID());
                    level.addFreshEntity(ie);
                }
                recreated++;
            } catch (Throwable t) {
                warn("recrear item", t);
            }
        }
        System.out.println("[mzcheckpoint] entidades: movidas=" + moved + " recreadas=" + recreated + " eliminadas=" + removed
                + ((!s.itemsComplete || !s.mobsComplete) ? " (snapshot parcial por limite de entidades)" : ""));
    }

    private static void applyMob(Entity e, MobSnap m) {
        e.setPos(m.x, m.y, m.z);
        e.setYRot(m.yaw);
        e.setXRot(m.pitch);
        e.setDeltaMovement(m.motion);
        e.setRemainingFireTicks(m.fire);
        if (m.extra != null && e instanceof RewindAware ra) {
            try { ra.restoreRewind(m.extra); } catch (Throwable t) { warn("estado propio", t); }
        }
        if (e instanceof LivingEntity le) {
            le.setHealth(Math.max(1.0F, Math.min(le.getMaxHealth(), m.health)));
            le.setAbsorptionAmount(m.absorption);
            le.removeAllEffects();
            for (MobEffectInstance ef : m.effects) le.addEffect(new MobEffectInstance(ef));
            if (m.equipment != null) {
                for (int i = 0; i < SLOTS.length && i < m.equipment.length; i++) {
                    try { le.setItemSlot(SLOTS[i], m.equipment[i].copy()); } catch (Throwable ignored) {}
                }
            }
        }
        e.setCustomName(m.name);
        e.setCustomNameVisible(m.nameVisible);
        if (e instanceof Mob mob) {
            mob.setTarget(null);
            try { mob.getNavigation().stop(); } catch (Throwable ignored) {}
        }
    }

    private static void applyItem(ItemEntity ie, ItemSnap i) {
        ie.setItem(i.stack.copy());
        ie.setPos(i.x, i.y, i.z);
        ie.setDeltaMovement(i.motion);
    }

    private static void warn(String what, Throwable t) {
        System.out.println("[mzcheckpoint] " + what + ": " + t);
    }
}
