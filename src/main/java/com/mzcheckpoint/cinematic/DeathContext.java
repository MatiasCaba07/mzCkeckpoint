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
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server side: which kind of death this is. Built in: Leviathan (attacker or participant of its encounter), vanilla bosses. Anything else must register. Systems that own a story scene or a boss fight register a {@link Provider} (the Leviathan and the vanilla bosses are
 * built in); nothing is guessed from coordinates. A provider returning null says "not mine".
 */
public final class DeathContext {
    private DeathContext() {}

    @FunctionalInterface
    public interface Provider { DeathScene.Category categoryOf(ServerPlayer p, DamageSource source); }

    private static final List<Provider> PROVIDERS = new CopyOnWriteArrayList<>();

    /** For story events and cinematics that run on the server (return NARRATIVE / CINEMATIC / BOSS while the player is inside one). */
    public static void register(Provider p) { PROVIDERS.add(p); }

    // ---- jefes por identificador de entidad (no depende de que la clase exista en esta rama)
    /** Ids de entidades cuyo ataque cuenta como muerte de jefe. Petelgeuse y sus manos (ids de `PetelEntities`); sus golpes son `mobAttack(jefe)`/`mobAttack(dueño)`. */
    private static final Set<String> BOSS_TYPES = ConcurrentHashMap.newKeySet();
    static { BOSS_TYPES.add("mzcheckpoint:petelgeuse"); BOSS_TYPES.add("mzcheckpoint:invisible_hand"); }

    /** Para jefes futuros: registrar su id de entidad ("mod:nombre"). */
    public static void registerBossType(String entityTypeId) { BOSS_TYPES.add(entityTypeId); }

    private static boolean isBossEntity(Entity e) {
        if (e == null) return false;
        return BOSS_TYPES.contains(net.minecraft.world.entity.EntityType.getKey(e.getType()).toString());
    }

    // ---- maldiciones de Mabeast: marca de un solo tick puesta por CurseService justo antes de su daño
    private static final Map<UUID, Long> CURSE_MARK = new ConcurrentHashMap<>();

    /** Lo llama CurseService inmediatamente antes de infligir el drenaje; solo ese daño (mismo tick) cuenta como maldición. */
    public static void markCurse(ServerPlayer p) { CURSE_MARK.put(p.getUUID(), (long) p.level().getServer().getTickCount()); }

    private static boolean curseHit(ServerPlayer p) {
        Long t = CURSE_MARK.remove(p.getUUID());
        return t != null && p.level().getServer().getTickCount() - t <= 1;
    }

    // ---- ámbitos narrativos explícitos: la escena de historia que quiera marcar muertes los abre y cierra
    private static final Map<UUID, DeathScene.Category> SCOPES = new ConcurrentHashMap<>();

    /** Mientras dure el ámbito, la muerte del jugador es NARRATIVE o CINEMATIC (otra categoría se ignora). Cerrar siempre con {@link #leaveScope}. */
    public static void enterScope(UUID player, DeathScene.Category c) {
        if (c == DeathScene.Category.NARRATIVE || c == DeathScene.Category.CINEMATIC) SCOPES.put(player, c);
    }
    public static void leaveScope(UUID player) { SCOPES.remove(player); }
    /** Limpieza de estado temporal (desconexión / parada del servidor). */
    static void forget(UUID player) { SCOPES.remove(player); CURSE_MARK.remove(player); }
    static void forgetAll() { SCOPES.clear(); CURSE_MARK.clear(); }

    public static DeathScene.Category classify(ServerPlayer p, DamageSource source, int cause) {
        DeathScene.Category best = null;
        Entity att = source.getEntity();
        if (att instanceof LeviathanEntity || att instanceof LeviathanPart || att instanceof EnderDragon || att instanceof WitherBoss || isBossEntity(att)) best = DeathScene.Category.BOSS;
        // la mano de Petelgeuse hace mobAttack(dueño): el atacante ya es el jefe; si algun dia daña con la mano como causante directo, tambien cuenta
        if (isBossEntity(source.getDirectEntity())) best = DeathScene.Category.BOSS;
        // drenaje de maldicion de Mabeast: lo lanzan los Wolgarm -> criatura (solo con la marca de CurseService; otro daño magico no)
        // Petelgeuse: daño sin atacante durante la pelea (derrumbe, rocas) -> jefe si hay una Petelgeuse peleando cerca (el ALLOW_DAMAGE de su combate ya bloquea el daño en sus cinemáticas)
        for (com.mzcheckpoint.petelgeuse.Petelgeuse pb : p.level().getEntitiesOfClass(com.mzcheckpoint.petelgeuse.Petelgeuse.class, p.getBoundingBox().inflate(com.mzcheckpoint.petelgeuse.Petelgeuse.FIGHT_RADIUS + 6),
                b -> b.state() == com.mzcheckpoint.petelgeuse.Petelgeuse.FIGHT || b.state() == com.mzcheckpoint.petelgeuse.Petelgeuse.TRANSFORM)) { best = DeathScene.Category.BOSS; break; }
        boolean curse = curseHit(p);
        DeathScene.Category scope = SCOPES.get(p.getUUID());
        if (scope != null) best = best == null ? scope : DeathScene.max(best, scope);
        // WhaleFinale / Attacks hurt with magic(), generic() and explosion() (no attacker entity): the only reliable mark of "this player is in the Leviathan fight" is the participant list
        if (com.mzcheckpoint.lifaus.LifausService.isParticipant(p.getUUID())) best = DeathScene.Category.BOSS;
        for (Provider pr : PROVIDERS) {
            try {
                DeathScene.Category c = pr.categoryOf(p, source);
                if (c != null) best = best == null ? c : DeathScene.max(best, c);
            } catch (Throwable t) { System.err.println("[ZeroCheckpoint] DeathContext provider: " + t); }
        }
        boolean boss = best == DeathScene.Category.BOSS;
        if (curse && best == null) best = DeathScene.Category.CREATURE;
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
