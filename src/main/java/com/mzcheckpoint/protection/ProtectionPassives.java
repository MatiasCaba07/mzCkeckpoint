package com.mzcheckpoint.protection;

import static com.mzcheckpoint.protection.Protection.*;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Everything a protection does by itself. Stat levels of the original become vanilla attribute bonuses. */
public class ProtectionPassives implements ModInitializer {
    private static final Identifier STRENGTH = id("protection_strength"), TOUGH = id("protection_tough"),
            SPEED = id("protection_speed"), STEP = id("protection_step");

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }

    private static final class Memory {
        final Map<UUID, Long> attackers = new HashMap<>();   // who has attacked, and when
        final Map<UUID, Long> wounds = new HashMap<>();
        int momentum;
        int shares = 5;
    }

    private static final Map<UUID, Memory> MEMORY = new HashMap<>();
    private static final Map<UUID, LivingEntity> BLEEDING = new HashMap<>();
    private static final Map<UUID, int[]> WOUND = new HashMap<>();      // level, ticks
    private static boolean splitting;

    private static Memory memory(ServerPlayer p) { return MEMORY.computeIfAbsent(p.getUUID(), k -> new Memory()); }

    @Override
    public void onInitialize() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer p) || !avoids(p, source, amount));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (taken <= 0 || !(source.getEntity() instanceof ServerPlayer p) || entity == p) return;
            if (Protections.has(p, DEATH_GOD)) {          // wounds that keep bleeding
                int[] w = WOUND.computeIfAbsent(entity.getUUID(), k -> new int[2]);
                w[0] = Math.min(10, w[0] + 1);
                BLEEDING.put(entity.getUUID(), entity);
            }
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel sl) || !Protections.has(p, GARDENING)) return;
            if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) return;
            for (int i = 0; i < 3; i++)
                if (p.getRandom().nextInt(7) < 4)
                    for (ItemStack drop : net.minecraft.world.level.block.Block.getDrops(state, sl, pos, be)) {
                        net.minecraft.world.level.block.Block.popResource(sl, pos, drop.copyWithCount(1));
                        break;
                    }
        });
        ServerTickEvents.END_SERVER_TICK.register(ProtectionPassives::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { MEMORY.clear(); BLEEDING.clear(); WOUND.clear(); });
    }

    /** True when a protection makes this blow not happen. */
    private static boolean avoids(ServerPlayer p, DamageSource source, float amount) {
        if (Protections.has(p, LIGHTNING_CLOUD) && source.is(DamageTypeTags.IS_LIGHTNING)) return true;
        if (Protections.has(p, SUNBURN) && source.is(DamageTypeTags.IS_FIRE) && !p.isInLava()) return true;
        if (Protections.has(p, FIREPLAY) && source.is(DamageTypeTags.IS_EXPLOSION)) return true;
        Entity direct = source.getDirectEntity(), owner = source.getEntity();
        if (direct instanceof Projectile && Protections.has(p, ARROW_EVASION) && owner != p
                && (owner == null || owner.distanceTo(p) > 3)) {
            Vec3 side = direct.getDeltaMovement().multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2)
                    .scale(p.getRandom().nextBoolean() ? 0.6 : -0.6);
            p.push(side.x, 0.1, side.z);
            p.hurtMarked = true;
            return true;
        }
        if (owner instanceof LivingEntity attacker && attacker != p) {
            Memory m = memory(p);
            long now = p.level().getGameTime();
            Long seen = m.attackers.put(attacker.getUUID(), now);
            boolean remembered = seen != null && now - seen < 6000;
            // the first blow of a fight never lands
            if (Protections.has(p, INITIATIVE) && !remembered) return dodge(p);
            // what has attacked before is avoided half of the times
            if (Protections.has(p, SECOND_COMING) && remembered && p.getRandom().nextBoolean()) return dodge(p);
            // what was never seen is avoided, unless too slowed to move
            MobEffectInstance slow = p.getEffect(MobEffects.SLOWNESS);
            if (Protections.has(p, FIRST_SIGHT) && !remembered && (slow == null || slow.getAmplifier() < 2)) return dodge(p);
        }
        if (!splitting && Protections.has(p, TRISECTION)) return trisect(p, amount);
        return false;
    }

    private static boolean dodge(ServerPlayer p) {
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
        return true;
    }

    /** Three holders share one blow, five times; charges come back one every five minutes. */
    private static boolean trisect(ServerPlayer p, float amount) {
        List<ServerPlayer> circle = new ArrayList<>();
        for (ServerPlayer other : p.level().getServer().getPlayerList().getPlayers())
            if (other.isAlive() && Protections.has(other, TRISECTION) && circle.size() < 3) circle.add(other);
        Memory m = memory(p);
        if (circle.size() < 3 || !circle.contains(p) || m.shares <= 0 || amount < 2) return false;
        m.shares--;
        splitting = true;
        try {
            for (ServerPlayer member : circle) {
                member.invulnerableTime = 0;
                member.hurtServer((ServerLevel) member.level(), member.damageSources().magic(), amount / 3);
            }
        } finally {
            splitting = false;
        }
        p.displayClientMessage(Component.translatable("message.mzcheckpoint.protection.trisection", m.shares), true);
        return true;
    }

    private static void modify(ServerPlayer p, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation op) {
        AttributeInstance i = p.getAttribute(attribute);
        if (i == null) return;
        AttributeModifier current = i.getModifier(id);
        if (current != null && current.amount() == amount) return;
        i.removeModifier(id);
        if (amount != 0) i.addTransientModifier(new AttributeModifier(id, amount, op));
    }

    static void clear(ServerPlayer p) {
        modify(p, Attributes.ATTACK_DAMAGE, STRENGTH, 0, AttributeModifier.Operation.ADD_VALUE);
        modify(p, Attributes.ARMOR_TOUGHNESS, TOUGH, 0, AttributeModifier.Operation.ADD_VALUE);
        modify(p, Attributes.MOVEMENT_SPEED, SPEED, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(p, Attributes.STEP_HEIGHT, STEP, 0, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void remove(ServerPlayer p, Holder<MobEffect> effect) {
        if (p.hasEffect(effect)) p.removeEffect(effect);
    }

    private static void refresh(ServerPlayer p, Holder<MobEffect> effect, int level) {
        p.addEffect(new MobEffectInstance(effect, 60, level, true, false));
    }

    /** Stat levels of the original: 25 levels are about 2.5 points of attack. */
    private static int levels(ServerPlayer p, ServerLevel level) {
        long time = level.getDayTime() % 24000;
        boolean day = time < 12500, rain = level.isRaining();
        int n = 0;
        if (day && Protections.has(p, SUN)) n += 25;
        if (!day && Protections.has(p, MOON)) n += 25;
        if (rain && Protections.has(p, TEARY_SKIES)) n += 15;
        if (!rain && day && Protections.has(p, BLUE_SKIES)) n += 15;
        if (!day && Protections.has(p, NIGHT_SKIES)) n += 15;
        if ((time >= 23000 || time < 1000) && Protections.has(p, NEW_SKIES)) n += 15;
        if (Protections.has(p, HANDLING)) n += 25;
        if (p.getMainHandItem().isEmpty() && Protections.has(p, UNARMED_COMBAT)) n += 25;
        if (!p.getMainHandItem().isEmpty() && Protections.has(p, WEAPON_GOD)) n += 25;
        if (p.isOnFire() && Protections.has(p, FIREPLAY)) n += 10;
        if (Protections.has(p, SHEDDING_BLOOD)) n += (int) (30 * (1 - p.getHealth() / p.getMaxHealth()));
        return n;
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % 40 == 0) bleed();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            ServerLevel level = (ServerLevel) p.level();
            if (now % 6000 == 0) { Memory m = memory(p); m.shares = Math.min(5, m.shares + 1); }
            move(p, level);
            if (now % 10 != 0) continue;

            int n = levels(p, level);
            modify(p, Attributes.ATTACK_DAMAGE, STRENGTH, n * 0.1, AttributeModifier.Operation.ADD_VALUE);
            modify(p, Attributes.ARMOR_TOUGHNESS, TOUGH, n * 0.08, AttributeModifier.Operation.ADD_VALUE);

            if (Protections.has(p, DETOXIFICATION)) { remove(p, MobEffects.POISON); remove(p, MobEffects.WITHER); remove(p, MobEffects.HUNGER); remove(p, MobEffects.NAUSEA); }
            if (Protections.has(p, FOG)) { remove(p, MobEffects.BLINDNESS); remove(p, MobEffects.DARKNESS); }
            if (Protections.has(p, ANTI_MALIGNANCE)) {
                remove(p, MobEffects.BLINDNESS); remove(p, MobEffects.DARKNESS); remove(p, MobEffects.SLOWNESS);
                remove(p, MobEffects.WEAKNESS); remove(p, MobEffects.LEVITATION);
            }
            if (Protections.has(p, SUNBURN)) p.clearFire();
            food(p);
            if (Protections.has(p, SALT_REASONING)) taste(p);
            if (Protections.has(p, VEGETATION)) grow(p, level);
            if (Protections.has(p, OD_LAGNA) && p.getHealth() < p.getMaxHealth()) {
                refresh(p, MobEffects.REGENERATION, 2);
                level.sendParticles(ParticleTypes.FALLING_WATER, p.getX(), p.getY() + 1.4, p.getZ(), 6, 0.4, 0.3, 0.4, 0);
            }
            if (Protections.has(p, RIDING_ANIMALS) && p.getVehicle() instanceof LivingEntity mount)
                mount.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false));
            if (Protections.has(p, RIDING_VEHICLES) && p.getVehicle() != null && !(p.getVehicle() instanceof LivingEntity)) {
                Entity v = p.getVehicle();
                if (v.getDeltaMovement().horizontalDistanceSqr() < 0.6) {
                    v.setDeltaMovement(v.getDeltaMovement().multiply(1.15, 1, 1.15));
                    v.hurtMarked = true;
                }
            }
            if (Protections.has(p, ARROW_STRIKING) || Protections.has(p, WIND_READING)) sense(p, level);
        }
    }

    /** Running, walking on water, snow and air. */
    private static void move(ServerPlayer p, ServerLevel level) {
        Memory m = memory(p);
        boolean swift = Protections.has(p, SWIFT_RUNNING), wind = Protections.has(p, WIND_RUNNING), evade = Protections.has(p, WIND_EVASION);
        m.momentum = p.isSprinting() ? Math.min(60, m.momentum + 1) : Math.max(0, m.momentum - 4);
        double peak = (swift ? 0.5 : 0) + (wind || evade ? 1.0 : 0);
        double boost = Math.round(peak * m.momentum / 60.0 * 20) / 20.0;
        modify(p, Attributes.MOVEMENT_SPEED, SPEED, boost, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(p, Attributes.STEP_HEIGHT, STEP, m.momentum > 30 && peak > 0 ? 1.4 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (swift && p.horizontalCollision && p.isSprinting()) lift(p, 0.25);        // running up walls

        boolean onWater = Protections.has(p, LAKES) && !p.isShiftKeyDown()
                && level.getFluidState(BlockPos.containing(p.getX(), p.getY() - 0.1, p.getZ())).is(FluidTags.WATER)
                && !p.isUnderWater();
        boolean onAir = Protections.has(p, CLOUDS) && p.getY() >= 192 && !p.isShiftKeyDown() && !p.onGround()
                && p.getDeltaMovement().y < 0;
        if (onWater || onAir) {
            lift(p, 0);
            if (p.tickCount % 3 == 0)
                level.sendParticles(onWater ? ParticleTypes.SPLASH : ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 4, 0.3, 0, 0.3, 0);
        }
        if (Protections.has(p, SANDPLAY) && p.isInPowderSnow) lift(p, 0.1);
    }

    private static void lift(ServerPlayer p, double up) {
        Vec3 v = p.getKnownMovement();
        p.setDeltaMovement(v.x, up, v.z);
        p.hurtMarked = true;
        p.resetFallDistance();
    }

    /** Food cooked or prepared by the holder restores more: the holder's own meals stay blessed. */
    private static void food(ServerPlayer p) {
        boolean roasted = Protections.has(p, ROASTED_FOOD), king = Protections.has(p, FLAVOR_KING);
        if ((!roasted && !king) || !p.isUsingItem()) return;
        if (p.getUseItem().get(DataComponents.FOOD) == null) return;
        p.addEffect(new MobEffectInstance(MobEffects.SATURATION, king ? 4 : 2, 0));
        if (king) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
    }

    private static void taste(ServerPlayer p) {
        FoodProperties food = p.getMainHandItem().get(DataComponents.FOOD);
        if (food != null)
            p.displayClientMessage(Component.translatable("message.mzcheckpoint.protection.taste",
                    food.nutrition(), String.format("%.1f", food.saturation())), true);
    }

    /** Plants near the holder grow faster. */
    private static void grow(ServerPlayer p, ServerLevel level) {
        for (int i = 0; i < 12; i++) {
            BlockPos pos = p.blockPosition().offset(p.getRandom().nextInt(17) - 8, p.getRandom().nextInt(5) - 2, p.getRandom().nextInt(17) - 8);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock) state.randomTick(level, pos, level.getRandom());
        }
    }

    /** Arrows curve toward prey (Arrow Striking); moving things are felt through walls (Wind Reading). */
    private static void sense(ServerPlayer p, ServerLevel level) {
        if (Protections.has(p, WIND_READING))
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32),
                    e -> e != p && e.getDeltaMovement().horizontalDistanceSqr() > 0.001))
                level.sendParticles(p, ParticleTypes.CLOUD, true, true, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 2, 0.1, 0.1, 0.1, 0);
        if (!Protections.has(p, ARROW_STRIKING)) return;
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(48),
                s -> s.getOwner() == p && s.getDeltaMovement().lengthSqr() > 0.3)) {
            Vec3 heading = shot.getDeltaMovement().normalize();
            LivingEntity best = null;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, shot.getBoundingBox().inflate(24),
                    e -> e != p && e.isAlive() && !e.isAlliedTo(p))) {
                Vec3 to = e.getEyePosition().subtract(shot.position()).normalize();
                if (to.dot(heading) > 0.3 && (best == null || e.distanceToSqr(shot) < best.distanceToSqr(shot))) best = e;
            }
            if (best == null) continue;
            double speed = shot.getDeltaMovement().length();
            Vec3 want = best.getEyePosition().subtract(shot.position()).normalize();
            shot.setDeltaMovement(heading.lerp(want, 0.6).normalize().scale(speed));
            shot.hurtMarked = true;
        }
    }

    private static void bleed() {
        for (Iterator<Map.Entry<UUID, LivingEntity>> it = BLEEDING.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            LivingEntity e = entry.getValue();
            int[] w = WOUND.get(entry.getKey());
            if (w == null || e.isRemoved() || !e.isAlive() || ++w[1] > 30) {
                WOUND.remove(entry.getKey());
                it.remove();
                continue;
            }
            ServerLevel level = (ServerLevel) e.level();
            e.invulnerableTime = 0;
            e.hurtServer(level, level.damageSources().magic(), (float) (Math.pow(w[0], 1.2) * 0.5));
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, e.getX(), e.getY() + 1, e.getZ(), 3, 0.2, 0.3, 0.2, 0);
        }
    }

    /** Death God's Close Wound. */
    static boolean close(LivingEntity e) {
        WOUND.remove(e.getUUID());
        return BLEEDING.remove(e.getUUID()) != null;
    }

    static boolean open(LivingEntity e) {
        int[] w = WOUND.get(e.getUUID());
        if (w == null) return false;
        w[0] = 10;
        w[1] = 0;
        return true;
    }
}
