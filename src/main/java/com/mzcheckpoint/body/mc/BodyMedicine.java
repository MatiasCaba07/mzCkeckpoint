package com.mzcheckpoint.body.mc;

import com.mojang.serialization.Codec;
import com.mzcheckpoint.body.BodyBalance;
import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.body.BodyState;
import com.mzcheckpoint.body.MedState;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * Parte de servidor de la medicina (analgésicos, morfina, inyectores, dolor, adicción, adrenalina). La lógica está en {@link MedState} (pura);
 * aquí se aplican los efectos de poción y se consultan los datos del jugador. La adicción se guarda en el jugador y se conserva al morir.
 * UNVERIFIED APIs (1.21.11): MobEffectInstance(Holder, int, int, boolean, boolean, boolean), Player#getEffect(Holder), LivingEntity#removeEffect(Holder),
 * Level#getEntitiesOfClass, Enemy.
 */
final class BodyMedicine {
    private BodyMedicine() {}

    private static AttachmentType<String> MED_RAW;
    private static final Map<ServerPlayer, MedState> MEDS = new WeakHashMap<>();
    private static final Map<ServerPlayer, String> WRITTEN = new WeakHashMap<>();
    private static final Random RND = new Random();
    private static final java.util.Set<ServerPlayer> WITHDRAWAL = java.util.Collections.newSetFromMap(new WeakHashMap<>());

    static void init() {
        MED_RAW = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_med"), b -> b.persistent(Codec.STRING).copyOnDeath());
    }

    static MedState of(ServerPlayer p) {
        MedState m = MEDS.get(p);
        if (m == null) { m = MedState.decode(p.getAttachedOrElse(MED_RAW, "")); MEDS.put(p, m); }
        return m;
    }

    static void flushAndForget(ServerPlayer p) {
        MedState m = MEDS.get(p);
        if (m != null) save(p, m);
        MEDS.remove(p); WRITTEN.remove(p); WITHDRAWAL.remove(p);
    }

    private static void save(ServerPlayer p, MedState m) {
        String t = m.encode();
        if (!t.equals(WRITTEN.get(p))) { p.setAttached(MED_RAW, t); WRITTEN.put(p, t); }
    }

    /** Tras morir (o volver por la muerte): se corta la medicina en curso, la adicción se queda. */
    static void onDeathOrRestore(ServerPlayer p) {
        BodyNausea.clear(p);
        MedState m = of(p);
        m.clearAcute();
        for (Holder<MobEffect> e : new Holder[] {BodyEffects.MORPHINE, BodyEffects.PAINKILLER, BodyEffects.ADRENALINE_SPEED, BodyEffects.ADRENALINE_ATTACK_SPEED,
            BodyEffects.ADRENALINE_STRENGTH, BodyEffects.ADDICTION, BodyEffects.ADDICTION_INCREASE, BodyEffects.ADDICTION_ULTRA_INCREASE, BodyEffects.ADDICTION_DECREASE})
            p.removeEffect(e);
        save(p, m);
    }

    // ------------------------------------------------------------------ uso

    static int useTicks(MedicineItem.Kind k, BodyBalance b) {
        switch (k) {
            case BANDAGE: return b.bandageUseTicks();
            case PLASTER: return b.plasterUseTicks();
            case PAINKILLERS: return b.painkillerUseTicks();
            case MORPHINE: return b.morphineUseTicks();
            case MORPHINE_INJECTOR: return b.morphineInjectorUseTicks();
            default: return b.adrenalineUseTicks();
        }
    }

    private static int remaining(ServerPlayer p, Holder<MobEffect> e) { MobEffectInstance i = p.getEffect(e); return i == null ? 0 : Math.max(0, i.getDuration()); }

    /** Aplica el efecto de un ítem de medicina ya completado (las vendas y curitas las trata BodyService). */
    static boolean use(ServerPlayer p, MedicineItem.Kind kind, BodyBalance bal) {
        MedState m = of(p);
        switch (kind) {
            case PAINKILLERS:
                m.queuePainkiller(bal);
                return true;
            case MORPHINE:
                m.queueMorphine(bal, RND);
                return true;
            case MORPHINE_INJECTOR: {
                int base = MedState.randMorphineDuration(RND);
                int pain = Math.max(Math.round(base * 2.5f * 0.85f), remaining(p, BodyEffects.PAINKILLER));
                int morph = Math.max(Math.round(m.morphineEffectDuration(base) * 0.85f), remaining(p, BodyEffects.MORPHINE));
                p.addEffect(new MobEffectInstance(BodyEffects.MORPHINE, morph, 0, false, false));
                p.addEffect(new MobEffectInstance(BodyEffects.PAINKILLER, pain, 0, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 2520, 0, false, false));
                m.forceMaxSuppression();
                m.registerOpioidUse(true, m.isMedicalUse(), bal);
                save(p, m);
                return true;
            }
            case ADRENALINE_INJECTOR: {
                MobEffectInstance ab = p.getEffect(MobEffects.ABSORPTION);
                int dur = Math.max(MedState.ADRENALINE_DURATION, ab == null ? 0 : ab.getDuration());
                int amp = Math.max(1, ab == null ? 0 : ab.getAmplifier());
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, amp, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 140, 0, false, false));
                m.forceMaxSuppression();
                p.level().playSound(null, p, BodyEffects.HEARTBEAT, SoundSource.PLAYERS, 0.8F, 1.0F);
                return true;
            }
            default:
                return false;
        }
    }

    // ------------------------------------------------------------------ tick

    private static final Holder<MobEffect>[] FATIGUE = new Holder[] {MobEffects.DARKNESS, MobEffects.NAUSEA, MobEffects.MINING_FATIGUE, MobEffects.WEAKNESS};

    static void tick(ServerPlayer p, BodyState s, BodyBalance bal) {
        MedState m = of(p);
        boolean suppressed = p.hasEffect(BodyEffects.MORPHINE) || p.hasEffect(BodyEffects.PAINKILLER) || m.adrenalineLevel() >= 1;
        int fullyLost = 0;
        for (BodyPart part : BodyPart.all()) if (s.isLost(part) || s.health(part) <= 0) fullyLost++;
        if (p.tickCount % 20 == 0) { int n = threats(p, bal); m.threatNearby = n > 0; m.onThreat(n, bal); }
        float acuteBefore = m.acute;
        MedState.Out o = m.tick(s, suppressed, p.isSprinting(), fullyLost, bal, RND);
        if (acuteBefore < 0.7f && m.acute >= 0.7f && !suppressed) p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 0, false, false, true));
        if (o.painkiller) p.addEffect(new MobEffectInstance(BodyEffects.PAINKILLER, MedState.PAINKILLER_DURATION, 0, false, false));
        if (o.morphineTicks > 0) {
            p.addEffect(new MobEffectInstance(BodyEffects.MORPHINE, o.morphineTicks, 0, false, false));
            p.addEffect(new MobEffectInstance(BodyEffects.PAINKILLER, o.morphinePain, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 0, false, false));
        }
        if (o.fatigueTicks > 0) for (Holder<MobEffect> e : FATIGUE) if (!p.hasEffect(e)) p.addEffect(new MobEffectInstance(e, o.fatigueTicks, 0, false, false));
        if (p.tickCount % 10 == 0) { adrenalineEffects(p, s, m); withdrawal(p, m); pulses(p, m); }
        if (p.tickCount % 200 == 0) save(p, m);
    }

    private static int threats(ServerPlayer p, BodyBalance bal) {
        double r = bal.encounterRange();
        int n = 0;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(r), x -> x instanceof Enemy && x.isAlive())) {
            if (e instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == p) n++;
        }
        return n;
    }

    private static boolean healthy(BodyState s, BodyPart... parts) {
        for (BodyPart q : parts) if (s.isLost(q) || s.health(q) / s.maxHealth(q) <= 0.25) return false;
        return true;
    }

    private static void adrenalineEffects(ServerPlayer p, BodyState s, MedState m) {
        int level = m.adrenalineLevel();
        boolean active = level > 0 && healthy(s, BodyPart.HEAD, BodyPart.TORSO);
        boolean legs = healthy(s, BodyPart.LEG_L, BodyPart.LEG_R, BodyPart.FOOT_L, BodyPart.FOOT_R);
        boolean arms = healthy(s, BodyPart.ARM_L, BodyPart.ARM_R);
        combat(p, BodyEffects.ADRENALINE_SPEED, level, active && legs && !p.hasEffect(MobEffects.SPEED));
        combat(p, BodyEffects.ADRENALINE_ATTACK_SPEED, level, active && arms);
        combat(p, BodyEffects.ADRENALINE_STRENGTH, level, active && arms && !p.hasEffect(MobEffects.STRENGTH));
    }

    private static void combat(ServerPlayer p, Holder<MobEffect> e, int level, boolean active) {
        MobEffectInstance cur = p.getEffect(e);
        if (!active) { if (cur != null) p.removeEffect(e); return; }
        int amp = level - 1;
        if (cur != null && cur.getAmplifier() != amp) { p.removeEffect(e); cur = null; }
        if (cur == null) p.addEffect(new MobEffectInstance(e, -1, amp, false, false, true));
    }

    private static void ensure(ServerPlayer p, Holder<MobEffect> e, int ticks, int amp) {
        MobEffectInstance cur = p.getEffect(e);
        if (cur == null || cur.getAmplifier() != amp || cur.getDuration() < ticks - 30) p.addEffect(new MobEffectInstance(e, Math.max(2, ticks), amp, false, false));
    }

    private static void withdrawal(ServerPlayer p, MedState m) {
        if (!m.episodeActive()) {
            if (WITHDRAWAL.remove(p)) {
                // end of the episode: the symptoms it gave are removed (First Aid clears them the same way)
                p.removeEffect(BodyEffects.ADDICTION);
                p.removeEffect(MobEffects.DARKNESS); p.removeEffect(MobEffects.NAUSEA); p.removeEffect(MobEffects.WEAKNESS); p.removeEffect(MobEffects.SLOWNESS);
            }
            return;
        }
        WITHDRAWAL.add(p);
        int left = Math.max(2, m.episodeLeft);
        int amp = m.addictionNormalized() >= 0.75f ? 1 : 0;
        ensure(p, BodyEffects.ADDICTION, left, 0);
        if (m.hasFlag(MedState.EP_DARK)) ensure(p, MobEffects.DARKNESS, left, 0);
        if (m.hasFlag(MedState.EP_NAUSEA)) ensure(p, MobEffects.NAUSEA, left, 0);
        if (m.hasFlag(MedState.EP_WEAK)) ensure(p, MobEffects.WEAKNESS, left, amp);
        if (m.hasFlag(MedState.EP_SLOW)) ensure(p, MobEffects.SLOWNESS, left, amp);
    }

    private static void pulses(ServerPlayer p, MedState m) {
        Holder<MobEffect> want = m.pulseTicks > 0 ? (m.pulseType == 1 ? BodyEffects.ADDICTION_INCREASE : m.pulseType == 2 ? BodyEffects.ADDICTION_ULTRA_INCREASE
            : m.pulseType == 3 ? BodyEffects.ADDICTION_DECREASE : null) : null;
        for (Holder<MobEffect> e : new Holder[] {BodyEffects.ADDICTION_INCREASE, BodyEffects.ADDICTION_ULTRA_INCREASE, BodyEffects.ADDICTION_DECREASE}) {
            if (e == want) ensure(p, e, m.pulseTicks, 0); else if (p.hasEffect(e)) p.removeEffect(e);
        }
    }

    /** Estado de medicina para el indicador del dueño. */
    static BodyHudPayload hud(ServerPlayer p, BodyState s) {
        MedState m = of(p);
        MobEffectInstance mo = p.getEffect(BodyEffects.MORPHINE);
        int flags = p.hasEffect(BodyEffects.PAINKILLER) ? 1 : 0;
        if (m.episodeActive()) flags |= (m.episodeFlags & 0x1F) << 1;
        if (m.pulseTicks > 0) flags |= m.pulseType == 1 ? 1 << 6 : m.pulseType == 2 ? 1 << 7 : 1 << 8;
        if (s.isDowned()) flags |= 1 << 9 | (Math.max(0, (s.balance().knockdownMaxTicks() - s.downedTicks()) / 20) & 0xFFFF) << 10;   // bit 9: derribado; desde el bit 10: segundos que quedan
        int pain = Math.max(m.painLevel, m.addictionPainLevel());
        return BodyHudPayload.of(s, pain, m.adrenalineLevel(), mo == null ? 0 : mo.getDuration(), flags, Math.round(m.addiction));
    }

    /** Daño recibido: baja la adrenalina un poco (First Aid registerAdrenalineDamage). */
    static void onDamageTaken(ServerPlayer p, float lost) { of(p).onDamageTaken(lost); }

    /** El jugador golpeó algo: adrenalina por atacar. */
    static void onAttack(ServerPlayer p, BodyBalance bal) { of(p).onAttack(1.0f, bal); }
}
