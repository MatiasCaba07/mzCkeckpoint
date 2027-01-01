/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.random.RandomGenerator;

public final class BlastInjuryRules {
   private static final double[] BASE = new double[]{0.1, 0.1, 0.1, 0.025, 0.45, 0.1, 0.1, 0.025};
   private static final double[] FRAGMENT_AREA = new double[]{0.08, 0.09, 0.16, 0.05, 0.32, 0.09, 0.16, 0.05};
   public static final float MAX_LOAD = 2.0F;
   public static final float EAR_THRESHOLD = 0.03F;
   public static final float RUPTURE_THRESHOLD = 0.55F;
   public static final float LUNG_THRESHOLD = 0.45F;
   public static final int MAX_FRAGMENTS_PER_PART = 3;
   public static final int MAX_FRAGMENTS = 6;
   public static final double FRAGMENT_DENSITY = 3.0;
   public static final double TERTIARY_SPEED = 0.3;

   private BlastInjuryRules() {
   }

   public static double[] exposureWeights(double[] visibility) {
      double[] weights = (double[])BASE.clone();
      if (visibility != null && visibility.length == 8) {
         for (int i = 0; i < weights.length; i++) {
            weights[i] *= 0.15 + 0.85 * exposure(visibility[i]);
         }

         return weights;
      } else {
         return weights;
      }
   }

   private static double exposure(double value) {
      return Double.isFinite(value) ? Math.max(0.0, Math.min(1.0, value)) : 0.0;
   }

   private static float unit(float value) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, value)) : 0.0F;
   }

   private static float ramp(float value, float from, float to) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, (value - from) / (to - from))) : 0.0F;
   }

   public static boolean additional(
      MedicalState state,
      BodyPart part,
      float tissueDamage,
      float maxHp,
      boolean pressure,
      boolean skinStopped,
      float heatFraction,
      MedicalSettings settings,
      InjuryOrigin.Cause burnCause
   ) {
      if (tissueDamage > 0.0F && Float.isFinite(tissueDamage) && maxHp > 0.0F && Float.isFinite(maxHp)) {
         float severity = Math.min(1.0F, tissueDamage / maxHp);
         boolean changed = false;
         if (pressure && !skinStopped && severity >= 0.5F) {
            state.wounds.add(part, Wound.Kind.CUT, severity * 0.5F, severity * 0.2F, InjuryOrigin.unlocated(InjuryOrigin.Cause.BLUNT));
            state.processed[part.ordinal()] = false;
            changed = true;
         }

         float heat = Float.isFinite(heatFraction) ? Math.max(0.0F, Math.min(1.0F, heatFraction)) : 0.0F;
         if (settings.burns && heat > 0.0F) {
            float burnSeverity = severity * heat;
            if (!(burnSeverity > 0.0F)) {
               return changed;
            }

            Wound burn = state.wounds.add(part, Wound.Kind.BURN, burnSeverity, 0.0F, InjuryOrigin.unlocated(burnCause));
            burn.area = MedicalState.combined(burn.area, Math.min(1.0F, burnSeverity * Math.max(0.0F, settings.heatMultiplier)));
            burn.prepared = false;
            int i = part.ordinal();
            state.burnDressed[i] = false;
            state.burnProcessed[i] = false;
            state.burnStep[i] = 0.0F;
            state.burnRecoveryTotal[i] = 0;
            changed = true;
         }

         if (changed) {
            state.wounds.summarise(state);
         }

         return changed;
      } else {
         return false;
      }
   }

   public static float tntHeat(double distance) {
      return tntHeat(distance, 8.0, 1.0, false);
   }

   public static float tntHeat(double distance, double damageRadius, double visibility, boolean underwater) {
      return blastHeat(distance, damageRadius, visibility, underwater);
   }

   public static float blastHeat(double distance, double damageRadius, double visibility, boolean underwater) {
      return flashHeat(distance, damageRadius, visibility, underwater, 0.28, 0.45);
   }

   public static float fireballHeat(double distance, double damageRadius, double visibility, boolean underwater) {
      return flashHeat(distance, damageRadius, visibility, underwater, 0.65, 0.65);
   }

   private static float flashHeat(double distance, double damageRadius, double visibility, boolean underwater, double rangeFraction, double maximum) {
      if (!underwater && Double.isFinite(distance) && !(distance < 0.0) && Double.isFinite(damageRadius) && !(damageRadius <= 0.0)) {
         double range = damageRadius * rangeFraction;
         return (float)(Math.max(0.0, 1.0 - distance / range) * maximum * exposure(visibility));
      } else {
         return 0.0F;
      }
   }

   public static float primaryLoad(double distance, double damageRadius, double power, double visibility, boolean underwater) {
      if (Double.isFinite(distance) && !(distance < 0.0) && Double.isFinite(damageRadius) && !(damageRadius <= 0.0)) {
         double scaled = distance / damageRadius;
         if (scaled >= 1.0) {
            return 0.0F;
         } else {
            double size = Math.max(0.4, Math.min(1.0, 0.4 + 0.15 * (Double.isFinite(power) ? Math.max(0.0, power) : 0.0)));
            double load = 1.2 * Math.pow(1.0 - scaled, 1.5) * size * (0.3 + 0.7 * exposure(visibility)) * (underwater ? 1.4 : 1.0);
            return (float)Math.min(2.0, load);
         }
      } else {
         return 0.0F;
      }
   }

   public static float damageLoad(float acceptedTissue, float totalMaxHp) {
      return acceptedTissue > 0.0F && Float.isFinite(acceptedTissue) && totalMaxHp > 0.0F && Float.isFinite(totalMaxHp)
         ? Math.min(1.0F, 1.2F * acceptedTissue / totalMaxHp)
         : 0.0F;
   }

   public static float enclosure(float walls) {
      return 1.0F + 0.6F * (Float.isFinite(walls) ? Math.max(0.0F, Math.min(1.0F, walls)) : 0.0F);
   }

   public static float knockout(float concussion) {
      float level = Float.isFinite(concussion) ? Math.max(0.0F, Math.min(1.0F, concussion)) : 0.0F;
      return level < 0.7F ? 0.0F : Math.min(0.36F, (level - 0.7F) * 1.2F);
   }

   public static float brainDose(float headLoad, boolean helmeted, float helmetShield, float multiplier) {
      float dose = Float.isFinite(headLoad) ? Math.max(0.0F, Math.min(2.0F, headLoad)) : 0.0F;
      float scale = Float.isFinite(multiplier) ? Math.max(0.0F, Math.min(4.0F, multiplier)) : 1.0F;
      return Math.min(4.0F, dose * scale * (helmeted ? 1.0F - Math.min(0.9F, unit(helmetShield)) : 1.0F));
   }

   public static BlastInjuryRules.Ear ear(float load) {
      if (load >= 0.03F && Float.isFinite(load)) {
         float strength = ramp(load, 0.03F, 1.0F);
         float loss = ramp(load, 0.1F, 0.9F) * 0.6F;
         boolean rupture = load >= 0.55F;
         int lossSeconds = loss <= 0.0F ? 0 : (rupture ? 180 + Math.round(240.0F * strength) : 8 + Math.round(80.0F * strength));
         return new BlastInjuryRules.Ear(0.3F + 0.7F * ramp(load, 0.03F, 0.6F), 4 + Math.round(116.0F * strength), loss, lossSeconds, rupture);
      } else {
         return BlastInjuryRules.Ear.NONE;
      }
   }

   public static BlastInjuryRules.Lung lung(float load) {
      if (load >= 0.45F && Float.isFinite(load)) {
         float strength = ramp(load, 0.45F, 1.2F);
         return new BlastInjuryRules.Lung(0.25F + 0.55F * strength, 0.05F + 0.2F * strength, 0.35F + 0.65F * strength, 20 + Math.round(160.0F * strength));
      } else {
         return BlastInjuryRules.Lung.NONE;
      }
   }

   public static boolean lungInjury(MedicalState state, BlastInjuryRules.Lung lung) {
      if (lung != null && lung.severity() > 0.0F) {
         state.wounds.add(BodyPart.BODY, Wound.Kind.INTERNAL, lung.severity(), lung.vessel(), InjuryOrigin.unlocated(InjuryOrigin.Cause.BLUNT));
         state.processed[BodyPart.BODY.ordinal()] = false;
         state.wounds.summarise(state);
         return true;
      } else {
         return false;
      }
   }

   public static float fragmentYield(double casing, double debris) {
      return (float)Math.max(0.0, Math.min(1.5, exposure(casing) + exposure(debris)));
   }

   public static double debris(int breakableBlocks) {
      return breakableBlocks <= 0 ? 0.0 : Math.min(1.0, breakableBlocks / 24.0);
   }

   public static double fragmentHits(int part, double distance, double damageRadius, double visibility, float yield) {
      if (part >= 0
         && part < FRAGMENT_AREA.length
         && Double.isFinite(distance)
         && !(distance < 0.0)
         && Double.isFinite(damageRadius)
         && !(damageRadius <= 0.0)
         && yield > 0.0F
         && Float.isFinite(yield)) {
         double scaled = distance / damageRadius;
         return scaled >= 1.0 ? 0.0 : 3.0 * yield * FRAGMENT_AREA[part] * exposure(visibility) * (1.0 - scaled) * (1.0 - scaled);
      } else {
         return 0.0;
      }
   }

   public static int fragmentCount(double expected, RandomGenerator random) {
      if (!(expected > 0.0) || !Double.isFinite(expected)) {
         return 0;
      } else if (random == null) {
         return (int)Math.min(3L, Math.round(expected));
      } else {
         double limit = Math.exp(-expected);
         double product = random.nextDouble();

         int count;
         for (count = 0; product > limit && count < 3; product *= random.nextDouble()) {
            count++;
         }

         return count;
      }
   }

   public static float fragmentSeverity(double distance, double damageRadius, float roll) {
      if (Double.isFinite(distance) && Double.isFinite(damageRadius) && !(damageRadius <= 0.0)) {
         double close = Math.max(0.0, 1.0 - Math.max(0.0, distance) / damageRadius);
         float spread = 0.6F + 0.4F * (Float.isFinite(roll) ? unit(roll) : 0.5F);
         return (float)Math.min(0.75, 0.15 + 0.45 * close * spread);
      } else {
         return 0.0F;
      }
   }

   public static int fragments(MedicalState state, BodyPart part, int hits, float severity, InjuryOrigin origin) {
      if (hits > 0 && severity > 0.0F && Float.isFinite(severity)) {
         int count = Math.min(3, hits);
         InjuryOrigin located = origin == null
            ? InjuryOrigin.unlocated(InjuryOrigin.Cause.SHRAPNEL)
            : new InjuryOrigin(InjuryOrigin.Cause.SHRAPNEL, origin.located(), origin.x(), origin.y(), origin.z());
         float wound = Math.min(1.0F, severity);

         for (int i = 0; i < count; i++) {
            Wound fragment = state.wounds.add(part, Wound.Kind.PUNCTURE, wound, wound * 0.8F, located);
            fragment.contamination = Math.max(fragment.contamination, 0.2F);
         }

         int site = part.ordinal();
         state.processed[site] = false;
         state.contaminated[site] = true;
         state.wounds.summarise(state);
         return count;
      } else {
         return 0;
      }
   }

   public static float tertiaryShare(double impactSpeed) {
      return Double.isFinite(impactSpeed) && !(impactSpeed <= 0.3) ? (float)Math.min(0.5, (impactSpeed - 0.3) / 0.7 * 0.5) : 0.0F;
   }

   public static double[] tertiaryWeights(double height) {
      double h = exposure(height);
      if (h >= 0.78) {
         return new double[]{0.45, 0.1, 0.0, 0.0, 0.35, 0.1, 0.0, 0.0};
      } else {
         return h >= 0.38 ? new double[]{0.12, 0.15, 0.04, 0.0, 0.5, 0.15, 0.04, 0.0} : new double[]{0.0, 0.04, 0.3, 0.14, 0.08, 0.04, 0.3, 0.1};
      }
   }

   public static double[] withTertiary(double[] weights, float share, double[] impact) {
      if (weights != null && impact != null && weights.length == 8 && impact.length == 8 && share > 0.0F && Float.isFinite(share)) {
         double total = 0.0;
         double contact = 0.0;

         for (int i = 0; i < 8; i++) {
            total += weights[i];
            contact += impact[i];
         }

         if (total > 0.0 && contact > 0.0) {
            double s = Math.min(0.5, (double)share);
            double[] result = new double[8];

            for (int i = 0; i < 8; i++) {
               result[i] = (1.0 - s) * weights[i] / total + s * impact[i] / contact;
            }

            return result;
         } else {
            return weights;
         }
      } else {
         return weights;
      }
   }

   public record Ear(float ringing, int ringingSeconds, float hearingLoss, int hearingSeconds, boolean rupture) {
      public static final BlastInjuryRules.Ear NONE = new BlastInjuryRules.Ear(0.0F, 0, 0.0F, 0, false);
   }

   public record Lung(float severity, float vessel, float breathlessness, int seconds) {
      public static final BlastInjuryRules.Lung NONE = new BlastInjuryRules.Lung(0.0F, 0.0F, 0.0F, 0);
   }
}
