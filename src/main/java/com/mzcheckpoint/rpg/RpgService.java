package com.mzcheckpoint.rpg;

import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.campaign.ArcFiles;
import com.mzcheckpoint.campaign.ArcService;
import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.leviathan.LeviathanPart;
import com.mzcheckpoint.npc.NpcEntity;
import com.mzcheckpoint.worldgen.RezeroCommand;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * Núcleo del modo RPG (servidor, con autoridad): activación por mundo, combate de acción, resistencia y progresión.
 * Todo mundo nuevo nace activado; los existentes no cambian salvo con /zerorpg activar.
 * SIN COMPILAR NI PROBAR.
 */
public final class RpgService implements ModInitializer {
    private static final Identifier VIGOR_ID = Identifier.fromNamespaceAndPath("mzcheckpoint", "rpg_vigor");
    private static final int BASE_STAMINA = 100, STAMINA_PER_LEVEL = 10;
    private static final int DODGE_COST = 30, DODGE_COST_LIGHT = 20, DODGE_COOLDOWN = 14, DODGE_IFRAMES = 8, DODGE_IFRAMES_LIGHT = 11;
    private static final int HEAVY_COST = 35, HEAVY_COOLDOWN = 22, HEAVY_WINDUP = 9;
    private static final int GUARD_COST = 15, GUARD_COOLDOWN = 18, PARRY_WINDOW = 6, PARRY_WINDOW_REFLEX = 10;
    private static final int STAMINA_DELAY = 20, COMBO_TICKS = 40, MAX_COMBO = 3, OUT_OF_COMBAT = 160;
    private static final double HEAVY_REACH = 3.5;
    /** Las muertes de guion usan daños enormes: no se esquivan ni se desvían. */
    private static final float SCRIPTED_DAMAGE = 1000.0F;
    /** Desde esta vida máxima el enemigo cuenta como jefe: la experiencia es para todos los cercanos. */
    private static final float BOSS_HEALTH = 100.0F;
    /** Hambre fija: por debajo de 18 no hay regeneración vanilla y por encima de 6 se puede correr. */
    private static final int FIXED_FOOD = 17;

    /** Estado de combate, solo en memoria. */
    private static final class Fight {
        float stamina = BASE_STAMINA;
        int staminaAt, dodgeAt, heavyAt, guardAt, invulnerableUntil, parryUntil, strikeAt, comboUntil, combo;
        int hurtAt = -OUT_OF_COMBAT;
        RpgStatePayload sent;
    }

    private static final Map<UUID, Fight> fights = new HashMap<>();
    private static RpgWorldState state = new RpgWorldState();
    private static Path file;
    /** Falso si el archivo existe pero no se puede leer: no se sobrescribe. */
    private static boolean writable, dirty, creating;
    private static int ticks;

    public static boolean enabled() { return state.enabled; }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(RpgStatePayload.TYPE, RpgStatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RpgActionPayload.TYPE, RpgActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RpgActionPayload.TYPE,
            (payload, ctx) -> ctx.server().execute(() -> act(ctx.player(), payload)));
        RpgSurvival.register();
        Rewind.PLAYER_STATE.register("rpg",
            p -> state.enabled ? state.profile(p.getUUID()).copy() : null,
            (ServerPlayer p, RpgProfile saved) -> {
                if (!state.enabled) return;
                state.profiles.put(p.getUUID(), saved.copy());
                dirty = true;
                applyVigor(p);
            });

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            reset();
            creating = ArcService.isCreating(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(RpgService::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> save());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            fights.put(handler.getPlayer().getUUID(), new Fight());
            applyVigor(handler.getPlayer());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> fights.remove(handler.getPlayer().getUUID()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            fights.put(newPlayer.getUUID(), new Fight());
            applyVigor(newPlayer);
            if (!alive && state.enabled) newPlayer.setHealth(newPlayer.getMaxHealth());
        });
        ServerTickEvents.END_SERVER_TICK.register(RpgService::tick);

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
            !(state.enabled && entity instanceof ServerPlayer p && source.getEntity() != null && amount < SCRIPTED_DAMAGE
                && evaded(p, source.getEntity())));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (!state.enabled || taken <= 0) return;
            if (entity instanceof ServerPlayer p) fight(p).hurtAt = ticks;
            if (source.getEntity() instanceof ServerPlayer p && source.getDirectEntity() == p) {
                Fight f = fight(p);
                f.combo = Math.min(MAX_COMBO, f.combo + 1);
                f.comboUntil = ticks + COMBO_TICKS;
                f.hurtAt = ticks;
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (state.enabled) reward(entity, source.getEntity());
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerorpg").requires(RezeroCommand::allowed)
                .then(Commands.literal("activar").executes(ctx -> toggle(ctx.getSource().getServer(), true,
                    text -> ctx.getSource().sendSuccess(() -> text, true))))
                .then(Commands.literal("desactivar").executes(ctx -> toggle(ctx.getSource().getServer(), false,
                    text -> ctx.getSource().sendSuccess(() -> text, true))))));
    }

    // ------------------------------------------------------------------ archivo

    private static void reset() {
        fights.clear();
        state = new RpgWorldState();
        file = null;
        writable = dirty = creating = false;
        ticks = 0;
    }

    private static void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("rpg.properties");
        ArcFiles.Loaded<RpgWorldState> loaded = ArcFiles.load(file, RpgWorldState::read);
        writable = loaded.status() != ArcFiles.Status.BLOCKED;
        if (loaded.status() == ArcFiles.Status.OK) state = loaded.value();
        else if (!writable) System.out.println("[mzcheckpoint] rpg: " + loaded.error());
        else if (creating) {
            state.enabled = true;
            dirty = true;
            save();
        }
    }

    private static void save() {
        if (!dirty || !writable || file == null) return;
        try {
            ArcFiles.write(file, state.toProperties());
            dirty = false;
        } catch (IOException e) {
            System.out.println("[mzcheckpoint] rpg: no se pudo guardar: " + e);
        }
    }

    private static int toggle(MinecraftServer server, boolean on, java.util.function.Consumer<Component> reply) {
        if (!writable) {
            reply.accept(Component.translatable("rpg.mzcheckpoint.blocked"));
            return 0;
        }
        state.enabled = on;
        dirty = true;
        save();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            applyVigor(p);
            fight(p).sent = null;
            send(p, fight(p));
        }
        reply.accept(Component.translatable(on ? "rpg.mzcheckpoint.enabled" : "rpg.mzcheckpoint.disabled"));
        return 1;
    }

    // ------------------------------------------------------------------ tick

    private static Fight fight(ServerPlayer p) { return fights.computeIfAbsent(p.getUUID(), k -> new Fight()); }

    private static int maxStamina(RpgProfile profile) {
        return BASE_STAMINA + STAMINA_PER_LEVEL * profile.level(RpgAttribute.AGUANTE);
    }

    private static boolean playing(ServerPlayer p) { return p.isAlive() && !p.isCreative() && !p.isSpectator(); }

    private static void tick(MinecraftServer server) {
        ticks++;
        if (ticks % 200 == 0) save();
        if (!state.enabled) {
            if (ticks % 20 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) send(p, fight(p));
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Fight f = fight(p);
            if (playing(p)) {
                RpgProfile profile = state.profile(p.getUUID());
                feed(p);
                if (ticks >= f.staminaAt) f.stamina = Math.min(maxStamina(profile), f.stamina + 1.5F);
                if (f.combo > 0 && ticks > f.comboUntil) f.combo = 0;
                if (f.strikeAt != 0 && ticks >= f.strikeAt) {
                    f.strikeAt = 0;
                    strike(p, f, profile);
                }
                int every = profile.has(RpgSkill.SEGUNDO_ALIENTO) ? 20 : 40;
                if (ticks - f.hurtAt >= OUT_OF_COMBAT && ticks % every == 0 && p.getHealth() < p.getMaxHealth()) p.heal(1.0F);
            }
            if (ticks % 2 == 0) send(p, f);
        }
    }

    /** Sin barra de hambre: lo que se come por encima del valor fijo cura, y el hambre nunca baja. */
    private static void feed(ServerPlayer p) {
        int food = p.getFoodData().getFoodLevel();
        if (food > FIXED_FOOD) p.heal((food - FIXED_FOOD) * 2.0F);
        if (food != FIXED_FOOD) p.getFoodData().setFoodLevel(FIXED_FOOD);
        p.getFoodData().setSaturation(0.0F);
    }

    private static void send(ServerPlayer p, Fight f) {
        if (!ServerPlayNetworking.canSend(p, RpgStatePayload.TYPE)) return;
        RpgProfile profile = state.enabled ? state.profile(p.getUUID()) : new RpgProfile();
        RpgStatePayload now = new RpgStatePayload(state.enabled, profile.xp(), profile.level(RpgAttribute.VIGOR),
            profile.level(RpgAttribute.AGUANTE), profile.level(RpgAttribute.FUERZA), profile.skillBits(),
            Math.round(f.stamina), maxStamina(profile), f.combo);
        if (now.equals(f.sent)) return;
        f.sent = now;
        ServerPlayNetworking.send(p, now);
    }

    private static void applyVigor(ServerPlayer p) {
        AttributeInstance health = p.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        int level = state.enabled ? state.profile(p.getUUID()).level(RpgAttribute.VIGOR) : 0;
        health.removeModifier(VIGOR_ID);
        if (level > 0)
            health.addOrReplacePermanentModifier(new AttributeModifier(VIGOR_ID, 2.0 * level, AttributeModifier.Operation.ADD_VALUE));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    // ------------------------------------------------------------------ acciones

    private static void act(ServerPlayer p, RpgActionPayload a) {
        if (!state.enabled || !p.isAlive() || p.isSpectator()) return;
        Fight f = fight(p);
        RpgProfile profile = state.profile(p.getUUID());
        switch (a.action()) {
            case RpgActionPayload.DODGE -> dodge(p, f, profile, a.forward(), a.side());
            case RpgActionPayload.HEAVY -> {
                if (ticks < f.heavyAt || locked(p) || !spend(f, HEAVY_COST)) return;
                f.heavyAt = ticks + HEAVY_COOLDOWN;
                f.strikeAt = ticks + HEAVY_WINDUP;
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 0.6F);
            }
            case RpgActionPayload.GUARD -> {
                if (ticks < f.guardAt || !spend(f, GUARD_COST)) return;
                f.guardAt = ticks + GUARD_COOLDOWN;
                f.parryUntil = ticks + (profile.has(RpgSkill.REFLEJOS) ? PARRY_WINDOW_REFLEX : PARRY_WINDOW);
                p.swing(InteractionHand.OFF_HAND, true);
            }
            case RpgActionPayload.RAISE -> {
                RpgAttribute[] all = RpgAttribute.values();
                if (a.index() >= 0 && a.index() < all.length && profile.raise(all[a.index()])) {
                    dirty = true;
                    applyVigor(p);
                }
            }
            case RpgActionPayload.LEARN -> {
                RpgSkill[] all = RpgSkill.values();
                if (a.index() >= 0 && a.index() < all.length && profile.learn(all[a.index()])) dirty = true;
            }
            case RpgActionPayload.EQUIP, RpgActionPayload.OFFHAND, RpgActionPayload.UNEQUIP, RpgActionPayload.DROP ->
                RpgInventory.act(p, a.action(), a.index());
            default -> { }
        }
    }

    /** Montado o inmovilizado por una escena (velocidad anulada): no se ataca ni se esquiva. */
    private static boolean locked(ServerPlayer p) {
        return p.isPassenger() || p.getAttributeValue(Attributes.MOVEMENT_SPEED) <= 0.001;
    }

    private static boolean spend(Fight f, int cost) {
        if (f.stamina < cost) return false;
        f.stamina -= cost;
        f.staminaAt = ticks + STAMINA_DELAY;
        return true;
    }

    private static void dodge(ServerPlayer p, Fight f, RpgProfile profile, float forward, float side) {
        if (ticks < f.dodgeAt || !p.onGround() || locked(p) || !Float.isFinite(forward) || !Float.isFinite(side)) return;
        boolean light = profile.has(RpgSkill.PASO_LIGERO);
        if (!spend(f, light ? DODGE_COST_LIGHT : DODGE_COST)) return;
        double fw = Math.max(-1, Math.min(1, forward)), sd = Math.max(-1, Math.min(1, side));
        if (fw == 0 && sd == 0) fw = -1;
        double yaw = Math.toRadians(p.getYRot());
        Vec3 ahead = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), left = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 dir = ahead.scale(fw).add(left.scale(sd)).normalize().scale(0.95);
        p.setDeltaMovement(dir.x, 0.18, dir.z);
        p.hurtMarked = true;
        f.dodgeAt = ticks + DODGE_COOLDOWN;
        f.invulnerableUntil = ticks + (light ? DODGE_IFRAMES_LIGHT : DODGE_IFRAMES);
        f.strikeAt = 0;     // esquivar cancela el golpe cargado
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.2, p.getZ(), 6, 0.2, 0.05, 0.2, 0.01);
    }

    /** Verdadero si el golpe no entra: en plena esquiva o desviado con la guardia a tiempo. */
    private static boolean evaded(ServerPlayer p, Entity attacker) {
        Fight f = fight(p);
        if (ticks < f.invulnerableUntil) return true;
        if (ticks >= f.parryUntil) return false;
        f.parryUntil = 0;
        f.stamina = Math.min(maxStamina(state.profile(p.getUUID())), f.stamina + GUARD_COST * 2);
        f.combo = MAX_COMBO;
        f.comboUntil = ticks + COMBO_TICKS;
        f.invulnerableUntil = ticks + 6;
        if (attacker instanceof LivingEntity l && l.distanceToSqr(p) < 16.0) l.knockback(0.8, p.getX() - l.getX(), p.getZ() - l.getZ());
        sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.6F);
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.2, p.getZ(), 10, 0.3, 0.3, 0.3, 0.2);
        return true;
    }

    /** El golpe del ataque pesado, al terminar la preparación. Nunca alcanza a jugadores ni a personajes. */
    private static void strike(ServerPlayer p, Fight f, RpgProfile profile) {
        if (locked(p)) return;
        ServerLevel level = (ServerLevel) p.level();
        double cone = profile.has(RpgSkill.TAJO_AMPLIO) ? -1.0 : 0.35;
        float damage = (float) (p.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.6)
            + profile.level(RpgAttribute.FUERZA) + 2.0F * f.combo;
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        boolean whaleHit = false;
        for (Entity e : level.getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(HEAVY_REACH), t -> t != p && hostile(t))) {
            boolean whale = e instanceof LeviathanPart || e instanceof LeviathanEntity;
            if (whale && whaleHit) continue;        // sus partes cuentan como un solo enemigo
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.lengthSqr() > 1.0E-4 && to.normalize().dot(look) < cone) continue;
            if (!whale && !p.hasLineOfSight(e)) continue;
            if (e instanceof LivingEntity l) l.invulnerableTime = 0;
            if (e.hurtServer(level, level.damageSources().playerAttack(p), damage)) {
                if (e instanceof LivingEntity l) l.knockback(0.9, p.getX() - l.getX(), p.getZ() - l.getZ());
                whaleHit |= whale;
            }
        }
        f.combo = 0;
        p.swing(InteractionHand.MAIN_HAND, true);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX() + look.x * 1.5, p.getY() + 1.1, p.getZ() + look.z * 1.5, 1, 0, 0, 0, 0);
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
    }

    private static boolean hostile(Entity e) {
        if (e instanceof Player || e instanceof NpcEntity) return false;
        if (e instanceof LeviathanPart || e instanceof LeviathanEntity) return true;
        if (!e.isAlive()) return false;
        return e instanceof Enemy || (e instanceof Mob m && m.getTarget() instanceof Player);
    }

    private static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    // ------------------------------------------------------------------ recompensas

    private static void reward(LivingEntity dead, Entity killer) {
        if (!(dead instanceof Enemy || dead instanceof LeviathanEntity) || !(dead.level() instanceof ServerLevel level)) return;
        int xp = Math.max(1, Math.min(600, Math.round(dead.getMaxHealth() / 2)));
        if (dead.getMaxHealth() >= BOSS_HEALTH) {
            for (ServerPlayer p : level.players()) if (playing(p) && p.distanceToSqr(dead) < 96.0 * 96.0) grant(p, xp);
        } else if (killer instanceof ServerPlayer p && playing(p)) {
            grant(p, xp);
        }
    }

    private static void grant(ServerPlayer p, int xp) {
        RpgProfile profile = state.profile(p.getUUID());
        int before = profile.rank();
        profile.addXp(xp);
        dirty = true;
        if (profile.rank() > before)
            p.displayClientMessage(Component.translatable("rpg.mzcheckpoint.rank_up", profile.rank()), true);
    }
}
