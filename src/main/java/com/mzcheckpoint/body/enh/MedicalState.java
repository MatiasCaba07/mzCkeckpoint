/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import com.mzcheckpoint.body.enh.content.MedicalAction;
import com.mzcheckpoint.body.enh.content.treatment.TreatmentPolicy;
import com.mzcheckpoint.body.enh.content.treatment.WoundCare;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.random.RandomGenerator;

public final class MedicalState {
   public static final int SCHEMA = 13;
   public final WoundLedger wounds = new WoundLedger();
   public final SystemicState systemic = new SystemicState();
   public final InfectionSymptoms infectionSymptoms = new InfectionSymptoms();
   public final VomitingState vomiting = new VomitingState();
   public final FoodPoisoning foodPoisoning = new FoodPoisoning();
   public final NauseaState nausea = new NauseaState();
   public int stumbleTicks;
   public final byte[] burnDepth = new byte[8];
   public final int[] tourniquetAge = new int[8];
   public boolean faintedProne;
   public transient boolean faintSuppressed;
   private static final int ONSET_DONE = 86400;
   public static final float FASTING_BLOOD_LIMIT = 50.0F;
   public static final float FASTING_RECOVERY = 0.5F;
   public final AntibioticState antibiotics = new AntibioticState();
   public final byte[] fractures = new byte[8];
   public final int[] recovery = new int[8];
   public final int[] recoveryTotal = new int[8];
   public final byte[] recoveryCare = new byte[8];
   public final boolean[] splinted = new boolean[8];
   public final float[] bleeding = new float[8];
   public final float[] internal = new float[8];
   public final float[] burns = new float[8];
   public final boolean[] severe = new boolean[8];
   public final boolean[] dressed = new boolean[8];
   public final boolean[] processed = new boolean[8];
   public final boolean[] burnDressed = new boolean[8];
   public final boolean[] burnProcessed = new boolean[8];
   public final boolean[] contaminated = new boolean[8];
   public final float[] infection = new float[8];
   public final float[] bruises = new float[8];
   public final float[] bruiseStep = new float[8];
   public float concussion;
   private float concussionStep;
   private float pendingHeadImpact;
   public final ConcussionCourse concussionCourse = new ConcussionCourse();
   public final BlastCourse blastCourse = new BlastCourse();
   public final StressReaction stressReaction = new StressReaction(new StressReaction.Senses() {
      @Override
      public boolean aware() {
         return !MedicalState.this.unconscious();
      }

      @Override
      public boolean ringing() {
         return MedicalState.this.blastCourse.ringing() > 0.0F || MedicalState.this.concussionCourse.tinnitus() > 0.0F;
      }
   });
   public final int[] exposureSeconds = new int[8];
   public final int[] tourniquets = new int[8];
   public final int[] burnRecoveryTotal = new int[8];
   public final float[] burnStep = new float[8];
   public float blood = 100.0F;
   public float salineSupport;
   public float salinePending;
   public float refill;
   public float fluidDeficit;
   public int salineInfusion;
   public int salineHold;
   public int salineCooldown;
   private float actualPain;
   private float feltPain;
   private float impulse;
   private float impulseStep;
   private int impulseRemaining;
   private int opiumRemaining;
   private int morphineRemaining;
   private int opiumElapsed;
   private int morphineElapsed;
   private float morphineDose;
   private float stressPeak;
   private int stressElapsed;
   private int stressRemaining;
   private float relief;
   private float stressRelief;
   private float vasodilation;
   private float sedation;
   private float recovered;
   private final float[] drugHealing = new float[8];
   private final float[] readyHealing = new float[8];
   private final float[] naturalRepair = new float[8];
   private final int[] drugHealingSeconds = new int[8];
   private MedicalState.Consciousness consciousness = MedicalState.Consciousness.CONSCIOUS;
   private MedicalState.Cause cause = MedicalState.Cause.NONE;
   private int episodeRemaining;
   private int episodeChosen;
   private int lowBloodSeconds;
   private int repeatRemaining;
   private int recoveryRemaining;
   private int sprintRemaining;
   private float shedExternally;

   public float takeNaturalHealing(BodyPart part) {
      int i = part.ordinal();
      float value = this.naturalRepair[i];
      this.naturalRepair[i] = 0.0F;
      return value;
   }

   public static float bounded(float value, float max) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(max, value)) : 0.0F;
   }

   private static int bounded(int value, int max) {
      return Math.max(0, Math.min(max, value));
   }

   public float circulation() {
      return this.circulation(true);
   }

   public float circulation(MedicalSettings s) {
      return this.circulation(s.woundInfections);
   }

   private float circulation(boolean infections) {
      float volume = Math.max(this.blood, Math.min(85.0F, this.blood + this.salineSupport + this.refill));
      return Math.max(
         0.0F,
         volume
            - this.fluidDeficit
            - this.vasodilation
            - (infections ? this.infectionSymptoms.perfusionReduction() : 0.0F)
            - this.systemic.respiratoryDepression * 8.0F
      );
   }

   public float actualPain() {
      return this.actualPain;
   }

   public float feltPain() {
      return this.feltPain;
   }

   public float painRelief() {
      return this.relief;
   }

   public float stress() {
      return this.stressRelief;
   }

   public float sedation() {
      return this.sedation;
   }

   public float vasodilation() {
      return this.vasodilation;
   }

   public float heartRate(boolean exertion) {
      return this.systemic.pulse;
   }

   public ActivitySymptoms.Snapshot activitySymptoms(MedicalSettings s) {
      ActivitySymptoms.Snapshot activity = ActivitySymptoms.evaluate(
         s.stamina ? this.systemic.stamina : 100.0F,
         s.stamina ? this.systemic.fatigue : 0.0F,
         s.stamina ? this.systemic.ventilation : 0.0F,
         this.blood,
         this.systemic.respiratoryDepression,
         s.woundInfections ? this.systemic.systemicInfection : 0.0F,
         this.sedation()
      );
      if (!s.woundInfections) {
         return activity;
      } else {
         float alertness = Math.max(activity.medicalDrowsiness(), this.infectionSymptoms.fatigue() * 0.65F);
         float breathing = Math.max(activity.medicalBreathlessness(), this.infectionSymptoms.breathlessness());
         return new ActivitySymptoms.Snapshot(
            Math.max(activity.drowsiness(), alertness),
            Math.max(activity.breathlessness(), breathing),
            activity.fatigueDrowsiness(),
            activity.sedativeDrowsiness(),
            alertness,
            activity.activityBreathlessness(),
            breathing,
            activity.respiratoryDepression()
         );
      }
   }

   public float takeRecoveredBlood() {
      float amount = this.recovered;
      this.recovered = 0.0F;
      return amount;
   }

   public float takeExternalShedBlood() {
      float amount = this.shedExternally;
      this.shedExternally = 0.0F;
      return amount;
   }

   public int remaining(MedicalState.Drug drug) {
      return drug == MedicalState.Drug.OPIUM ? this.opiumRemaining : this.morphineRemaining;
   }

   public float drugEffect(MedicalState.Drug drug, MedicalSettings s) {
      int remaining = this.remaining(drug);
      if (remaining <= 0) {
         return 0.0F;
      } else {
         int onset = drug == MedicalState.Drug.OPIUM ? s.opiumOnset : s.morphineOnset;
         int duration = Math.max(1, drug == MedicalState.Drug.OPIUM ? s.opiumDuration : s.morphineDuration);
         float rise = onset <= 0 ? 1.0F : Math.min(1.0F, (float)(drug == MedicalState.Drug.OPIUM ? this.opiumElapsed : this.morphineElapsed) / onset);
         float dose = drug == MedicalState.Drug.MORPHINE ? this.morphineDose : 1.0F;
         return dose * rise * Math.min(1.0F, remaining / Math.max(1.0F, duration * 0.2F));
      }
   }

   public MedicalState.Consciousness consciousness() {
      return this.consciousness;
   }

   public MedicalState.Cause cause() {
      return this.cause;
   }

   public boolean unconscious() {
      return this.consciousness == MedicalState.Consciousness.UNCONSCIOUS;
   }

   public int episodeRemaining() {
      return this.episodeRemaining;
   }

   public int episodeChosen() {
      return this.episodeChosen;
   }

   public int recoveryRemaining() {
      return this.recoveryRemaining;
   }

   public int repeatRemaining() {
      return this.repeatRemaining;
   }

   public boolean sprintBlocked(MedicalSettings s) {
      return s.unconsciousness && (this.unconscious() || this.sprintRemaining > 0)
         || this.circulation(s) < s.sprintBlood
         || s.pain && this.feltPain >= 50.0F
         || s.stamina && this.systemic.exhausted
         || AlcoholRules.profile(this.systemic.intoxication).sprintBlocked()
         || this.stumbleTicks > 0
         || this.vomiting.active()
         || this.foodPoisoning.sprintBlocked()
         || this.opiumRemaining > 0 && this.morphineRemaining > 0
         || s.concussionSymptoms && this.concussionSymptoms(s).sprintBlocked()
         || s.crawlWithFractures && LowerBodySupport.classify(this) != LowerBodySupport.Kind.NORMAL;
   }

   public int tourniquet(BodyPart part) {
      return this.tourniquets[part.tourniquetSite().ordinal()];
   }

   public float suppression(MedicalSettings s) {
      return Math.max(
         this.antibiotics.suppression(s),
         Math.max(this.opiumRemaining > 0 ? s.opiumSuppression : 0.0F, this.morphineRemaining > 0 ? this.morphineDose * s.morphineSuppression : 0.0F)
      );
   }

   public boolean canDrug(MedicalState.Drug drug, MedicalSettings s) {
      int duration = drug == MedicalState.Drug.OPIUM ? s.opiumDuration : s.morphineDuration;
      float strength = drug == MedicalState.Drug.OPIUM ? s.opiumSuppression : s.morphineSuppression;
      return this.remaining(drug) <= duration / 4
         && this.suppression(s) <= strength
         && (drug != MedicalState.Drug.OPIUM || !s.unconsciousness || !this.unconscious());
   }

   public boolean drug(MedicalState.Drug drug, MedicalSettings s) {
      if (!this.canDrug(drug, s)) {
         return false;
      } else {
         if (drug == MedicalState.Drug.OPIUM) {
            if (this.opiumRemaining == 0) {
               this.opiumElapsed = 0;
            }

            this.opiumRemaining = s.opiumDuration;
         } else {
            if (this.morphineRemaining == 0) {
               this.morphineElapsed = 0;
            }

            this.morphineRemaining = s.morphineDuration;
            this.morphineDose = 1.0F;
         }

         this.updateRelief(s);
         this.feltPain = this.actualPain * (1.0F - this.relief);
         return true;
      }
   }

   private void updateRelief(MedicalSettings s) {
      float opium = this.drugEffect(MedicalState.Drug.OPIUM, s);
      float morphine = this.drugEffect(MedicalState.Drug.MORPHINE, s);
      float medication = Math.max(this.antibiotics.suppression(s), Math.max(opium * s.opiumSuppression, morphine * s.morphineSuppression));
      this.stressRelief = this.stressEffect(s);
      medication = 1.0F - (1.0F - medication) * (1.0F - this.systemic.adrenaline(s) * s.adrenalineSuppression);
      this.relief = bounded(1.0F - (1.0F - bounded(medication, 1.0F)) * (1.0F - this.stressRelief), 1.0F);
      float hypovolaemia = Math.max(0.0F, Math.min(1.0F, (75.0F - this.blood) / 25.0F));
      this.vasodilation = (morphine * 4.0F + opium * 1.5F) * hypovolaemia;
      this.sedation = bounded(Math.max(morphine * 0.04F, opium * 0.03F) + this.systemic.respiratoryDepression * 0.3F, 1.0F);
   }

   private float stressEffect(MedicalSettings s) {
      if (s.pain && s.stressAnalgesia && this.stressRemaining > 0) {
         float rise = Math.min(1.0F, this.stressElapsed / 3.0F);
         float fade = Math.min(1.0F, this.stressRemaining / Math.max(1.0F, s.stressSeconds * 0.5F));
         return bounded(this.stressPeak, 1.0F) * rise * fade;
      } else {
         return 0.0F;
      }
   }

   private void stressResponse(float damageFraction, MedicalSettings s) {
      if (s.pain && s.stressAnalgesia && damageFraction > 0.03F && s.stressSeconds > 0) {
         float peak = Math.min(bounded(s.stressMaximum, 1.0F), damageFraction * 1.6F);
         if (this.stressRemaining <= 0) {
            this.stressElapsed = 0;
            this.stressPeak = peak;
         } else {
            this.stressPeak = Math.max(this.stressPeak, peak);
         }

         this.stressRemaining = Math.max(this.stressRemaining, s.stressSeconds);
      }
   }

   private void addImpulse(float added, int seconds, MedicalSettings s) {
      if (added > 0.0F) {
         this.impulse = Math.min(s.impulseMaximum, this.impulse + added);
         this.impulseRemaining = Math.max(this.impulseRemaining, Math.max(1, seconds));
         this.impulseStep = this.impulse / this.impulseRemaining;
      }
   }

   public boolean movementPain(BodyPart part, float amount, MedicalSettings s) {
      if (s.pain && amount > 0.0F && Float.isFinite(amount)) {
         int i = part.ordinal();
         float load = this.fractures[i] == 1 ? (this.severe[i] ? 1.5F : 1.0F) : (this.fractures[i] == 2 ? 0.25F : 0.0F);
         if (s.burns && this.burns[i] >= 0.25F) {
            load += this.burns[i] * (this.burnDressed[i] ? 0.2F : 0.4F);
         }

         if (load <= 0.0F) {
            return false;
         } else {
            this.addImpulse(amount * load, Math.min(4, Math.max(1, s.impulseSeconds)), s);
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean procedurePain(float amount, float[] hpFractions, MedicalSettings s, RandomGenerator random, boolean assessSyncope) {
      if (s.pain && amount > 0.0F && Float.isFinite(amount)) {
         this.addImpulse(Math.min(s.impulseMaximum, amount), s.impulseSeconds, s);
         this.calculatePain(hpFractions, s);
         if (assessSyncope && !(this.feltPain < 75.0F)) {
            if (s.unconsciousness && !this.unconscious() && this.repeatRemaining <= 0 && s.painChance > 0.0F && random.nextFloat() < s.painChance) {
               this.enter(MedicalState.Cause.PAIN, s, random);
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void migrateMorphine(int ticks) {
      int seconds = (int)Math.min(86400L, (Math.max(0L, (long)ticks) + 19L) / 20L);
      if (seconds > this.morphineRemaining) {
         this.morphineElapsed = 86400;
         this.morphineDose = 1.0F;
      }

      this.morphineRemaining = Math.max(this.morphineRemaining, seconds);
   }

   public boolean drug(MedicalState.Drug drug, BodyPart selected, MedicalSettings s) {
      if (!this.drug(drug, s)) {
         return false;
      } else {
         if (s.directHealing) {
            int i = selected.ordinal();
            this.drugHealing[i] = this.drugHealing[i] + (drug == MedicalState.Drug.OPIUM ? 1.0F : 2.0F);
            this.drugHealingSeconds[i] = 30;
         }

         return true;
      }
   }

   public void interruptedMorphine(BodyPart selected, float dose, MedicalSettings s) {
      dose = bounded(dose, 0.5F);
      if (!(dose <= 0.0F) && this.canDrug(MedicalState.Drug.MORPHINE, s)) {
         int seconds = Math.max(1, Math.round(s.morphineDuration * dose));
         if (this.morphineRemaining == 0) {
            this.morphineElapsed = 0;
            this.morphineDose = 0.0F;
         }

         this.morphineRemaining = Math.max(this.morphineRemaining, seconds);
         this.morphineDose = Math.max(this.morphineDose, dose);
         if (s.directHealing) {
            int i = selected.ordinal();
            this.drugHealing[i] = this.drugHealing[i] + 2.0F * dose;
            this.drugHealingSeconds[i] = Math.max(this.drugHealingSeconds[i], Math.max(1, Math.round(30.0F * dose)));
         }

         this.updateRelief(s);
         this.feltPain = this.actualPain * (1.0F - this.relief);
      }
   }

   public float takeDrugHealing(BodyPart part) {
      int i = part.ordinal();
      float amount = this.readyHealing[i];
      this.readyHealing[i] = 0.0F;
      return amount;
   }

   public float takeDrugHealing(BodyPart part, MedicalSettings settings) {
      float amount = this.takeDrugHealing(part);
      return settings.directHealing ? amount : 0.0F;
   }

   public boolean impact(
      BodyPart part,
      float damage,
      float beforeHp,
      float maxHp,
      boolean physical,
      boolean penetrating,
      boolean cutting,
      boolean fall,
      boolean thermal,
      MedicalSettings s
   ) {
      InjuryOrigin.Cause cause = thermal
         ? InjuryOrigin.Cause.THERMAL
         : (
            fall
               ? InjuryOrigin.Cause.FALL
               : (
                  penetrating
                     ? InjuryOrigin.Cause.PROJECTILE
                     : (cutting ? InjuryOrigin.Cause.CUT : (physical ? InjuryOrigin.Cause.BLUNT : InjuryOrigin.Cause.UNKNOWN))
               )
         );
      return this.impact(part, damage, beforeHp, maxHp, physical, penetrating, cutting, fall, thermal, s, InjuryOrigin.unlocated(cause), null);
   }

   public boolean impact(
      BodyPart part,
      float damage,
      float beforeHp,
      float maxHp,
      boolean physical,
      boolean penetrating,
      boolean cutting,
      boolean fall,
      boolean thermal,
      MedicalSettings s,
      InjuryOrigin origin,
      WoundImpact impact
   ) {
      return this.impact(part, damage, beforeHp, maxHp, physical, penetrating, cutting, fall, thermal, s, origin, impact, 0.2F);
   }

   public boolean impact(
      BodyPart part,
      float damage,
      float beforeHp,
      float maxHp,
      boolean physical,
      boolean penetrating,
      boolean cutting,
      boolean fall,
      boolean thermal,
      MedicalSettings s,
      InjuryOrigin origin,
      WoundImpact impact,
      float cutThreshold
   ) {
      return this.impact(part, damage, beforeHp, maxHp, physical, penetrating, cutting, fall, thermal, s, origin, impact, cutThreshold, 1.0F);
   }

   public boolean impact(
      BodyPart part,
      float damage,
      float beforeHp,
      float maxHp,
      boolean physical,
      boolean penetrating,
      boolean cutting,
      boolean fall,
      boolean thermal,
      MedicalSettings s,
      InjuryOrigin origin,
      WoundImpact impact,
      float cutThreshold,
      float bleedingFactor
   ) {
      return this.impact(part, damage, beforeHp, maxHp, physical, penetrating, cutting, fall, thermal, s, origin, impact, cutThreshold, bleedingFactor, null);
   }

   public boolean impact(
      BodyPart part,
      float damage,
      float beforeHp,
      float maxHp,
      boolean physical,
      boolean penetrating,
      boolean cutting,
      boolean fall,
      boolean thermal,
      MedicalSettings s,
      InjuryOrigin origin,
      WoundImpact impact,
      float cutThreshold,
      float bleedingFactor,
      RandomGenerator random
   ) {
      if (damage > 0.0F && Float.isFinite(damage) && maxHp > 0.0F) {
         cutThreshold = Float.isFinite(cutThreshold) ? Math.max(0.01F, Math.min(1.0F, cutThreshold)) : 0.2F;
         bleedingFactor = Float.isFinite(bleedingFactor) ? Math.max(0.0F, Math.min(2.0F, bleedingFactor)) : 1.0F;
         int i = part.ordinal();
         float fraction = damage / maxHp;
         float severity = Math.min(1.0F, fraction);
         boolean newSevere = false;
         if (physical && !penetrating && (!cutting || severity < cutThreshold) && s.bluntTrauma) {
            this.bruises[i] = combined(this.bruises[i], severity);
            this.bruiseStep[i] = this.bruises[i] / Math.max(1, s.bruiseRecovery);
            if (s.pain) {
               this.addImpulse(s.bluntImpulseFactor * severity, s.impulseSeconds, s);
            }
         }

         if (s.bluntTrauma) {
            this.headImpact(part, impact == null ? damage : damage * impact.headShare(), maxHp, physical, thermal, s, impact, random);
         }

         if (physical && !this.severe[i] && this.fractures[i] == 0) {
            this.processed[i] = false;
            this.recoveryCare[i] = 0;
         }

         if (physical && part.limb()) {
            int fallBreak = fall ? TraumaRules.fallFracture(fraction, beforeHp / maxHp, random == null ? 0.5F : random.nextFloat()) : 0;
            boolean major = fall ? fallBreak == 2 : fraction >= 1.0F || beforeHp > 0.0F && damage >= beforeHp;
            boolean rebreak = this.severe[i] && this.fractures[i] == 2 && fraction >= 0.3F;
            if (!major && !rebreak) {
               if (fall ? fallBreak == 1 : severity >= (penetrating ? 0.7F : 0.55F)) {
                  if (this.fractures[i] == 0) {
                     this.recoveryTotal[i] = Math.max(1, s.normalRecovery) * 20;
                  }

                  this.fractures[i] = 1;
                  this.recovery[i] = this.recoveryTotal[i];
                  this.dressed[i] = false;
                  this.processed[i] = false;
                  this.recoveryCare[i] = 0;
               }
            } else {
               newSevere = !this.severe[i] || this.fractures[i] != 1;
               this.severe[i] = true;
               this.fractures[i] = 1;
               this.dressed[i] = false;
               this.processed[i] = false;
               this.recoveryCare[i] = 0;
               this.recoveryTotal[i] = Math.max(1, s.severeRecovery) * 20;
               this.recovery[i] = this.recoveryTotal[i];
            }
         }

         if (physical || thermal) {
            if (impact == null) {
               this.wounds.reopen(part, severity);
            } else {
               impact.reopen(this.wounds, part, severity);
            }
         }

         if (penetrating && severity >= 0.15F) {
            this.addImpact(impact, part, Wound.Kind.PUNCTURE, severity, severity * bleedingFactor, origin);
         } else if (cutting && severity >= cutThreshold) {
            this.addImpact(impact, part, Wound.Kind.CUT, severity, severity * 0.65F * bleedingFactor, origin);
         }

         if (penetrating && severity >= 0.15F || cutting && severity >= cutThreshold) {
            this.processed[i] = false;
         }

         if (physical && (part == BodyPart.BODY || part == BodyPart.HEAD) && severity >= 0.35F) {
            this.addImpact(impact, part, Wound.Kind.INTERNAL, severity, severity, origin);
         }

         if (physical && part.limb() && severity >= 0.75F) {
            this.addImpact(impact, part, Wound.Kind.INTERNAL, severity, severity * 0.18F, origin);
         }

         if (thermal && s.burns) {
            Wound burn = this.addImpact(impact, part, Wound.Kind.BURN, severity, 0.0F, origin);
            burn.area = combined(burn.area, bounded(fraction * s.heatMultiplier, 1.0F));
            burn.depth = Math.max(burn.depth, severity >= 0.7F ? 0.8F : (severity >= 0.3F ? 0.5F : 0.2F));
            burn.prepared = false;
            this.burnDressed[i] = false;
            this.burnProcessed[i] = false;
            this.burnStep[i] = 0.0F;
            this.burnRecoveryTotal[i] = 0;
         }

         this.wounds.summarise(this);
         return newSevere;
      } else {
         return false;
      }
   }

   private void headImpact(
      BodyPart part, float damage, float maxHp, boolean physical, boolean thermal, MedicalSettings s, WoundImpact impact, RandomGenerator random
   ) {
      this.concussiveContact(ConcussionRules.headDose(part, damage, maxHp, physical, thermal), s, impact, random);
   }

   public boolean concussiveContact(float dose, MedicalSettings s, WoundImpact impact, RandomGenerator random) {
      if (s.bluntTrauma && dose > 0.0F && !(dose < s.concussionMinimumDose)) {
         float load;
         float before;
         float threshold;
         float variation;
         if (impact == null) {
            before = this.concussion;
            load = this.concussionCourse.contact(dose);
            threshold = random == null ? 0.5F : random.nextFloat();
            variation = random == null ? 0.5F : random.nextFloat();
         } else {
            impact.headContext(this.concussionCourse.load(), this.concussion, random);
            this.concussionCourse.contact(impact.headDoseIncrease(dose));
            load = impact.headLoadBefore();
            before = impact.headConcussionBefore();
            threshold = impact.headThreshold();
            variation = impact.headVariation();
         }

         float chance = ConcussionRules.chance(dose, load, before, s.concussionHalfRiskDose, s.concussionMinimumDose, s.concussionLoadWeight);
         if (!(chance > threshold)) {
            return false;
         } else {
            float severity = ConcussionRules.severity(
               ConcussionRules.effectiveDose(dose, load, before, s.concussionLoadWeight), s.concussionHalfRiskDose, s.concussionMinimumDose, variation
            );
            float increase = impact == null ? severity : impact.concussionIncrease(severity);
            if (increase <= 0.0F) {
               return false;
            } else {
               this.concussion = ConcussionRules.combine(this.concussion, increase);
               this.concussionStep = ConcussionRules.recoveryStep(this.concussion, s.concussionRecovery);
               this.pendingHeadImpact = Math.max(this.pendingHeadImpact, severity);
               this.concussionCourse.onset(severity, this.concussion, s.concussionRecovery, random);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   public ConcussionSymptoms.Snapshot concussionSymptoms(MedicalSettings s) {
      return s.bluntTrauma
         ? ConcussionSymptoms.evaluate(this.concussion, this.concussionCourse.age(), this.concussionCourse.tinnitus(), s.concussionRecovery)
         : ConcussionSymptoms.NONE;
   }

   private Wound addImpact(WoundImpact impact, BodyPart part, Wound.Kind kind, float severity, float vessel, InjuryOrigin origin) {
      return impact == null ? this.wounds.add(part, kind, severity, vessel, origin) : impact.add(this.wounds, part, kind, severity, vessel, origin);
   }

   static float combined(float existing, float added) {
      return bounded(1.0F - (1.0F - bounded(existing, 1.0F)) * (1.0F - bounded(added, 1.0F)), 1.0F);
   }

   public void afterImpact(float totalDamage, float totalMaxHp, boolean newSevere, float[] hpFractions, MedicalSettings s, RandomGenerator random) {
      if (!(totalDamage <= 0.0F) && Float.isFinite(totalDamage)) {
         float fraction = totalDamage / Math.max(1.0F, totalMaxHp);
         if (s.pain) {
            this.addImpulse(Math.min(s.impulseMaximum, s.impulseFactor * fraction), s.impulseSeconds, s);
         }

         this.calculatePain(hpFractions, s);
         if (s.unconsciousness && !this.unconscious() && this.repeatRemaining <= 0 && !this.faintSuppressed) {
            float severeChance = newSevere ? s.severeChance : 0.0F;
            float painChance = this.feltPain >= 75.0F ? s.painChance : 0.0F;
            float headChance = Math.max(this.internal[0] >= 0.35F ? this.internal[0] * 0.35F : 0.0F, this.headImpactChance(s));
            float chance = Math.max(headChance, Math.max(severeChance, painChance));
            if (chance > 0.0F && random.nextFloat() < chance) {
               this.enter(
                  headChance >= Math.max(severeChance, painChance)
                     ? MedicalState.Cause.HEAD_TRAUMA
                     : (severeChance >= painChance ? MedicalState.Cause.SEVERE_LIMB : MedicalState.Cause.PAIN),
                  s,
                  random
               );
            }
         }

         this.stressResponse(fraction, s);
         this.stressReaction.surge(StressReaction.injurySurge(fraction, newSevere), s, random);
         this.pendingHeadImpact = 0.0F;
      }
   }

   public float headImpactChance(MedicalSettings s) {
      return s.bluntTrauma ? ConcussionRules.headImpactChance(this.pendingHeadImpact, this.concussion, s.headImpactChance) : 0.0F;
   }

   public void calculatePain(float[] hpFractions, MedicalSettings s) {
      this.updateRelief(s);
      if (!s.pain) {
         this.actualPain = 0.0F;
         this.feltPain = 0.0F;
      } else {
         float sum = 0.0F;
         float largest = 0.0F;

         for (BodyPart part : BodyPart.values()) {
            int i = part.ordinal();
            float local = s.tissuePain * (1.0F - bounded(hpFractions[i], 1.0F));
            if (this.fractures[i] > 0) {
               local += this.severe[i]
                  ? (this.fractures[i] == 1 ? s.severeFracturePain : s.fixedSeverePain)
                  : (this.fractures[i] == 1 ? s.normalFracturePain : s.fixedFracturePain);
            }

            if (this.bleeding[i] > 0.0F) {
               local += s.bleedingPain;
            }

            local += this.wounds.pain(part, s);
            local += this.internal[i] * 18.0F;
            if (part == BodyPart.BODY) {
               local += this.foodPoisoning.abdominalPain();
            }

            if (part == BodyPart.HEAD && s.bluntTrauma && s.concussionSymptoms) {
               local += this.concussion * s.concussionHeadachePain;
            }

            if (s.bluntTrauma) {
               local += this.bruises[i] * s.bruisePain;
            }

            if (this.tourniquet(part) > 0 && part.injectionSite()) {
               local += s.tourniquetPain;
            }

            sum += local;
            largest = Math.max(largest, local);
         }

         this.actualPain = bounded(largest + s.secondaryPain * (sum - largest) + this.impulse, 100.0F);
         this.feltPain = this.actualPain * (1.0F - this.relief);
      }
   }

   public float externalLoss(MedicalSettings s) {
      float total = 0.0F;

      for (BodyPart part : BodyPart.values()) {
         total += this.bleeding[part.ordinal()] * (this.tourniquet(part) > 0 ? 1.0F - s.tourniquetReduction : 1.0F);
      }

      return total * s.externalLoss * Math.max(1.0F, s.catastrophicLossMultiplier);
   }

   public float internalLoss(MedicalSettings s) {
      float total = this.internal[0] * 0.15F;

      for (int i = 1; i < this.internal.length; i++) {
         total += this.internal[i];
      }

      return total * s.internalLoss * Math.max(1.0F, s.catastrophicLossMultiplier);
   }

   public boolean bandage(BodyPart part) {
      return this.bandage(part, new MedicalSettings());
   }

   public boolean bandage(BodyPart part, MedicalSettings settings) {
      int i = part.ordinal();
      boolean changes = this.bleeding[i] > 0.0F || this.contaminated[i] && !this.dressed[i] || this.severe[i] && this.fractures[i] > 0 && !this.dressed[i];
      changes |= this.wounds.dress(part, Wound.Dressing.BANDAGE, settings);
      if (changes) {
         this.dressed[i] = true;
      }

      this.wounds.summarise(this);
      return changes;
   }

   public boolean dress(BodyPart part, Wound.Dressing type) {
      return this.dress(part, type, new MedicalSettings());
   }

   public boolean dress(BodyPart part, Wound.Dressing type, MedicalSettings settings) {
      boolean changed = this.wounds.dress(part, type, settings);
      if (changed) {
         this.dressed[part.ordinal()] = true;
      }

      this.wounds.summarise(this);
      return changed;
   }

   public void reduceBleeding(BodyPart part, float external, float inner) {
      this.wounds.reduceFlow(part, false, external);
      this.wounds.reduceFlow(part, true, inner);
      this.wounds.summarise(this);
   }

   public boolean splint(BodyPart part, MedicalSettings s) {
      int i = part.ordinal();
      if (this.fractures[i] != 1) {
         return false;
      } else {
         this.fractures[i] = 2;
         this.splinted[i] = true;
         this.recoveryCare[i] = 1;
         if (this.recoveryTotal[i] == 0) {
            this.recoveryTotal[i] = (this.severe[i] ? s.severeRecovery : s.normalRecovery) * 20;
         }

         this.recovery[i] = this.recoveryTotal[i];
         return true;
      }
   }

   public boolean canDressBurn(BodyPart part, MedicalSettings s) {
      int i = part.ordinal();
      return this.contaminated[i] && !this.dressed[i]
         || s.burns
            && this.burns[i] > 0.0F
            && this.wounds
               .at(part)
               .stream()
               .anyMatch(w -> w.kind == Wound.Kind.BURN && WoundCare.refusal(w, MedicalAction.BANDAGE, s.woundInfections).isEmpty())
         || this.severe[i] && this.fractures[i] > 0 && !this.dressed[i];
   }

   public boolean canElastic(BodyPart part, MedicalSettings s) {
      return this.canDressBurn(part, s)
         || this.wounds
            .at(part)
            .stream()
            .anyMatch(w -> w.kind != Wound.Kind.BURN && WoundCare.refusal(w, MedicalAction.ELASTIC_BANDAGE, s.woundInfections).isEmpty());
   }

   public boolean elastic(BodyPart part, MedicalSettings s) {
      boolean burn = this.canDressBurn(part, s);
      boolean applied = false;

      for (Wound w : this.wounds.at(part)) {
         if (w.kind != Wound.Kind.BURN) {
            applied |= w.elastic(s);
         }
      }

      if (burn) {
         int i = part.ordinal();
         if (s.burns && this.burns[i] > 0.0F) {
            this.burnDressed[i] = true;
         }

         this.bandage(part, s);
         applied = true;
      }

      this.wounds.summarise(this);
      return applied;
   }

   public boolean dressBurn(BodyPart part, MedicalSettings s) {
      if (!this.canDressBurn(part, s)) {
         return false;
      } else {
         int i = part.ordinal();
         if (s.burns && this.burns[i] > 0.0F) {
            this.burnDressed[i] = true;
         }

         this.bandage(part, s);
         return true;
      }
   }

   public boolean canProcess(BodyPart part, MedicalSettings s) {
      return TreatmentPolicy.canPrepare(this, part, 1.0F, s);
   }

   public boolean canMedkit(BodyPart part, float healthFraction, MedicalSettings s) {
      return TreatmentPolicy.canPrepare(this, part, healthFraction, s);
   }

   public boolean process(BodyPart part, MedicalSettings s) {
      if (!this.canProcess(part, s)) {
         return false;
      } else {
         this.completeProcess(part, s);
         return true;
      }
   }

   public void completeProcess(BodyPart part, MedicalSettings s) {
      int i = part.ordinal();
      this.processed[i] = true;
      this.wounds.controlBleeding(part, this.wounds.loss(part, false) * 0.75F);
      if (this.wounds.loss(part, false) <= 0.05F) {
         this.wounds.controlBleeding(part, this.wounds.loss(part, false));
      }

      this.wounds.clean(part, 1.0F);
      this.wounds.summarise(this);
      this.contaminated[i] = false;
      this.exposureSeconds[i] = 0;
      if (this.fractures[i] == 2) {
         this.dressed[i] = true;
      }

      if (s.burns && this.burns[i] > 0.0F) {
         this.wounds.prepareBurn(part, s);
         this.wounds.summarise(this);
      }

      this.improveCare(i, (byte)3, s);
   }

   public boolean canOperate(BodyPart part, float healthFraction, MedicalSettings s) {
      return TreatmentPolicy.canOperate(this, part, healthFraction, s);
   }

   public boolean operate(BodyPart part, float healthFraction, MedicalSettings s) {
      if (!this.canOperate(part, healthFraction, s)) {
         return false;
      } else {
         this.completeOperation(part, s);
         return true;
      }
   }

   public void completeOperation(BodyPart part, MedicalSettings s) {
      int i = part.ordinal();
      this.wounds.controlBleeding(part, this.wounds.loss(part, false));
      this.wounds.suture(part, 1.0F, s.woundInfections);
      this.wounds.reduceFlow(part, true, this.internal[i]);
      this.wounds.summarise(this);
      this.processed[i] = true;
      if (this.fractures[i] > 0) {
         this.dressed[i] = true;
      }

      if (s.burns && this.burns[i] > 0.0F) {
         this.wounds.prepareBurn(part, s);
         this.wounds.summarise(this);
      }

      this.improveCare(i, (byte)2, s);
   }

   private void improveCare(int i, byte care, MedicalSettings s) {
      if (care > this.recoveryCare[i]) {
         if (this.fractures[i] == 2) {
            if (this.recoveryTotal[i] == 0) {
               this.recoveryTotal[i] = Math.max(1, this.severe[i] ? s.severeRecovery : s.normalRecovery) * 20;
            }

            if (this.recovery[i] == 0) {
               this.recovery[i] = this.recoveryTotal[i];
            }

            float oldScale = careScale(this.recoveryCare[i], s);
            float newScale = Math.min(oldScale, careScale(care, s));
            this.recovery[i] = Math.max(1, (int)Math.round((double)this.recovery[i] * newScale / oldScale));
         }

         this.recoveryCare[i] = care;
      }
   }

   private static float careScale(byte care, MedicalSettings s) {
      float surgical = Math.max(0.05F, Math.min(1.0F, s.surgicalRecoveryMultiplier));
      return care == 3 ? Math.min(surgical, Math.max(0.05F, Math.min(1.0F, s.medkitRecoveryMultiplier))) : (care == 2 ? surgical : 1.0F);
   }

   public boolean canTourniquet(BodyPart part) {
      if (part.injectionSite() && this.tourniquet(part) <= 0) {
         int i = part.ordinal();
         return this.bleeding[i] > 0.0F || part == BodyPart.LEFT_LEG && this.bleeding[3] > 0.0F || part == BodyPart.RIGHT_LEG && this.bleeding[7] > 0.0F;
      } else {
         return false;
      }
   }

   public boolean applyTourniquet(BodyPart part, MedicalSettings s) {
      if (!this.canTourniquet(part)) {
         return false;
      } else {
         this.tourniquets[part.ordinal()] = s.tourniquetDuration;
         this.tourniquetAge[part.ordinal()] = 0;
         return true;
      }
   }

   public boolean removeTourniquet(BodyPart part) {
      if (this.tourniquet(part) == 0) {
         return false;
      } else {
         this.tourniquets[part.tourniquetSite().ordinal()] = 0;
         this.tourniquetAge[part.tourniquetSite().ordinal()] = 0;
         return true;
      }
   }

   public boolean apple(boolean enchanted, MedicalSettings s) {
      if (s.magicApples && (!s.unconsciousness || !this.unconscious())) {
         float reduction = enchanted ? s.enchantedAppleReduction : s.goldenAppleReduction;
         boolean changed = false;

         for (BodyPart part : BodyPart.values()) {
            int i = part.ordinal();
            changed |= this.internal[i] > 0.0F && reduction > 0.0F;
            this.wounds.reduceFlow(part, true, this.internal[i] * reduction);
         }

         this.wounds.summarise(this);
         return changed;
      } else {
         return false;
      }
   }

   public void healed(BodyPart part, float amount) {
      this.wounds.reduceFlow(part, false, Math.max(0.0F, amount) * 0.15F);
      this.wounds.summarise(this);
   }

   public void addSaline(float dose) {
      if (dose > 0.0F && Float.isFinite(dose)) {
         float replaced = Math.min(this.fluidDeficit, dose);
         this.fluidDeficit -= replaced;
         this.salineSupport = bounded(this.salineSupport + dose - replaced, 20.0F);
      }
   }

   public float coagulation(MedicalState.Activity activity) {
      float capacity = 1.0F;
      if (this.blood < 70.0F) {
         capacity -= (70.0F - this.blood) / 60.0F;
      }

      if (this.salineSupport > 8.0F) {
         capacity -= (this.salineSupport - 8.0F) / 48.0F;
      }

      if (activity != null && activity.cold()) {
         capacity -= 0.25F;
      }

      if (activity != null) {
         capacity *= 1.0F - 0.5F * bounded(activity.exertion(), 1.0F);
      }

      return Math.max(0.2F, Math.min(1.0F, capacity));
   }

   public float burnedArea() {
      return TraumaRules.burnedArea(this.burns);
   }

   float burnFluidLossArea() {
      float[] fluidLossBurns = new float[this.burns.length];

      for (Wound wound : this.wounds.all()) {
         if (wound.kind == Wound.Kind.BURN && wound.depth >= 0.34F && wound.area > 0.0F && wound.healing < 1.0F) {
            int i = wound.part.ordinal();
            fluidLossBurns[i] = combined(fluidLossBurns[i], wound.area * (1.0F - wound.healing));
         }
      }

      return TraumaRules.burnedArea(fluidLossBurns);
   }

   public boolean canInfuse() {
      return this.canInfuse(new MedicalSettings());
   }

   public boolean canInfuse(MedicalSettings settings) {
      return this.blood > 25.0F
         && (this.circulation(settings) < 85.0F || this.fluidDeficit >= 1.0F)
         && this.salineSupport < 19.99F
         && this.salineCooldown == 0
         && this.salineInfusion == 0;
   }

   public boolean infuse() {
      return this.infuse(new MedicalSettings());
   }

   public boolean infuse(MedicalSettings settings) {
      if (!this.canInfuse(settings)) {
         return false;
      } else {
         this.salinePending = 12.0F;
         this.salineInfusion = 20;
         this.salineCooldown = 60;
         this.salineHold = 120;
         return true;
      }
   }

   boolean tissueRepairAllowed(BodyPart part, boolean wellFed, boolean alive, MedicalSettings s) {
      int i = part.ordinal();
      boolean cared = !this.severe[i] || !s.fullSevereTreatment || this.dressed[i] && this.processed[i];
      return s.naturalHealing
         && wellFed
         && alive
         && Math.min(this.blood, this.circulation(s)) > 25.0F
         && this.tourniquet(part) == 0
         && this.fractures[i] != 1
         && cared
         && (!s.woundInfections || this.infection[i] < 0.65F);
   }

   public void tickSecond(float[] hpFractions, boolean wellFed, boolean alive, MedicalSettings s, RandomGenerator random) {
      this.tickSecond(hpFractions, wellFed, alive, MedicalState.Activity.REST, s, random);
   }

   public void tickSecond(float[] hpFractions, boolean wellFed, boolean alive, MedicalState.Activity activity, MedicalSettings s, RandomGenerator random) {
      if (!s.directHealing) {
         Arrays.fill(this.drugHealing, 0.0F);
         Arrays.fill(this.drugHealingSeconds, 0);
         Arrays.fill(this.readyHealing, 0.0F);
      }

      if (s.bluntTrauma) {
         for (int i = 0; i < 8; i++) {
            this.bruises[i] = Math.max(0.0F, this.bruises[i] - this.bruiseStep[i]);
         }
      }

      this.concussion = ConcussionRules.recover(this.concussion, this.concussionStep, activity == null ? 0.0F : activity.exertion());
      this.concussionCourse.tickSecond(s.concussionLoadHalfLife, s.concussionRecovery);
      float antibioticPotency = this.antibiotics.dosePotency(s);
      float antibioticFood = this.antibiotics.foodPoisoningRate(s);
      float[] previousInternal = (float[])this.internal.clone();
      float[] previousBurns = (float[])this.burns.clone();
      this.antibiotics.tick(this.internal, this.burns, s);

      for (BodyPart part : BodyPart.values()) {
         this.wounds.reduceFlow(part, true, Math.max(0.0F, previousInternal[part.ordinal()] - this.internal[part.ordinal()]));
      }

      for (BodyPart part : BodyPart.values()) {
         this.wounds.reduceBurn(part, Math.max(0.0F, previousBurns[part.ordinal()] - this.burns[part.ordinal()]));
      }

      this.wounds.summarise(this);
      float exertion = activity == null ? 0.0F : bounded(activity.exertion(), 1.0F);
      float external = this.externalLoss(s) * (1.0F + 0.35F * exertion);
      float inner = this.internalLoss(s) * (1.0F + 0.2F * exertion);
      float before = this.blood;
      this.shedExternally = external + inner > 0.0F ? Math.min(before, external + inner) * external / (external + inner) : 0.0F;
      float restored = external + inner > 0.0F
         ? 0.0F
         : (
            wellFed
               ? s.bloodRecovery
               : Math.max(0.0F, Math.min(s.bloodRecovery * 0.5F, Math.max(50.0F, Math.max(s.minimumBloodForWake, s.bloodWake) + 5.0F) - this.blood))
         );
      this.blood = bounded(this.blood - external - inner + restored, 100.0F);
      this.recovered = wellFed ? Math.max(0.0F, this.blood - before) : 0.0F;
      float coagulation = this.coagulation(activity);
      this.wounds.tick(this, coagulation, exertion, antibioticPotency, s, wellFed, alive);
      this.infectionSymptoms.tickSecond(this.infection, antibioticPotency, wellFed, exertion, this.circulation(false), s);
      this.systemic.systemicInfection = s.woundInfections ? this.infectionSymptoms.systemicResponse() : 0.0F;
      Arrays.fill(this.naturalRepair, 0.0F);

      for (BodyPart part : BodyPart.values()) {
         int i = part.ordinal();
         float activeInfection = s.woundInfections ? this.infection[i] : 0.0F;
         boolean repairAllowed = this.tissueRepairAllowed(part, wellFed, alive, s);
         if (repairAllowed) {
            float deficit = 1.0F - bounded(hpFractions[i], 1.0F);
            float fraction = this.wounds.repairFraction(part);
            if (fraction > 0.0F) {
               this.naturalRepair[i] = deficit * fraction;
            } else if (this.wounds.at(part).stream().allMatch(w -> w.healing >= 1.0F) && this.internal[i] == 0.0F) {
               this.naturalRepair[i] = Math.min(
                  deficit,
                  this.blood
                     / 100.0F
                     * (1.0F - exertion * 0.5F)
                     * (1.0F - activeInfection)
                     * (s.woundInfections ? this.infectionSymptoms.healingMultiplier() : 1.0F)
                     / Math.max(1, s.woundHealingSeconds)
               );
            }
         }

         if (s.directHealing && this.drugHealingSeconds[i] > 0) {
            float amount = this.drugHealing[i] / this.drugHealingSeconds[i];
            this.drugHealing[i] = this.drugHealing[i] - amount;
            this.drugHealingSeconds[i]--;
            this.readyHealing[i] = this.readyHealing[i] + amount;
         }

         if (this.tourniquets[i] > 0) {
            this.tourniquetAge[i] = Math.min(86400, this.tourniquetAge[i] + 1);
         }

         if (this.fractures[i] == 2) {
            boolean chain = !this.severe[i] || !s.fullSevereTreatment || this.dressed[i] && this.processed[i];
            if (repairAllowed && hpFractions[i] >= s.minimumHealth && chain && (!this.severe[i] || this.internal[i] == 0.0F)) {
               this.recovery[i] = Math.max(0, this.recovery[i] - 20);
               if (this.recovery[i] == 0) {
                  this.fractures[i] = 0;
                  this.splinted[i] = false;
                  this.severe[i] = false;
                  this.dressed[i] = false;
                  this.processed[i] = false;
                  if (this.burns[i] == 0.0F) {
                     this.recoveryCare[i] = 0;
                  }
               }
            }
         }

         this.burnRecoveryTotal[i] = 0;
         this.burnStep[i] = 0.0F;
      }

      if (this.salineInfusion > 0) {
         float dose = Math.min(0.6F, this.salinePending);
         this.salinePending -= dose;
         this.addSaline(dose);
         if (--this.salineInfusion == 0) {
            this.salinePending = 0.0F;
            this.salineHold = 120;
         }
      } else if (this.salineHold > 0) {
         this.salineHold--;
      } else {
         this.salineSupport = Math.max(0.0F, this.salineSupport - 0.1F);
      }

      this.salineSupport = Math.max(0.0F, this.salineSupport - (external + inner) * 0.5F);
      if (s.transcapillaryRefill) {
         float cap = Math.min(12.0F, (100.0F - this.blood) * 0.4F);
         if (this.refill < cap && external + inner < 0.1F) {
            this.refill = Math.min(cap, this.refill + 0.04F);
         } else if (this.refill > cap) {
            this.refill = Math.max(cap, this.refill - 0.1F);
         }

         this.refill = Math.max(0.0F, this.refill - (external + inner) * 0.5F);
      } else {
         this.refill = 0.0F;
      }

      this.foodPoisoning.tickSecond(antibioticFood, s.foodPoisoning);
      this.fluidDeficit = Math.min(30.0F, this.fluidDeficit + this.foodPoisoning.takeFluidLoss());
      float area = s.burns && s.burnShock ? this.burnFluidLossArea() : 0.0F;
      if (area > 0.15F) {
         this.fluidDeficit = Math.min(30.0F, this.fluidDeficit + 0.25F * (area - 0.15F));
      } else {
         this.fluidDeficit = Math.max(0.0F, this.fluidDeficit - 0.03F);
      }

      if (this.salineCooldown > 0) {
         this.salineCooldown--;
      }

      if (this.opiumRemaining > 0) {
         this.opiumRemaining--;
         this.opiumElapsed = Math.min(86400, this.opiumElapsed + 1);
      }

      if (this.morphineRemaining > 0) {
         this.morphineRemaining--;
         this.morphineElapsed = Math.min(86400, this.morphineElapsed + 1);
      }

      if (this.stressRemaining > 0) {
         this.stressElapsed = Math.min(86400, this.stressElapsed + 1);
         if (--this.stressRemaining == 0) {
            this.stressPeak = 0.0F;
            this.stressElapsed = 0;
         }
      }

      if (this.impulseRemaining > 0) {
         this.impulseRemaining--;
         this.impulse = this.impulseRemaining == 0 ? 0.0F : Math.max(0.0F, this.impulse - this.impulseStep);
      }

      this.calculatePain(hpFractions, s);
      this.systemic
         .tick(
            exertion,
            this.blood,
            this.circulation(false),
            this.feltPain,
            this.stressRelief,
            this.drugEffect(MedicalState.Drug.OPIUM, s) + this.drugEffect(MedicalState.Drug.MORPHINE, s),
            this.infection,
            s,
            activity != null && activity.sleeping(),
            this.infectionSymptoms
         );
      this.systemic.overexertion(s, random, !this.unconscious() && (activity == null || !activity.sleeping()));
      AlcoholRules.Step alcoholStep = AlcoholRules.advance(this.systemic.intoxication, this.systemic.alcoholClock, !this.unconscious(), random);
      this.systemic.alcoholClock = alcoholStep.clock();
      if (!this.unconscious() && alcoholStep.fallSeconds() > 0) {
         this.stumbleTicks = alcoholStep.fallSeconds() * 20;
      }

      this.updateRelief(s);
      this.feltPain = this.actualPain * (1.0F - this.relief);
      this.blastCourse.tickSecond();
      float critical = hpFractions != null && hpFractions.length >= 5 ? Math.min(bounded(hpFractions[0], 1.0F), bounded(hpFractions[4], 1.0F)) : 1.0F;
      this.stressReaction
         .tickSecond(
            StressReaction.sustained(this.circulation(s), this.feltPain, critical, this.systemic.adrenaline(s)),
            activity != null && activity.sleeping(),
            s,
            random
         );
      if (!s.unconsciousness) {
         this.consciousness = MedicalState.Consciousness.CONSCIOUS;
         this.cause = MedicalState.Cause.NONE;
         this.episodeRemaining = this.episodeChosen = this.recoveryRemaining = this.lowBloodSeconds = this.repeatRemaining = this.sprintRemaining = 0;
         this.faintedProne = false;
         this.systemic.collapseDue = this.systemic.collapseSkip = false;
         this.systemic.collapseGrace = 0;
      } else {
         if (this.repeatRemaining > 0) {
            this.repeatRemaining--;
         }

         if (this.sprintRemaining > 0) {
            this.sprintRemaining--;
         }

         this.lowBloodSeconds = Math.min(this.blood, this.circulation(s)) < s.bloodEntry ? Math.min(2, this.lowBloodSeconds + 1) : 0;
         if (!this.unconscious() && this.systemic.respiratoryDepression >= 0.8F) {
            this.enter(MedicalState.Cause.DRUG, s, random);
         } else if (!this.unconscious() && this.lowBloodSeconds >= 1) {
            this.enter(MedicalState.Cause.BLOOD, s, random);
         } else if (!this.unconscious() && this.internal[0] >= 0.85F) {
            this.enter(MedicalState.Cause.HEAD_TRAUMA, s, random);
         } else if (!this.unconscious() && alcoholStep.faintSeconds() > 0) {
            this.consciousness = MedicalState.Consciousness.UNCONSCIOUS;
            this.cause = MedicalState.Cause.DRUG;
            this.episodeChosen = this.episodeRemaining = alcoholStep.faintSeconds();
            this.recoveryRemaining = 0;
         } else if (!this.unconscious()
            && this.repeatRemaining == 0
            && exertion > 0.0F
            && s.exertionSyncope
            && random.nextFloat() < this.exertionSyncopeChance(exertion, s)) {
            this.enter(MedicalState.Cause.EXERTION, s, random);
         } else if (this.unconscious()) {
            if (this.episodeRemaining > 0) {
               this.episodeRemaining--;
            }

            float headLimit = this.circulation(s) < 60.0F ? 0.45F : 0.6F;
            if (this.episodeRemaining == 0
               && this.circulation(s) >= s.bloodWake
               && this.blood >= s.minimumBloodForWake
               && this.internal[0] < headLimit
               && this.systemic.respiratoryDepression < 0.5F
               && alive) {
               this.consciousness = MedicalState.Consciousness.RECOVERING;
               this.recoveryRemaining = 2;
               this.sprintRemaining = 10;
               this.repeatRemaining = s.repeatCooldown;
               if (this.cause == MedicalState.Cause.FATIGUE) {
                  this.systemic.rested();
               }
            }
         } else if (this.consciousness == MedicalState.Consciousness.RECOVERING && --this.recoveryRemaining <= 0) {
            this.consciousness = MedicalState.Consciousness.CONSCIOUS;
         }
      }
   }

   public float exertionSyncopeChance(float exertion, MedicalSettings s) {
      if (s.unconsciousness && s.exertionSyncope && !this.unconscious() && this.repeatRemaining <= 0) {
         float reserve = Math.min(this.blood, this.circulation(s));
         float span = Math.max(1.0F, s.exertionBlood - s.bloodEntry);
         float vulnerability = bounded((s.exertionBlood - reserve) / span, 1.0F);
         return bounded(s.exertionChance * bounded(exertion, 1.0F) * vulnerability * vulnerability, 1.0F);
      } else {
         return 0.0F;
      }
   }

   private void enter(MedicalState.Cause why, MedicalSettings s, RandomGenerator random) {
      this.consciousness = MedicalState.Consciousness.UNCONSCIOUS;
      this.cause = why;
      int min = Math.max(1, s.minimumEpisode);
      int max = Math.max(min, s.maximumEpisode);
      this.episodeChosen = min + random.nextInt(max - min + 1);
      this.episodeRemaining = this.episodeChosen;
      this.recoveryRemaining = 0;
   }

   public boolean knockout(float chance, RandomGenerator random) {
      if (!this.unconscious() && chance > 0.0F && random != null && !(random.nextFloat() >= chance)) {
         this.consciousness = MedicalState.Consciousness.UNCONSCIOUS;
         this.cause = MedicalState.Cause.HEAD_TRAUMA;
         this.episodeChosen = this.episodeRemaining = 3 + random.nextInt(8);
         this.recoveryRemaining = 0;
         return true;
      } else {
         return false;
      }
   }

   public void collapse(int seconds) {
      this.consciousness = MedicalState.Consciousness.UNCONSCIOUS;
      this.cause = MedicalState.Cause.FATIGUE;
      this.episodeChosen = this.episodeRemaining = Math.max(1, Math.min(86400, seconds));
      this.recoveryRemaining = 0;
      this.systemic.collapseDue = false;
   }

   public void revive() {
      this.vomiting.clear();
      this.stumbleTicks = 0;
      this.faintedProne = false;
      this.concussion = this.concussionStep = this.pendingHeadImpact = 0.0F;
      this.concussionCourse.clear();
      Arrays.fill(this.bleeding, 0.0F);
      Arrays.fill(this.internal, 0.0F);
      this.blood = Math.max(50.0F, this.blood);

      for (BodyPart part : BodyPart.values()) {
         this.wounds.reduceFlow(part, false, Float.MAX_VALUE);
         this.wounds.reduceFlow(part, true, Float.MAX_VALUE);
      }

      this.wounds.summarise(this);
      this.salineSupport = 0.0F;
      this.salinePending = 0.0F;
      this.salineInfusion = 0;
      this.salineHold = 0;
      this.salineCooldown = 0;
      this.refill = 0.0F;
      this.fluidDeficit = 0.0F;
      this.vasodilation = 0.0F;
      this.consciousness = MedicalState.Consciousness.CONSCIOUS;
      this.cause = MedicalState.Cause.NONE;
      this.lowBloodSeconds = 0;
      this.episodeRemaining = 0;
      this.recoveryRemaining = 0;
   }

   public void clear() {
      this.load(Map.of());
   }

   public Map<String, Number> save() {
      Map<String, Number> out = new LinkedHashMap<>();
      out.put("schema", 13);
      out.put("faintedProne", this.faintedProne ? 1 : 0);
      out.put("blood", this.blood);
      out.put("salineSupport", this.salineSupport);
      out.put("salinePending", this.salinePending);
      out.put("concussion", this.concussion);
      out.put("concussionStep", this.concussionStep);
      out.put("salineInfusion", this.salineInfusion);
      out.put("salineHold", this.salineHold);
      out.put("salineCooldown", this.salineCooldown);
      out.put("actualPain", this.actualPain);
      out.put("feltPain", this.feltPain);
      out.put("impulse", this.impulse);
      out.put("impulseStep", this.impulseStep);
      out.put("impulseRemaining", this.impulseRemaining);
      out.put("opiumRemaining", this.opiumRemaining);
      out.put("morphineRemaining", this.morphineRemaining);
      out.put("consciousness", this.consciousness.ordinal());
      out.put("cause", this.cause.ordinal());
      out.put("episodeRemaining", this.episodeRemaining);
      out.put("episodeChosen", this.episodeChosen);
      out.put("lowBloodSeconds", this.lowBloodSeconds);
      out.put("repeatRemaining", this.repeatRemaining);
      out.put("recoveryRemaining", this.recoveryRemaining);
      out.put("sprintRemaining", this.sprintRemaining);
      out.put("refill", this.refill);
      out.put("fluidDeficit", this.fluidDeficit);
      out.put("opiumElapsed", this.opiumElapsed);
      out.put("morphineElapsed", this.morphineElapsed);
      out.put("morphineDose", this.morphineDose);
      out.put("stressPeak", this.stressPeak);
      out.put("stressElapsed", this.stressElapsed);
      out.put("stressRemaining", this.stressRemaining);
      out.put("relief", this.relief);
      out.put("stressRelief", this.stressRelief);
      out.put("vasodilation", this.vasodilation);
      out.put("sedation", this.sedation);
      this.antibiotics.save(out);
      this.systemic.save(out);
      this.infectionSymptoms.save(out);
      this.vomiting.save(out);
      this.foodPoisoning.save(out);
      this.nausea.save(out);
      this.concussionCourse.save(out);
      this.blastCourse.save(out);
      this.stressReaction.save(out);
      out.put("stumbleTicks", this.stumbleTicks);
      this.wounds.save(out);

      for (int i = 0; i < 8; i++) {
         out.put("contaminated" + i, this.contaminated[i] ? 1 : 0);
         out.put("infection" + i, this.infection[i]);
         out.put("exposureSeconds" + i, this.exposureSeconds[i]);
         out.put("fracture" + i, this.fractures[i]);
         out.put("recovery" + i, this.recovery[i]);
         out.put("recoveryTotal" + i, this.recoveryTotal[i]);
         out.put("recoveryCare" + i, this.recoveryCare[i]);
         out.put("splinted" + i, this.splinted[i] ? 1 : 0);
         out.put("bleeding" + i, this.bleeding[i]);
         out.put("internalPart" + i, this.internal[i]);
         out.put("burn" + i, this.burns[i]);
         out.put("severe" + i, this.severe[i] ? 1 : 0);
         out.put("dressed" + i, this.dressed[i] ? 1 : 0);
         out.put("processed" + i, this.processed[i] ? 1 : 0);
         out.put("burnDressed" + i, this.burnDressed[i] ? 1 : 0);
         out.put("burnProcessed" + i, this.burnProcessed[i] ? 1 : 0);
         out.put("tourniquet" + i, this.tourniquets[i]);
         out.put("burnRecoveryTotal" + i, this.burnRecoveryTotal[i]);
         out.put("burnStep" + i, this.burnStep[i]);
         out.put("tourniquetAge" + i, this.tourniquetAge[i]);
         out.put("burnDepth" + i, this.burnDepth[i]);
         out.put("drugHealing" + i, this.drugHealing[i]);
         out.put("drugHealingSeconds" + i, this.drugHealingSeconds[i]);
         out.put("readyHealing" + i, this.readyHealing[i]);
         out.put("bruise" + i, this.bruises[i]);
         out.put("bruiseStep" + i, this.bruiseStep[i]);
      }

      return out;
   }

   private static float f(Map<String, Number> data, String key, float max) {
      return bounded(data.getOrDefault(key, 0).floatValue(), max);
   }

   private static int n(Map<String, Number> data, String key, int max) {
      double value = data.getOrDefault(key, 0).doubleValue();
      return Double.isFinite(value) ? (int)Math.max(0.0, Math.min((double)max, value)) : 0;
   }

   public void load(Map<String, Number> data) {
      Arrays.fill(this.naturalRepair, 0.0F);
      this.shedExternally = 0.0F;
      this.faintedProne = n(data, "faintedProne", 1) > 0;
      this.concussion = f(data, "concussion", 1.0F);
      this.concussionStep = f(data, "concussionStep", 1.0F);
      this.pendingHeadImpact = 0.0F;
      this.antibiotics.load(data);
      this.systemic.load(data);
      this.infectionSymptoms.load(data);
      this.vomiting.load(data);
      this.foodPoisoning.load(data);
      this.nausea.load(data);
      this.concussionCourse.load(data);
      this.blastCourse.load(data);
      this.stressReaction.load(data);
      this.stumbleTicks = n(data, "stumbleTicks", 60);
      this.blood = data.containsKey("blood") ? f(data, "blood", 100.0F) : 100.0F;
      this.salineSupport = f(data, "salineSupport", 20.0F);
      this.salinePending = f(data, "salinePending", 12.0F);
      this.salineInfusion = n(data, "salineInfusion", 20);
      this.salineHold = n(data, "salineHold", 120);
      this.salineCooldown = n(data, "salineCooldown", 60);
      if (this.salineInfusion == 0) {
         this.salinePending = 0.0F;
      }

      this.actualPain = f(data, "actualPain", 100.0F);
      this.feltPain = f(data, "feltPain", 100.0F);
      this.impulse = f(data, "impulse", 100.0F);
      this.impulseStep = f(data, "impulseStep", 100.0F);
      this.impulseRemaining = n(data, "impulseRemaining", 86400);
      this.opiumRemaining = n(data, "opiumRemaining", 86400);
      this.morphineRemaining = n(data, "morphineRemaining", 86400);
      this.morphineDose = this.morphineRemaining > 0 ? (data.containsKey("morphineDose") ? f(data, "morphineDose", 1.0F) : 1.0F) : 0.0F;
      this.consciousness = MedicalState.Consciousness.values()[n(data, "consciousness", MedicalState.Consciousness.values().length - 1)];
      this.cause = MedicalState.Cause.values()[n(data, "cause", MedicalState.Cause.values().length - 1)];
      this.episodeRemaining = n(data, "episodeRemaining", 86400);
      this.episodeChosen = n(data, "episodeChosen", 86400);
      this.lowBloodSeconds = n(data, "lowBloodSeconds", 2);
      this.repeatRemaining = n(data, "repeatRemaining", 86400);
      this.recoveryRemaining = n(data, "recoveryRemaining", 2);
      this.sprintRemaining = n(data, "sprintRemaining", 10);
      this.refill = f(data, "refill", 12.0F);
      this.fluidDeficit = f(data, "fluidDeficit", 30.0F);
      this.opiumElapsed = data.containsKey("opiumElapsed") ? n(data, "opiumElapsed", 86400) : (this.opiumRemaining > 0 ? 86400 : 0);
      this.morphineElapsed = data.containsKey("morphineElapsed") ? n(data, "morphineElapsed", 86400) : (this.morphineRemaining > 0 ? 86400 : 0);
      this.stressPeak = f(data, "stressPeak", 1.0F);
      this.stressElapsed = n(data, "stressElapsed", 86400);
      this.stressRemaining = n(data, "stressRemaining", 86400);
      if (this.stressRemaining == 0) {
         this.stressPeak = 0.0F;
         this.stressElapsed = 0;
      }

      this.relief = f(data, "relief", 1.0F);
      this.stressRelief = f(data, "stressRelief", 1.0F);
      this.vasodilation = f(data, "vasodilation", 10.0F);
      this.sedation = f(data, "sedation", 1.0F);
      this.recovered = 0.0F;

      for (BodyPart part : BodyPart.values()) {
         int site = part.ordinal();
         this.contaminated[site] = n(data, "contaminated" + site, 1) > 0;
         this.bruises[site] = f(data, "bruise" + site, 1.0F);
         this.bruiseStep[site] = f(data, "bruiseStep" + site, 1.0F);
         this.infection[site] = f(data, "infection" + site, 1.0F);
         this.exposureSeconds[site] = n(data, "exposureSeconds" + site, 86400);
         int i = part.ordinal();
         this.fractures[i] = part.limb() ? (byte)n(data, "fracture" + i, 2) : 0;
         this.recovery[i] = n(data, "recovery" + i, 1728000);
         this.recoveryTotal[i] = n(data, "recoveryTotal" + i, 1728000);
         if (this.recoveryTotal[i] == 0) {
            this.recoveryTotal[i] = this.recovery[i];
         }

         this.recoveryCare[i] = (byte)(data.containsKey("recoveryCare" + i) ? (byte)n(data, "recoveryCare" + i, 3) : (this.fractures[i] == 2 ? 1 : 0));
         this.splinted[i] = this.fractures[i] > 0
            && (data.containsKey("splinted" + i) ? n(data, "splinted" + i, 1) > 0 : this.fractures[i] == 2 && this.recoveryCare[i] == 1);
         this.bleeding[i] = f(data, "bleeding" + i, 1.0F);
         this.internal[i] = f(data, "internalPart" + i, 1.0F);
         this.burns[i] = f(data, "burn" + i, 1.0F);
         this.burnDepth[i] = this.burns[i] > 0.0F
            ? (byte)(
               data.containsKey("burnDepth" + i) ? Math.max(1, n(data, "burnDepth" + i, 3)) : (this.burns[i] >= 0.6F ? 3 : (this.burns[i] >= 0.25F ? 2 : 1))
            )
            : 0;
         if (n(data, "schema", 13) < 6 && (this.bleeding[i] > 0.0F || this.burns[i] >= 0.25F)) {
            this.contaminated[i] = true;
         }

         this.severe[i] = part.limb() && n(data, "severe" + i, 1) != 0;
         this.dressed[i] = n(data, "dressed" + i, 1) != 0;
         this.processed[i] = n(data, "processed" + i, 1) != 0;
         this.burnDressed[i] = n(data, "burnDressed" + i, 1) != 0;
         this.burnProcessed[i] = n(data, "burnProcessed" + i, 1) != 0;
         this.tourniquets[i] = part.injectionSite() ? n(data, "tourniquet" + i, 86400) : 0;
         this.tourniquetAge[i] = this.tourniquets[i] > 0 ? n(data, "tourniquetAge" + i, 86400) : 0;
         this.burnRecoveryTotal[i] = n(data, "burnRecoveryTotal" + i, 86400);
         this.burnStep[i] = f(data, "burnStep" + i, 1.0F);
         this.drugHealing[i] = f(data, "drugHealing" + i, 100.0F);
         this.drugHealingSeconds[i] = n(data, "drugHealingSeconds" + i, 30);
         this.readyHealing[i] = f(data, "readyHealing" + i, 100.0F);
      }

      if (n(data, "schema", 13) >= 9) {
         this.wounds.load(data);
         if (n(data, "schema", 13) < 11) {
            this.wounds.migrateBurnRecords(this);
         }

         this.wounds.summarise(this);
      } else {
         this.wounds.migrate(this);
      }
   }

   public boolean antibioticIndication(MedicalSettings s) {
      if (!s.antibiotics) {
         return false;
      } else if (s.foodPoisoning.enabled && this.foodPoisoning.antibioticIndicated()) {
         return true;
      } else if (!s.restrictChemicalHealing && !(s.antibioticSuppression > 0.0F) && !(s.antibioticHealing > 0.0F)) {
         if (!s.woundInfections) {
            return false;
         } else {
            for (int i = 0; i < 8; i++) {
               if (this.infection[i] > 0.0F) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return true;
      }
   }

   public float infectionDamage(BodyPart part, float maximum, MedicalSettings s) {
      return s.woundInfections ? maximum * Math.max(0.0F, this.infection[part.ordinal()] - 0.25F) * 0.005F : 0.0F;
   }

   public record Activity(float exertion, boolean cold, boolean sleeping) {
      public static final MedicalState.Activity REST = new MedicalState.Activity(0.0F, false, false);

      public Activity(float exertion, boolean cold) {
         this(exertion, cold, false);
      }
   }

   public static enum Cause {
      NONE,
      BLOOD,
      PAIN,
      SEVERE_LIMB,
      HEAD_TRAUMA,
      EXERTION,
      DRUG,
      FATIGUE;
   }

   public static enum Consciousness {
      CONSCIOUS,
      UNCONSCIOUS,
      RECOVERING;
   }

   public static enum Drug {
      OPIUM,
      MORPHINE;
   }
}
