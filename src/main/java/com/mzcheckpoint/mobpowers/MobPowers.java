package com.mzcheckpoint.mobpowers;

import com.mojang.serialization.Codec;
import com.mzcheckpoint.cult.Cultist;
import com.mzcheckpoint.port.PortSounds;
import com.mzcheckpoint.protection.Protection;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * Mobs born with power: magic, divine protections, the Cult's unseen hands and a rare Lion's Heart. Each mob rolls
 * once and keeps it. Chances follow hahueuh 2.6.3 (NoiiLive).
 */
public class MobPowers implements ModInitializer {
    private static final String[] SPELLS = {"shamak", "minya", "el_minya", "ul_shamak"};
    private static final Protection[] GIFTS = {Protection.INITIATIVE, Protection.SECOND_COMING, Protection.ARROW_EVASION,
            Protection.LIGHTNING_CLOUD, Protection.SUNBURN, Protection.FIREPLAY, Protection.DETOXIFICATION,
            Protection.ANTI_MALIGNANCE, Protection.WIND_EVASION, Protection.WEAPON_GOD, Protection.SHEDDING_BLOOD};

    private static AttachmentType<List<String>> POWERS;
    private static final Set<Mob> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<UUID, Integer> COOLDOWN = new HashMap<>(), HEART = new HashMap<>();
    private static final Map<UUID, Set<UUID>> SEEN = new HashMap<>();

    @Override
    public void onInitialize() {
        POWERS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "mob_powers"),
                b -> b.persistent(Codec.STRING.listOf()));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof Mob mob) || !eligible(mob)) return;
            if (mob.getAttached(POWERS) == null) mob.setAttached(POWERS, roll(mob));
            if (!mob.getAttachedOrElse(POWERS, List.of()).isEmpty()) ACTIVE.add(mob);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> ACTIVE.remove(entity));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof Mob mob)) return true;
            List<String> powers = mob.getAttachedOrElse(POWERS, List.of());
            if (powers.isEmpty()) return true;
            long now = mob.level().getGameTime();
            if (powers.contains("lionsheart")) {
                // time stops for the body for five seconds, then needs ten to recover
                Integer since = HEART.get(mob.getUUID());
                if (since == null || now - since > 300) { HEART.put(mob.getUUID(), (int) now); PortSounds.play(mob, "lionsheart_activate"); return false; }
                if (now - since < 100) return false;
            }
            if (has(powers, Protection.LIGHTNING_CLOUD) && source.is(DamageTypeTags.IS_LIGHTNING)) return false;
            if (has(powers, Protection.SUNBURN) && source.is(DamageTypeTags.IS_FIRE) && !mob.isInLava()) return false;
            if (has(powers, Protection.FIREPLAY) && source.is(DamageTypeTags.IS_EXPLOSION)) return false;
            if (has(powers, Protection.ARROW_EVASION) && source.getDirectEntity() instanceof Projectile) return false;
            if (source.getEntity() instanceof LivingEntity attacker) {
                boolean known = !SEEN.computeIfAbsent(mob.getUUID(), k -> new HashSet<>()).add(attacker.getUUID());
                if (!known && has(powers, Protection.INITIATIVE)) return false;
                if (known && has(powers, Protection.SECOND_COMING) && mob.getRandom().nextBoolean()) return false;
            }
            return true;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 != 0) return;
            for (Mob mob : new ArrayList<>(ACTIVE))
                if (mob.isAlive() && !mob.isRemoved() && !mob.isNoAi() && mob.level() instanceof ServerLevel level) act(mob, level);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { ACTIVE.clear(); COOLDOWN.clear(); HEART.clear(); SEEN.clear(); });
    }

    private static boolean eligible(Mob mob) {
        EntityType<?> t = mob.getType();
        return mob instanceof Cultist || t == EntityType.VILLAGER || t == EntityType.WITCH || t == EntityType.PILLAGER
                || t == EntityType.VINDICATOR || t == EntityType.EVOKER;
    }

    private static List<String> roll(Mob mob) {
        List<String> out = new ArrayList<>();
        var random = mob.getRandom();
        if (random.nextInt(100) < 5) {
            out.add(SPELLS[random.nextInt(SPELLS.length)]);
            if (random.nextInt(100) < 35) out.add(SPELLS[random.nextInt(SPELLS.length)]);
        }
        if (random.nextInt(100) < 15) out.add(GIFTS[random.nextInt(GIFTS.length)].id());
        if (mob instanceof Cultist.Champion || ((mob instanceof Cultist.Leader || mob instanceof Cultist.LeaderF) && random.nextInt(10) == 0))
            out.add("sloth");
        if (random.nextInt(100) == 0) out.add("lionsheart");
        return out;
    }

    private static boolean has(List<String> powers, Protection p) { return powers.contains(p.id()); }

    private static void passive(Mob mob, List<String> powers) {
        if (has(powers, Protection.DETOXIFICATION)) { mob.removeEffect(MobEffects.POISON); mob.removeEffect(MobEffects.WITHER); }
        if (has(powers, Protection.ANTI_MALIGNANCE)) { mob.removeEffect(MobEffects.BLINDNESS); mob.removeEffect(MobEffects.SLOWNESS); mob.removeEffect(MobEffects.WEAKNESS); }
        if (has(powers, Protection.WIND_EVASION)) mob.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 1, true, false));
        if (has(powers, Protection.WEAPON_GOD) || (has(powers, Protection.SHEDDING_BLOOD) && mob.getHealth() < mob.getMaxHealth() / 2))
            mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 40, 0, true, false));
    }

    private static void act(Mob mob, ServerLevel level) {
        List<String> powers = mob.getAttachedOrElse(POWERS, List.of());
        passive(mob, powers);
        LivingEntity foe = mob.getTarget() != null ? mob.getTarget() : mob.getLastHurtByMob();
        if (foe == null || !foe.isAlive() || foe.level() != level || mob.distanceToSqr(foe) > 400 || !mob.hasLineOfSight(foe)) return;
        if (foe instanceof ServerPlayer p && (p.isCreative() || p.isSpectator())) return;
        int now = level.getServer().getTickCount();
        if (now < COOLDOWN.getOrDefault(mob.getUUID(), 0)) return;
        List<String> attacks = new ArrayList<>();
        for (String s : powers) if (s.equals("sloth") || Arrays.asList(SPELLS).contains(s)) attacks.add(s);
        if (attacks.isEmpty()) return;
        String chosen = attacks.get(mob.getRandom().nextInt(attacks.size()));
        COOLDOWN.put(mob.getUUID(), now + 200);
        switch (chosen) {
            case "shamak" -> {
                PortSounds.play(mob, "shamak_use");
                trail(level, ParticleTypes.LARGE_SMOKE, mob, foe);
                foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            }
            case "minya" -> { PortSounds.play(mob, "minya_shoot"); trail(level, ParticleTypes.END_ROD, mob, foe); magic(mob, level, foe, 6); }
            case "el_minya" -> { PortSounds.play(mob, "minya_explode"); trail(level, ParticleTypes.END_ROD, mob, foe); magic(mob, level, foe, 10); }
            case "ul_shamak" -> {
                PortSounds.play(mob, "blackhole_summon");
                trail(level, ParticleTypes.SQUID_INK, mob, foe);
                magic(mob, level, foe, 8);
                foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3));
            }
            default -> {       // unseen hands: seize, lift and crush
                PortSounds.play(mob, "unseen_hand_use");
                trail(level, ParticleTypes.SMOKE, mob, foe);
                foe.setDeltaMovement(0, 0.8, 0);
                foe.hurtMarked = true;
                magic(mob, level, foe, 7);
            }
        }
    }

    private static void magic(Mob mob, ServerLevel level, LivingEntity foe, float damage) {
        foe.hurtServer(level, level.damageSources().indirectMagic(mob, mob), damage);
    }

    private static void trail(ServerLevel level, ParticleOptions particle, Mob from, LivingEntity to) {
        Vec3 a = from.getEyePosition(), d = to.getEyePosition().subtract(a);
        for (int i = 1; i <= 16; i++) {
            Vec3 at = a.add(d.scale(i / 16.0));
            level.sendParticles(particle, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0);
        }
    }
}
