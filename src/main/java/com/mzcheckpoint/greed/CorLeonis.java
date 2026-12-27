package com.mzcheckpoint.greed;

import com.mojang.serialization.Codec;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * Cor Leonis: marks companions, takes their burdens (Base Shift) or shares every blow among them (Second Shift).
 * Behaviour adapted from hahueuh 2.6.3 by NoiiLive, used with the author's permission.
 */
public class CorLeonis implements ModInitializer {
    static final int NONE = 0, BASE = 1, SECOND = 2;
    private static final int MAX_ALLIES = 100;
    private static AttachmentType<List<String>> ALLIES;
    private static AttachmentType<Boolean> NO_FRIENDLY_FIRE;
    private static final Map<UUID, Integer> MODE = new HashMap<>();
    private static boolean redirecting;

    @Override
    public void onInitialize() {
        ALLIES = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "cor_allies"),
                b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (redirecting || MODE.isEmpty() || !(entity.level() instanceof ServerLevel level)) return true;
            ServerPlayer king = kingOf(level.getServer(), entity);
            if (king == null) return true;
            int mode = MODE.get(king.getUUID());
            if (mode == BASE && entity == king) return true;
            redirecting = true;
            try {
                if (mode == BASE) {
                    hurt(king, amount);
                } else {
                    List<LivingEntity> group = allies(king);
                    group.add(king);
                    float each = GreedRules.share(amount, group.size());
                    for (LivingEntity member : group) hurt(member, each);
                }
            } finally {
                redirecting = false;
            }
            return false;
        });
        NO_FRIENDLY_FIRE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "cor_no_friendly_fire"),
                b -> b.persistent(Codec.BOOL).copyOnDeath());
        // with friendly fire off, the king and the marked cannot hurt each other
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(
                source.getEntity() instanceof LivingEntity attacker && attacker != entity
                        && (bound(attacker, entity) || bound(entity, attacker))));
        com.mzcheckpoint.menu.Menus.register("allies", (p, tab) -> menu(p), (p, action, inputs) -> act(p, action));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> MODE.remove(entity.getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(CorLeonis::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> MODE.clear());
    }

    private static boolean bound(LivingEntity king, LivingEntity other) {
        return king instanceof ServerPlayer p && p.getAttachedOrElse(NO_FRIENDLY_FIRE, false)
                && ids(p).contains(other.getUUID().toString());
    }

    private static com.mzcheckpoint.menu.MenuPackets.Page menu(ServerPlayer p) {
        if (!com.mzcheckpoint.power.PowerService.has(p, GreedService.MARK)) return null;
        List<com.mzcheckpoint.menu.MenuPackets.Row> rows = new ArrayList<>();
        int mode = MODE.getOrDefault(p.getUUID(), NONE);
        rows.add(com.mzcheckpoint.menu.Menus.row("Modo: " + (mode == BASE ? "Cambio de base" : mode == SECOND ? "Segundo cambio" : "ninguno"),
                com.mzcheckpoint.menu.Menus.btn("Base", "base"), com.mzcheckpoint.menu.Menus.btn("Segundo", "second")));
        rows.add(com.mzcheckpoint.menu.Menus.row("Ataques entre aliados: " + (p.getAttachedOrElse(NO_FRIENDLY_FIRE, false) ? "no" : "sí"),
                com.mzcheckpoint.menu.Menus.btn("Cambiar", "friendly")));
        for (String id : ids(p)) {
            Component line = ((ServerLevel) p.level()).getEntity(UUID.fromString(id)) instanceof LivingEntity e
                    ? e.getDisplayName().copy().append(" " + Math.round(e.getHealth()) + "/" + Math.round(e.getMaxHealth()))
                    : Component.literal("(lejos)");
            rows.add(com.mzcheckpoint.menu.Menus.row(line, com.mzcheckpoint.menu.Menus.btn("Quitar", "remove:" + id)));
        }
        if (ids(p).isEmpty()) rows.add(com.mzcheckpoint.menu.Menus.row("Marca aliados con la habilidad «Marcar aliado»."));
        return new com.mzcheckpoint.menu.MenuPackets.Page("allies", Component.literal("Aliados de Cor Leonis"), List.of(), 0, rows, List.of());
    }

    private static void act(ServerPlayer p, String action) {
        if (!com.mzcheckpoint.power.PowerService.has(p, GreedService.MARK)) return;
        String ability = action.equals("base") ? GreedService.BASE_SHIFT : action.equals("second") ? GreedService.SECOND_SHIFT : null;
        if (ability != null) {
            var s = com.mzcheckpoint.power.PowerService.state(p);
            if (s.has(ability) && s.cooldown(ability) == 0) shift(p, action.equals("base") ? BASE : SECOND);
        } else if (action.equals("friendly")) {
            p.setAttached(NO_FRIENDLY_FIRE, !p.getAttachedOrElse(NO_FRIENDLY_FIRE, false));
        } else if (action.startsWith("remove:")) {
            List<String> list = new ArrayList<>(ids(p));
            if (list.remove(action.substring(7))) setIds(p, list);
        }
    }

    private static void hurt(LivingEntity who, float amount) {
        who.invulnerableTime = 0;
        ServerLevel level = (ServerLevel) who.level();
        who.hurtServer(level, level.damageSources().magic(), amount);
    }

    private static ServerPlayer kingOf(MinecraftServer server, LivingEntity entity) {
        for (var entry : MODE.entrySet()) {
            ServerPlayer king = server.getPlayerList().getPlayer(entry.getKey());
            if (king == null || !king.isAlive() || king.level() != entity.level()) continue;
            if (entity == king && entry.getValue() == SECOND && !allies(king).isEmpty()) return king;
            if (entity != king && ids(king).contains(entity.getUUID().toString())) return king;
        }
        return null;
    }

    static List<String> ids(ServerPlayer p) { return p.getAttachedOrElse(ALLIES, List.of()); }
    static void setIds(ServerPlayer p, List<String> ids) { p.setAttached(ALLIES, List.copyOf(ids)); }

    /** Marked companions that are loaded in the king's dimension. */
    private static List<LivingEntity> allies(ServerPlayer king) {
        List<LivingEntity> out = new ArrayList<>();
        for (String id : ids(king))
            if (((ServerLevel) king.level()).getEntity(UUID.fromString(id)) instanceof LivingEntity e && e.isAlive()) out.add(e);
        return out;
    }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.mzcheckpoint.greed." + key, args).withStyle(ChatFormatting.GOLD), true);
    }

    static boolean mark(ServerPlayer p) {
        LivingEntity target = GreedService.lookedAt(p, 16);
        if (target == null) return false;
        List<String> list = new ArrayList<>(ids(p));
        String id = target.getUUID().toString();
        if (list.remove(id)) say(p, "ally_removed", target.getDisplayName());
        else if (list.size() < MAX_ALLIES) { list.add(id); say(p, "ally_added", target.getDisplayName()); }
        else return false;
        setIds(p, list);
        return true;
    }

    static boolean shift(ServerPlayer p, int mode) {
        Integer current = MODE.get(p.getUUID());
        if (current != null && current == mode) {
            MODE.remove(p.getUUID());
            if (mode == BASE) GreedService.cooldown(p, GreedService.BASE_SHIFT, 600);
            say(p, "shift_off");
            return true;
        }
        if (current != null) { say(p, "shift_conflict"); return false; }
        MODE.put(p.getUUID(), mode);
        say(p, mode == BASE ? "base_on" : "second_on");
        return true;
    }

    static void stop(ServerPlayer p) { MODE.remove(p.getUUID()); }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        for (var entry : MODE.entrySet()) {
            ServerPlayer king = server.getPlayerList().getPlayer(entry.getKey());
            if (king == null || !king.isAlive()) continue;
            for (LivingEntity ally : allies(king)) {
                ((ServerLevel) king.level()).sendParticles(king, ParticleTypes.GLOW, false, false,
                        ally.getX(), ally.getY() + ally.getBbHeight() + 0.3, ally.getZ(), 2, 0.1, 0.1, 0.1, 0);
                if (entry.getValue() != BASE) continue;
                // their afflictions become the king's
                for (MobEffectInstance e : new ArrayList<>(ally.getActiveEffects())) {
                    if (e.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) continue;
                    king.addEffect(new MobEffectInstance(e));
                    ally.removeEffect(e.getEffect());
                }
            }
        }
    }
}
