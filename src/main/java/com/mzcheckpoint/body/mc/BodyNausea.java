package com.mzcheckpoint.body.mc;

import com.mzcheckpoint.body.enh.AlcoholRules;
import com.mzcheckpoint.body.enh.MedicalState;
import com.mzcheckpoint.body.enh.NauseaRules;
import com.mzcheckpoint.body.enh.NauseaState;
import com.mzcheckpoint.body.enh.VomitingState;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.random.RandomGenerator;

/**
 * Náuseas y vómitos (First Aid Enhanced: NauseaRules / NauseaState / VomitingState, ver LICENSE_FIRSTAID_ENHANCED.md). Servidor.
 * Fuentes que ya existen en el mod: el efecto Náusea de Minecraft (entra como náusea externa, con su duración) . Las demás fuentes de Enhanced (alcohol, hemorragia interna, conmoción, intoxicación alimentaria) se conectan en sus etapas
 * con {@link #addGastric}. El estado no se guarda al desconectarse. Falta la animación de la pose al vomitar y el temblor de cámara del cliente.
 * UNVERIFIED APIs (1.21.11): ServerLevel#sendParticles(ParticleOptions, x,y,z, n, dx,dy,dz, speed), BlockParticleOption(ParticleTypes.BLOCK, BlockState),
 *   FoodData#setFoodLevel/getSaturationLevel/setSaturation, AttributeInstance#addOrReplacePermanentModifier.
 */
final class BodyNausea {
    private BodyNausea() {}

    private static final Identifier MOVE_ID = Identifier.fromNamespaceAndPath("mzcheckpoint", "vomiting");

    private static final class Slot {
        final VomitingState vomiting = new VomitingState();
        float extraGastric;   // otras etapas lo suben cada tick (se reinicia al leerlo)
    }

    private static final Map<ServerPlayer, Slot> SLOTS = new WeakHashMap<>();

    private static Slot slot(ServerPlayer p) { return SLOTS.computeIfAbsent(p, k -> new Slot()); }

    /** Otra fuente (intoxicación, etc.) aporta náusea gástrica (0..1) durante este tick. */
    static void addGastric(ServerPlayer p, float v) { Slot s = slot(p); s.extraGastric = Math.max(s.extraGastric, NauseaRules.unit(v)); }

    static void forget(ServerPlayer p) { release(p); SLOTS.remove(p); }

    static void clear(ServerPlayer p) { Slot s = SLOTS.get(p); if (s != null) s.vomiting.clear(); release(p); }


    private static void release(ServerPlayer p) { AttributeInstance a = p.getAttribute(Attributes.MOVEMENT_SPEED); if (a != null) a.removeModifier(MOVE_ID); }

    static void tick(ServerPlayer p, MedicalState med, boolean conscious) {
        if (!p.isAlive() || p.isSpectator() || p.getAbilities().instabuild) { if (SLOTS.containsKey(p)) clear(p); return; }
        Slot s = slot(p);
        MobEffectInstance vanilla = p.getEffect(MobEffects.NAUSEA);
        NauseaState nausea = med.nausea;
        if (vanilla != null) nausea.addExternal(NauseaRules.external(vanilla.getAmplifier()), vanilla.isInfiniteDuration() ? NauseaState.MAX_EXTERNAL_TICKS : vanilla.getDuration());
        float gastric = s.extraGastric;
        s.extraGastric = 0;
        float internal = Math.max(med.internal[com.mzcheckpoint.body.enh.BodyPart.HEAD.ordinal()], med.internal[com.mzcheckpoint.body.enh.BodyPart.BODY.ordinal()]);
        int alcohol = AlcoholRules.level(med.systemic.intoxication);
        float circulation = med.circulation(BodyTrauma.SETTINGS);
        nausea.medical(NauseaRules.medical(new NauseaRules.Sources(gastric, alcohol, internal, 0, circulation, BodyTrauma.SETTINGS.nauseaBlood, BodyTrauma.SETTINGS.pain ? med.feltPain() : 0F)));
        RandomGenerator rnd = new RandomGenerator() { @Override public long nextLong() { return p.getRandom().nextLong(); } };
        boolean started = s.vomiting.tick(alcohol, internal, 0, gastric, BodyTrauma.SETTINGS.nausea, conscious, rnd);
        nausea.tick(s.vomiting.demand(), s.vomiting.cooldownTicks(), s.vomiting.active(), conscious);

        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        double factor = conscious ? s.vomiting.movementFactor() : 1.0;
        if (speed != null) {
            if (factor >= 0.999) speed.removeModifier(MOVE_ID);
            else speed.addOrReplacePermanentModifier(new AttributeModifier(MOVE_ID, factor - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (conscious && (s.vomiting.active() || s.vomiting.recoveryTicks() > 0)) p.setSprinting(false);

        if (started && gastric >= 0.15F && s.vomiting.kind() != VomitingState.Kind.RETCH) {
            // Enhanced: cada vómito real baja el hambre y la saciedad
            var food = p.getFoodData();
            int lvl = s.vomiting.intensity();
            food.setFoodLevel(Math.max(0, food.getFoodLevel() - lvl));
            food.setSaturation(Math.max(0F, food.getSaturationLevel() - 2 * lvl));
        }
        if (started) p.level().playSound(null, p, SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.6F, 0.6F);
        if (s.vomiting.emitPulse() && p.level() instanceof ServerLevel sl) {
            boolean blood = s.vomiting.kind() == VomitingState.Kind.BLOOD;
            Vec3 look = p.getLookAngle();
            Vec3 mouth = p.getEyePosition().add(look.x * 0.3, -0.25, look.z * 0.3);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, (blood ? Blocks.REDSTONE_BLOCK : Blocks.SLIME_BLOCK).defaultBlockState()),
                mouth.x, mouth.y, mouth.z, s.vomiting.intensity() == 2 ? 14 : 6, look.x * 0.15, -0.05, look.z * 0.15, 0.08);
            sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.5F, 0.8F + p.getRandom().nextFloat() * 0.3F);
        }
    }
}
