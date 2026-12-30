package com.mzcheckpoint.body.mc;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Efectos de poción y sonidos de la medicina (de First Aid): analgésico, morfina, adrenalina (velocidad, velocidad de ataque, fuerza) y adicción.
 * Registrarlos con {@link #init()} antes que los ítems. UNVERIFIED APIs (1.21.11): Registry#registerForHolder, MobEffect#addAttributeModifier(Holder, Identifier, double, Operation).
 */
public final class BodyEffects {
    private BodyEffects() {}

    private static final class Fx extends MobEffect { Fx(MobEffectCategory c, int color) { super(c, color); } }

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath("mzcheckpoint", n); }
    private static Holder<MobEffect> reg(String n, MobEffect e) { return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id(n), e); }

    public static Holder<MobEffect> MORPHINE, PAINKILLER, ADRENALINE_SPEED, ADRENALINE_ATTACK_SPEED, ADRENALINE_STRENGTH,
        ADDICTION_INCREASE, ADDICTION_ULTRA_INCREASE, ADDICTION_DECREASE, ADDICTION;
    public static SoundEvent USE_BANDAGE, TAKE_PILLS, INJECTION, DEFIBRILLATOR, HEARTBEAT, TINNITUS;
    private static boolean done;

    private static SoundEvent sound(String n) {
        Identifier i = id(n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, i, SoundEvent.createVariableRangeEvent(i));
    }

    public static void init() {
        if (done) return;
        done = true;
        MORPHINE = reg("morphine", new Fx(MobEffectCategory.BENEFICIAL, 3549));
        PAINKILLER = reg("painkiller", new Fx(MobEffectCategory.BENEFICIAL, 7259647));
        ADRENALINE_SPEED = reg("adrenaline_speed", new Fx(MobEffectCategory.BENEFICIAL, 8181940)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("adrenaline_speed"), 0.04, Operation.ADD_MULTIPLIED_TOTAL));
        ADRENALINE_ATTACK_SPEED = reg("adrenaline_attack_speed", new Fx(MobEffectCategory.BENEFICIAL, 16765567)
            .addAttributeModifier(Attributes.ATTACK_SPEED, id("adrenaline_attack_speed"), 0.04, Operation.ADD_MULTIPLIED_TOTAL));
        ADRENALINE_STRENGTH = reg("adrenaline_strength", new Fx(MobEffectCategory.BENEFICIAL, 15625057)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, id("adrenaline_strength"), 0.6, Operation.ADD_VALUE));
        ADDICTION_INCREASE = reg("addiction_increase", new Fx(MobEffectCategory.HARMFUL, 15245472));
        ADDICTION_ULTRA_INCREASE = reg("addiction_ultra_increase", new Fx(MobEffectCategory.HARMFUL, 16738922));
        ADDICTION_DECREASE = reg("addiction_decrease", new Fx(MobEffectCategory.BENEFICIAL, 9486480));
        ADDICTION = reg("addiction", new Fx(MobEffectCategory.HARMFUL, 13148872));
        USE_BANDAGE = sound("body.use_bandage");
        TAKE_PILLS = sound("body.take_pills");
        INJECTION = sound("body.injection");
        DEFIBRILLATOR = sound("body.defibrillator_use");
        HEARTBEAT = sound("body.heartbeat");
        TINNITUS = sound("body.tinnitus");
    }
}
