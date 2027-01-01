package com.mzcheckpoint.body.mc;

import com.mzcheckpoint.body.BodyEvent;
import com.mzcheckpoint.body.BodyState;
import com.mzcheckpoint.body.enh.InjuryEffects;
import com.mzcheckpoint.body.enh.InjuryOrigin;
import com.mzcheckpoint.body.enh.ItemTrauma;
import com.mzcheckpoint.body.enh.MedicalSettings;
import com.mzcheckpoint.body.enh.MedicalState;
import com.mzcheckpoint.body.enh.WoundImpact;
import com.mzcheckpoint.body.enh.Wound;
import com.mzcheckpoint.body.enh.content.treatment.WoundCare;
import com.mzcheckpoint.body.enh.BloodRules;
import com.mzcheckpoint.body.enh.AntibioticState;
import com.mzcheckpoint.body.enh.content.MedicalAction;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.WeakHashMap;

/**
 * Trauma de First Aid Enhanced (heridas, sangrado interno y externo, fracturas, quemaduras, dolor, sangre, infección) conectado al cuerpo propio.
 * El modelo es {@link MedicalState} (código puro adaptado, ver LICENSE_FIRSTAID_ENHANCED.md); esta clase es el pegamento con Minecraft y con {@link BodyState}.
 * Las partes de Enhanced se corresponden una a una con las del mod (cabeza, torso, brazos, piernas, pies).
 * Ya conectado: impactos (cortes, perforaciones, golpes, caídas, calor), tick por segundo, curación natural hacia las partes, daño por infección e isquemia,
 * muerte por pérdida de sangre, y reducción de movilidad y destreza. Pendiente de sus etapas: efectos de estado (iconos), pantalla de tratamiento, ítems.
 * UNVERIFIED APIs (1.21.11): DamageTypeTags.IS_FALL/IS_FIRE/IS_EXPLOSION/IS_PROJECTILE, BuiltInRegistries.ITEM#getKey, AttributeInstance#addOrReplacePermanentModifier.
 */
public final class BodyTrauma {
    private BodyTrauma() {}

    private static AttachmentType<String> RAW;
    private static final Identifier MOBILITY = Identifier.fromNamespaceAndPath("mzcheckpoint", "trauma_mobility");
    private static final Identifier DEXTERITY = Identifier.fromNamespaceAndPath("mzcheckpoint", "trauma_dexterity");
    static final MedicalSettings SETTINGS = new MedicalSettings();
    private static final Random RAND = new Random();
    private static final Map<ServerPlayer, MedicalState> STATES = new WeakHashMap<>();
    private static final Map<ServerPlayer, String> WRITTEN = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> CLOCK = new WeakHashMap<>();

    static void init() {
        RAW = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_trauma"), b -> b.persistent(Codec.STRING));
    }

    // ------------------------------------------------------------------ correspondencia de partes
    static com.mzcheckpoint.body.enh.BodyPart toEnh(com.mzcheckpoint.body.BodyPart p) {
        return switch (p) {
            case HEAD -> com.mzcheckpoint.body.enh.BodyPart.HEAD;
            case TORSO -> com.mzcheckpoint.body.enh.BodyPart.BODY;
            case ARM_L -> com.mzcheckpoint.body.enh.BodyPart.LEFT_ARM;
            case ARM_R -> com.mzcheckpoint.body.enh.BodyPart.RIGHT_ARM;
            case LEG_L -> com.mzcheckpoint.body.enh.BodyPart.LEFT_LEG;
            case LEG_R -> com.mzcheckpoint.body.enh.BodyPart.RIGHT_LEG;
            case FOOT_L -> com.mzcheckpoint.body.enh.BodyPart.LEFT_FOOT;
            case FOOT_R -> com.mzcheckpoint.body.enh.BodyPart.RIGHT_FOOT;
        };
    }

    static com.mzcheckpoint.body.BodyPart fromEnh(com.mzcheckpoint.body.enh.BodyPart p) {
        for (com.mzcheckpoint.body.BodyPart q : com.mzcheckpoint.body.BodyPart.all()) if (toEnh(q) == p) return q;
        return com.mzcheckpoint.body.BodyPart.TORSO;
    }

    // ------------------------------------------------------------------ estado y guardado
    public static MedicalState of(ServerPlayer p) {
        MedicalState m = STATES.get(p);
        if (m == null) {
            m = new MedicalState();
            String raw = p.getAttachedOrElse(RAW, "");
            if (!raw.isEmpty()) {
                try { m.load(decode(raw)); } catch (RuntimeException e) { m.clear(); }
            }
            STATES.put(p, m);
        }
        return m;
    }

    static void flushAndForget(ServerPlayer p) {
        MedicalState m = STATES.get(p);
        if (m != null) save(p, m);
        STATES.remove(p); WRITTEN.remove(p); CLOCK.remove(p); SELECTED.remove(p);
        release(p);
    }

    /** Muerte: se descarta sin guardar (el cuerpo nuevo empieza sano). */
    static void forget(ServerPlayer p) { STATES.remove(p); WRITTEN.remove(p); CLOCK.remove(p); }

    /** Cuerpo nuevo (muerte o reinicio): borra heridas, sangrado, fracturas, infección y demás. */
    static void clear(ServerPlayer p) {
        MedicalState m = of(p);
        m.clear();
        save(p, m);
        release(p);
    }

    private static void save(ServerPlayer p, MedicalState m) {
        String t = encode(m.save());
        if (!t.equals(WRITTEN.get(p))) { p.setAttached(RAW, t); WRITTEN.put(p, t); }
    }

    static String encode(Map<String, Number> data) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Number> e : new TreeMap<>(data).entrySet()) {
            if (b.length() > 0) b.append(';');
            b.append(e.getKey()).append('=').append(e.getValue().doubleValue());
        }
        return b.toString();
    }

    static Map<String, Number> decode(String text) {
        Map<String, Number> out = new TreeMap<>();
        for (String part : text.split(";")) {
            int i = part.indexOf('=');
            if (i <= 0) continue;
            try { out.put(part.substring(0, i), Double.parseDouble(part.substring(i + 1))); } catch (NumberFormatException ignored) { /* campo roto: se omite */ }
        }
        return out;
    }

    // ------------------------------------------------------------------ golpes
    static float[] fractions(BodyState s) {
        float[] f = new float[8];
        for (com.mzcheckpoint.body.BodyPart q : com.mzcheckpoint.body.BodyPart.all()) {
            f[toEnh(q).ordinal()] = (float) Math.max(0, Math.min(1, s.health(q) / Math.max(1e-6, s.balance().maxHealth(q))));
        }
        return f;
    }

    /** Después de aplicar un golpe al cuerpo: cada parte que perdió vida registra su herida (corte, perforación, golpe, caída o quemadura). */
    static void onHit(ServerPlayer p, DamageSource src, BodyState s, double[] before) {
        if (p.isCreative() || p.isSpectator()) return;
        MedicalState m = of(p);
        boolean fall = src.is(DamageTypeTags.IS_FALL);
        boolean thermal = src.is(DamageTypeTags.IS_FIRE);
        boolean blast = src.is(DamageTypeTags.IS_EXPLOSION);
        boolean projectile = src.is(DamageTypeTags.IS_PROJECTILE);
        Entity direct = src.getDirectEntity();
        ItemTrauma.Profile profile = ItemTrauma.BLUNT;
        if (direct != null) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(direct.getType()).toString();
            if (projectile) profile = id.equals("minecraft:arrow") || id.equals("minecraft:spectral_arrow") || id.equals("minecraft:trident") ? ItemTrauma.POINT : ItemTrauma.BLUNT;
            if (!projectile && direct == src.getEntity() && direct instanceof LivingEntity le) {
                ItemStack held = le.getMainHandItem();
                if (!held.isEmpty()) profile = ItemTrauma.contact(BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
            }
        }
        boolean physical = !thermal && !src.is(DamageTypeTags.BYPASSES_ARMOR) || fall || blast;
        boolean penetrating = physical && !blast && profile.shape() == ItemTrauma.Shape.POINT;
        boolean cutting = physical && !blast && !penetrating && profile.shape() == ItemTrauma.Shape.EDGE;
        InjuryOrigin.Cause cause = thermal ? InjuryOrigin.Cause.THERMAL : fall ? InjuryOrigin.Cause.FALL : penetrating ? InjuryOrigin.Cause.PROJECTILE
            : cutting ? InjuryOrigin.Cause.CUT : InjuryOrigin.Cause.BLUNT;
        InjuryOrigin origin = InjuryOrigin.unlocated(cause);
        float total = 0, totalMax = 0;
        boolean severe = false;
        for (com.mzcheckpoint.body.BodyPart q : com.mzcheckpoint.body.BodyPart.all()) {
            double lost = before[q.ordinal()] - s.health(q);
            if (lost <= 0.0001) continue;
            float max = (float) s.balance().maxHealth(q);
            total += (float) lost; totalMax += max;
            severe |= m.impact(toEnh(q), (float) lost, (float) before[q.ordinal()], max, physical, penetrating, cutting, fall, thermal, SETTINGS, origin,
                (WoundImpact) null, profile.threshold(), profile.bleedingFactor(), RAND);
        }
        if (blast && total > 0) {   // explosión: carga de onda -> oído (zumbido, pérdida auditiva) y pulmón (First Aid Enhanced: BlastInjuryRules)
            float load = Math.min(com.mzcheckpoint.body.enh.BlastInjuryRules.MAX_LOAD, 3F * total / Math.max(1F, totalMax));
            var lung = com.mzcheckpoint.body.enh.BlastInjuryRules.lung(load);
            m.blastCourse.exposure(com.mzcheckpoint.body.enh.BlastInjuryRules.ear(load), lung);
            com.mzcheckpoint.body.enh.BlastInjuryRules.lungInjury(m, lung);
        }
        if (total > 0) m.afterImpact(total, Math.max(1F, totalMax), severe, fractions(s), SETTINGS, RAND);
    }

    /** Para el indicador: sangre y máscaras (por parte del mod) de sangrado, fractura e infección. */
    static BodyHudPayload decorate(ServerPlayer p, BodyHudPayload pl) {
        MedicalState m = STATES.get(p);
        if (m == null) return pl;
        int bleed = 0, frac = 0, inf = 0;
        for (com.mzcheckpoint.body.BodyPart q : com.mzcheckpoint.body.BodyPart.all()) {
            int e = toEnh(q).ordinal();
            if (m.bleeding[e] > 0.001F || m.internal[e] > 0.001F) bleed |= 1 << q.ordinal();
            if (m.fractures[e] > 0) frac |= 1 << q.ordinal();
            if (m.infection[e] >= 0.2F) inf |= 1 << q.ordinal();
        }
        BodyState st = BodyService.stateOf(p);
        int painLevel = SETTINGS.pain ? Math.min(5, Math.round(m.feltPain() / 20F)) : 0;
        float adr = m.systemic.adrenaline(SETTINGS);
        int adrLevel = adr <= 0.01F ? 0 : adr < 0.34F ? 1 : adr < 0.67F ? 2 : 3;
        int analgesicSeconds = Math.max(m.remaining(MedicalState.Drug.MORPHINE), m.remaining(MedicalState.Drug.OPIUM));
        int flags = (m.painRelief() > 0.01F ? 1 : 0);
        if (st != null && st.isDowned()) flags |= (1 << 9) | (Math.max(0, (st.balance().knockdownMaxTicks() - st.downedTicks()) / 20) & 0xFFFF) << 10;
        if (st == null || !st.isDowned()) { if (m.unconscious()) flags |= (1 << 9) | (Math.max(0, m.episodeRemaining()) & 0xFFFF) << 10; }
        return pl.withTrauma(Math.max(0, Math.min(100, Math.round(m.blood))), bleed, frac, inf).withMedical(painLevel, adrLevel, analgesicSeconds * 20, flags);
    }

    // ------------------------------------------------------------------ tratamientos (ítems de trauma)
    private static final Map<ServerPlayer, com.mzcheckpoint.body.BodyPart> SELECTED = new WeakHashMap<>();

    /** Parte elegida en la pantalla del cuerpo para el próximo tratamiento (null = automática). */
    static void select(ServerPlayer p, com.mzcheckpoint.body.BodyPart part) { if (part == null) SELECTED.remove(p); else SELECTED.put(p, part); }

    private static float fraction(BodyState s, com.mzcheckpoint.body.BodyPart q) { return (float) (s.health(q) / Math.max(1e-6, s.balance().maxHealth(q))); }

    static boolean canTreat(ServerPlayer p, TraumaAidItem.Kind kind, com.mzcheckpoint.body.BodyPart q) {
        BodyState s = BodyService.stateOf(p);
        if (s == null || s.isDead() || s.isLost(q)) return false;
        MedicalState m = of(p);
        MedicalSettings r = SETTINGS;
        com.mzcheckpoint.body.enh.BodyPart e = toEnh(q);
        boolean tq = m.tourniquet(e) > 0;
        return switch (kind) {
            case SPLINT -> m.fractures[e.ordinal()] == 1;
            case STABILISATION -> m.canMedkit(e, fraction(s, q), r);
            case SALINE -> e.injectionSite() && m.canInfuse(r) && !tq;
            case ELASTIC -> m.canElastic(e, r);
            case SURGERY -> m.canOperate(e, fraction(s, q), r);
            case TOURNIQUET -> m.canTourniquet(e);
            case OPIUM -> m.canDrug(MedicalState.Drug.OPIUM, r);
            case MORPHINE -> e.injectionSite() && !tq && m.canDrug(MedicalState.Drug.MORPHINE, r);
            case ANTIBIOTIC_PILL, ANTIBIOTIC_PACK -> e == com.mzcheckpoint.body.enh.BodyPart.HEAD && m.antibiotics.canTake(r);
            case BLOOD_BAG, BLOOD_SYRINGE -> e.injectionSite() && BloodRules.canTransfuse(m.blood) && !tq;
            case ETHANOL -> m.wounds.at(e).stream().anyMatch(Wound::canCleanSkin);
            case RINSE -> m.wounds.at(e).stream().anyMatch(Wound::canRinse);
            case ADRENALINE -> (e == com.mzcheckpoint.body.enh.BodyPart.LEFT_LEG || e == com.mzcheckpoint.body.enh.BodyPart.RIGHT_LEG) && m.systemic.canAdrenaline() && !tq;
            case ANTIBIOTIC_INJECTION -> e.injectionSite() && m.antibiotics.canTake(r) && !tq;
            case PRESSURE -> m.wounds.at(e).stream().anyMatch(w -> WoundCare.refusal(w, MedicalAction.PRESSURE_BANDAGE).isEmpty());
        };
    }

    /** La parte a tratar: la elegida si todavía sirve; si no, la primera que lo necesite (la más dañada primero). */
    static com.mzcheckpoint.body.BodyPart pick(ServerPlayer p, TraumaAidItem.Kind kind) {
        com.mzcheckpoint.body.BodyPart sel = SELECTED.get(p);
        if (sel != null && canTreat(p, kind, sel)) return sel;
        BodyState s = BodyService.stateOf(p);
        if (s == null) return null;
        com.mzcheckpoint.body.BodyPart best = null; double lowest = Double.MAX_VALUE;
        for (com.mzcheckpoint.body.BodyPart q : com.mzcheckpoint.body.BodyPart.all()) {
            if (!canTreat(p, kind, q)) continue;
            double f = fraction(s, q);
            if (f < lowest) { lowest = f; best = q; }
        }
        return best;
    }

    static boolean treat(ServerPlayer p, TraumaAidItem.Kind kind, com.mzcheckpoint.body.BodyPart q) {
        if (!canTreat(p, kind, q)) return false;
        BodyState s = BodyService.stateOf(p);
        MedicalState m = of(p);
        MedicalSettings r = SETTINGS;
        com.mzcheckpoint.body.enh.BodyPart e = toEnh(q);
        boolean done = switch (kind) {
            case SPLINT -> m.splint(e, r);
            case STABILISATION -> { m.completeProcess(e, r); directHeal(s, q, r); yield true; }
            case SALINE -> m.infuse(r);
            case ELASTIC -> m.elastic(e, r);
            case SURGERY -> { boolean ok = m.operate(e, fraction(s, q), r); if (ok) directHeal(s, q, r); yield ok; }
            case TOURNIQUET -> m.applyTourniquet(e, r);
            case OPIUM -> m.drug(MedicalState.Drug.OPIUM, e, r);
            case MORPHINE -> m.drug(MedicalState.Drug.MORPHINE, e, r);
            case ANTIBIOTIC_PILL -> m.antibiotics.take(AntibioticState.Profile.PILL, r);
            case ANTIBIOTIC_PACK -> m.antibiotics.take(AntibioticState.Profile.PACK, r);
            case BLOOD_BAG -> { m.blood = BloodRules.afterTransfusion(m.blood); yield true; }
            case BLOOD_SYRINGE -> { m.blood = BloodRules.afterSyringe(m.blood); yield true; }
            case ETHANOL -> { m.wounds.cleanSkin(e, 1.0F); m.wounds.summarise(m); yield true; }
            case RINSE -> { m.wounds.clean(e, 1.0F); m.wounds.summarise(m); yield true; }
            case ADRENALINE -> m.systemic.injectAdrenaline(r);
            case ANTIBIOTIC_INJECTION -> m.antibiotics.take(AntibioticState.Profile.INJECTION, r);
            case PRESSURE -> m.dress(e, Wound.Dressing.PRESSURE, r);
        };
        if (done) save(p, m);
        return done;
    }

    private static void directHeal(BodyState s, com.mzcheckpoint.body.BodyPart q, MedicalSettings r) {
        if (!r.directHealing) return;
        double max = s.balance().maxHealth(q);
        double target = max * r.minimumHealth;
        if (s.health(q) < target) s.heal(q, target - s.health(q));
    }

    /** Vendaje o curita: además de la cura por tiempo de siempre, cierra las heridas de la parte (Enhanced: Wound.Dressing). */
    static void dress(ServerPlayer p, com.mzcheckpoint.body.BodyPart q, boolean plaster) {
        MedicalState m = of(p);
        m.dress(toEnh(q), plaster ? Wound.Dressing.PLASTER : Wound.Dressing.BANDAGE, SETTINGS);
        save(p, m);
    }

    /** Parte que atenderá la venda o la curita: la elegida en la pantalla, si no, null (la más dañada). */
    static com.mzcheckpoint.body.BodyPart selected(ServerPlayer p) { return SELECTED.get(p); }

    // ------------------------------------------------------------------ tick
    /** true mientras Enhanced mantiene al jugador inconsciente. */
    public static boolean unconscious(ServerPlayer p) { return of(p).unconscious(); }

    /** Despierta al jugador (desfibrilador, adrenalina de un rescatador): reanimación de Enhanced. */
    public static void wake(ServerPlayer p) { of(p).revive(); }

    /** Cada tick del jugador; el modelo avanza una vez por segundo. */
    static void tick(ServerPlayer p, BodyState s, boolean wasAlive) {
        if (p.isCreative() || p.isSpectator() || !p.isAlive() || s.isDead()) { release(p); return; }
        int c = CLOCK.merge(p, 1, Integer::sum);
        if (c < 20) return;
        CLOCK.put(p, 0);
        MedicalState m = of(p);
        float[] hp = fractions(s);
        m.tickSecond(hp, p.getFoodData().getFoodLevel() >= SETTINGS.minimumFood, true, new MedicalState.Activity(p.isSprinting() ? 1.0F : 0.0F, false, p.isSleeping()), SETTINGS, RAND);
        float regenerated = m.takeRecoveredBlood();
        if (regenerated > 0F) p.causeFoodExhaustion(regenerated * 1.5F);
        List<BodyEvent> ev = new ArrayList<>();
        for (com.mzcheckpoint.body.BodyPart q : com.mzcheckpoint.body.BodyPart.all()) {
            com.mzcheckpoint.body.enh.BodyPart e = toEnh(q);
            if (s.isLost(q)) continue;
            double max = s.balance().maxHealth(q);
            float infection = m.infectionDamage(e, (float) max, SETTINGS);
            if (infection > 0F) s.hit(q, Math.min(infection, Math.max(0.0, s.health(q) - 0.1)), 0.1, false, false, ev);
            float natural = m.takeNaturalHealing(e) * (float) max;
            if (natural > 0F) { s.heal(q, natural); m.antibiotics.healed(e, (float) (natural / max), SETTINGS); }
            float drug = m.takeDrugHealing(e, SETTINGS);
            if (drug > 0F) { s.heal(q, drug); m.antibiotics.healed(e, (float) (drug / max), SETTINGS); }
            float systemic = m.antibiotics.takeHealing(e, SETTINGS);
            if (systemic > 0F) { s.heal(q, systemic); m.antibiotics.treated(e, (float) (systemic / max)); }
            int timer = m.tourniquet(e);
            if (e.injectionSite() && timer >= SETTINGS.tourniquetDuration) {
                s.hit(q, max * SETTINGS.tourniquetIschemiaRate, 0.1, false, false, ev);
                m.movementPain(e, 1.0F, SETTINGS);
            }
        }
        if (m.blood <= SETTINGS.fatalBlood || m.circulation(SETTINGS) <= SETTINGS.fatalPerfusion) {
            BodyService.killByBlood(p);
        }
        applyModifiers(p, m, s);
        senses(p, m);
        save(p, m);
        BodyService.afterExternalChange(p, ev);
    }

    /** Conmoción, zumbido y latidos (Enhanced: ConcussionSymptoms, BlastCourse). Efectos leves de juego; los sonidos se oyen solo el jugador. */
    private static void senses(ServerPlayer p, MedicalState m) {
        var c = m.concussionSymptoms(SETTINGS);
        if (c.level() > 0) {
            if (c.dizziness() > 0.25F) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 60, 0, false, false, false));
            if (c.cognitive() > 0.4F || c.headache() > 0.6F) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MINING_FATIGUE, 60, 0, false, false, false));
            if (c.blur() > 0.5F || c.drowsiness() > 0.6F) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 60, 0, false, false, false));
        }
        float ring = Math.max(m.blastCourse.ringing(), c.tinnitus());
        if (ring > 0.15F && p.tickCount % 100 < 20) p.level().playSound(null, p.getX(), p.getY(), p.getZ(), BodyEffects.TINNITUS, net.minecraft.sounds.SoundSource.PLAYERS, Math.min(1F, ring), 1F);
        if (m.circulation(SETTINGS) < 60F || m.blood < 60F) p.level().playSound(null, p.getX(), p.getY(), p.getZ(), BodyEffects.HEARTBEAT, net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1F);
    }

    private static void applyModifiers(ServerPlayer p, MedicalState m, BodyState s) {
        float[] hp = fractions(s);
        double fatigue = InjuryEffects.fatigue(m, SETTINGS);
        double pain = SETTINGS.pain ? 0.24 * m.feltPain() / 100.0 : 0.0;
        double legs = Math.min(0.75, InjuryEffects.mobility(m, hp, SETTINGS) + pain + fatigue);
        double arms = Math.min(0.75, InjuryEffects.dexterity(m, hp, SETTINGS) + fatigue + pain);
        reduction(p.getAttribute(Attributes.MOVEMENT_SPEED), MOBILITY, legs);
        reduction(p.getAttribute(Attributes.ATTACK_SPEED), DEXTERITY, arms);
    }

    private static void reduction(AttributeInstance a, Identifier id, double r) {
        if (a == null) return;
        if (r < 0.005) a.removeModifier(id);
        else a.addOrReplacePermanentModifier(new AttributeModifier(id, -r, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void release(ServerPlayer p) {
        AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a != null) a.removeModifier(MOBILITY);
        AttributeInstance b = p.getAttribute(Attributes.ATTACK_SPEED);
        if (b != null) b.removeModifier(DEXTERITY);
    }
}
