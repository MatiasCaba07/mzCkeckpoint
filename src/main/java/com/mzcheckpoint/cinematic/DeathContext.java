package com.mzcheckpoint.cinematic;

import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.leviathan.LeviathanPart;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server side: which kind of death this is. Systems that own a story scene or a boss fight register a {@link Provider} (the Leviathan and the vanilla bosses are
 * built in); nothing is guessed from coordinates. A provider returning null says "not mine".
 */
public final class DeathContext {
    private DeathContext() {}

    @FunctionalInterface
    public interface Provider { DeathScene.Category categoryOf(ServerPlayer p, DamageSource source); }

    private static final List<Provider> PROVIDERS = new CopyOnWriteArrayList<>();

    /** For story events and cinematics that run on the server (return NARRATIVE / CINEMATIC / BOSS while the player is inside one). */
    public static void register(Provider p) { PROVIDERS.add(p); }

    public static DeathScene.Category classify(ServerPlayer p, DamageSource source, int cause) {
        DeathScene.Category best = null;
        Entity att = source.getEntity();
        if (att instanceof LeviathanEntity || att instanceof LeviathanPart || att instanceof EnderDragon || att instanceof WitherBoss) best = DeathScene.Category.BOSS;
        for (Provider pr : PROVIDERS) {
            try {
                DeathScene.Category c = pr.categoryOf(p, source);
                if (c != null) best = best == null ? c : DeathScene.max(best, c);
            } catch (Throwable t) { System.err.println("[ZeroCheckpoint] DeathContext provider: " + t); }
        }
        boolean boss = best == DeathScene.Category.BOSS;
        return DeathScene.max(DeathScene.classify(cause, attacker(p, source), boss, best == DeathScene.Category.NARRATIVE, best == DeathScene.Category.CINEMATIC), best == null ? DeathScene.Category.ACCIDENT : best);
    }

    /** Armed = a player or a mob holding something in the main hand; any other living attacker is a creature. */
    public static int attacker(ServerPlayer victim, DamageSource source) {
        Entity e = source.getEntity();
        if (e == null || e == victim) return DeathScene.ATK_NONE;
        if (e instanceof Player) return DeathScene.ATK_ARMED;
        if (e instanceof LivingEntity le) return le.getMainHandItem().isEmpty() ? DeathScene.ATK_CREATURE : DeathScene.ATK_ARMED;
        return DeathScene.ATK_CREATURE;
    }
}
