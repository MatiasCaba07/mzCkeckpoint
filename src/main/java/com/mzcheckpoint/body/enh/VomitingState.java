/*
 * Adaptado de First Aid Enhanced 2.0.0 (sadcat), basado en FirstAid (Ichttt, 2017-2024). Licencia GPL-3.0-only.
 * Código decompilado y limpiado; sin dependencias de Minecraft. Ver LICENSE_FIRSTAID_ENHANCED.md.
 */
package com.mzcheckpoint.body.enh;

import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

public final class VomitingState {
   public static final float MODERATE_TORSO_BLEEDING = 0.25F;
   public static final float SEVERE_TORSO_BLEEDING = 0.65F;
   public static final float GASTRIC_THRESHOLD = 0.15F;
   public static final float SEVERE_GASTRIC = 0.6F;
   public static final double EPISODE_SPEED = 0.25;
   private static final int MAX_DURATION = 120;
   private static final int MAX_COOLDOWN = 3600;
   private static final int RECOVERY = 40;
   private VomitingState.Kind kind = VomitingState.Kind.NONE;
   private int intensity;
   private int remainingTicks;
   private int episodeTicks;
   private int cooldownTicks;
   private int recoveryTicks;
   private int recoveryIntensity;
   private int demand;
   private double recoveryReduction;

   public VomitingState.Kind kind() {
      return this.kind;
   }

   public int intensity() {
      return this.intensity;
   }

   public int remainingTicks() {
      return this.remainingTicks;
   }

   public int episodeTicks() {
      return this.episodeTicks;
   }

   public int elapsedTicks() {
      return this.active() ? this.episodeTicks - this.remainingTicks : 0;
   }

   public int cooldownTicks() {
      return this.cooldownTicks;
   }

   public int demand() {
      return this.demand;
   }

   public int recoveryTicks() {
      return this.recoveryTicks;
   }

   public int recoveryIntensity() {
      return this.recoveryIntensity;
   }

   public boolean active() {
      return this.remainingTicks > 0;
   }

   public boolean retching() {
      return this.active() && this.kind == VomitingState.Kind.RETCH;
   }

   public boolean unstable() {
      return this.active() && this.intensity == 2 || this.recoveryTicks > 0 && this.recoveryIntensity == 2;
   }

   public double movementFactor() {
      return this.active() ? 1.0 - 0.75 * smooth(this.elapsedTicks() / 6.0) : 1.0 - this.recoveryReduction * smooth(this.recoveryTicks / 40.0);
   }

   private static double smooth(double value) {
      double x = Math.max(0.0, Math.min(1.0, value));
      return x * x * (3.0 - 2.0 * x);
   }

   public boolean emitPulse() {
      int elapsed = this.elapsedTicks();
      return this.active()
         && this.kind != VomitingState.Kind.RETCH
         && elapsed >= 8
         && this.remainingTicks > 8
         && (elapsed - 8) % (this.intensity == 2 ? 6 : 10) == 0;
   }

   public boolean tick(int alcoholLevel, float torsoInternalBleeding, boolean enabled, boolean conscious, RandomGenerator random) {
      return this.tick(alcoholLevel, torsoInternalBleeding, 0, 0.0F, enabled, conscious, random);
   }

   public boolean tick(int alcoholLevel, float torsoInternalBleeding, int neurologicalDemand, boolean enabled, boolean conscious, RandomGenerator random) {
      return this.tick(alcoholLevel, torsoInternalBleeding, neurologicalDemand, 0.0F, enabled, conscious, random);
   }

   public boolean tick(
      int alcoholLevel, float torsoInternalBleeding, int neurologicalDemand, float gastric, boolean enabled, boolean conscious, RandomGenerator random
   ) {
      if (!enabled) {
         this.clear();
         return false;
      } else {
         Objects.requireNonNull(random, "random");
         float bleeding = Float.isFinite(torsoInternalBleeding) ? Math.max(0.0F, torsoInternalBleeding) : 0.0F;
         float nausea = Float.isFinite(gastric) ? Math.max(0.0F, Math.min(1.0F, gastric)) : 0.0F;
         int bloodDemand = bleeding >= 0.65F ? 2 : (bleeding >= 0.25F ? 1 : 0);
         int alcoholDemand = alcoholLevel >= 6 ? 2 : (alcoholLevel == 5 ? 1 : 0);
         int gastricDemand = nausea >= 0.6F ? 2 : (nausea >= 0.15F ? 1 : 0);
         int otherDemand = Math.max(Math.max(bloodDemand, alcoholDemand), Math.max(0, Math.min(2, neurologicalDemand)));
         int nextDemand = Math.max(otherDemand, gastricDemand);
         VomitingState.Kind nextKind = bloodDemand > 0 ? VomitingState.Kind.BLOOD : (nextDemand > 0 ? VomitingState.Kind.NORMAL : VomitingState.Kind.NONE);
         if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
         }

         if (this.recoveryTicks > 0) {
            this.recoveryTicks--;
         }

         if (this.recoveryTicks == 0) {
            this.recoveryIntensity = 0;
            this.recoveryReduction = 0.0;
         }

         if (nextDemand == 0) {
            if (this.active()) {
               this.beginRecovery(this.intensity, 1.0 - this.movementFactor());
               this.cooldownTicks = Math.max(this.cooldownTicks, 40);
            }

            this.stopEpisode();
            this.demand = 0;
            return false;
         } else if (!conscious) {
            this.cooldownTicks = Math.max(this.cooldownTicks, 100);
            this.stopEpisode();
            this.recoveryTicks = this.recoveryIntensity = 0;
            this.recoveryReduction = 0.0;
            this.demand = nextDemand;
            return false;
         } else if (this.active()) {
            if (this.kind != VomitingState.Kind.RETCH || nextKind == VomitingState.Kind.BLOOD) {
               this.kind = nextKind;
            }

            this.intensity = this.kind == VomitingState.Kind.RETCH ? 1 : nextDemand;
            this.demand = nextDemand;
            double reduction = 1.0 - this.movementFactor();
            if (--this.remainingTicks == 0) {
               int finishedIntensity = this.intensity;
               this.stopEpisode();
               this.beginRecovery(finishedIntensity, reduction);
               this.cooldownTicks = interval(nextKind, finishedIntensity, otherDemand, gastricDemand, nausea, random);
            }

            return false;
         } else {
            if (this.demand == 0 || nextDemand > this.demand) {
               int onset = gastricDemand > otherDemand
                  ? Math.max(20, gastricInterval(nausea, random) / 2)
                  : (nextDemand == 2 ? between(random, 40, 80) : between(random, 100, 180));
               this.cooldownTicks = this.cooldownTicks == 0 ? onset : Math.min(this.cooldownTicks, onset);
            }

            this.demand = nextDemand;
            if (this.cooldownTicks > 0) {
               return false;
            } else {
               boolean retch = bloodDemand == 0 && gastricDemand > 0 && gastricDemand >= otherDemand && random.nextFloat() < (nausea < 0.35F ? 0.6F : 0.25F);
               this.kind = retch ? VomitingState.Kind.RETCH : nextKind;
               this.intensity = retch ? 1 : nextDemand;
               this.episodeTicks = this.remainingTicks = retch
                  ? between(random, 24, 40)
                  : (nextDemand == 2 ? between(random, 80, 120) : between(random, 40, 60));
               return true;
            }
         }
      }
   }

   private static int interval(VomitingState.Kind kind, int intensity, int otherDemand, int gastricDemand, float nausea, RandomGenerator random) {
      int base = otherDemand > 0 ? interval(kind, intensity, random) : Integer.MAX_VALUE;
      return gastricDemand > 0 ? Math.min(base, gastricInterval(nausea, random)) : base;
   }

   private static int interval(VomitingState.Kind kind, int intensity, RandomGenerator random) {
      if (intensity == 2) {
         return kind == VomitingState.Kind.BLOOD ? between(random, 240, 400) : between(random, 200, 360);
      } else {
         return kind == VomitingState.Kind.BLOOD ? between(random, 600, 1000) : between(random, 500, 800);
      }
   }

   public static int gastricInterval(float nausea, RandomGenerator random) {
      double seconds = 15.0 + 120.0 * Math.pow(1.0F - Math.max(0.0F, Math.min(1.0F, nausea)), 1.6);
      return (int)Math.round(seconds * 20.0 * (0.75 + 0.5 * random.nextDouble()));
   }

   private static int between(RandomGenerator random, int minimum, int maximum) {
      return minimum + random.nextInt(maximum - minimum + 1);
   }

   private void stopEpisode() {
      this.kind = VomitingState.Kind.NONE;
      this.intensity = this.remainingTicks = this.episodeTicks = 0;
   }

   private void beginRecovery(int finishedIntensity, double reduction) {
      this.recoveryTicks = 40;
      this.recoveryIntensity = finishedIntensity;
      this.recoveryReduction = Math.max(0.0, Math.min(0.75, reduction));
   }

   public void clear() {
      this.stopEpisode();
      this.cooldownTicks = this.recoveryTicks = this.recoveryIntensity = this.demand = 0;
      this.recoveryReduction = 0.0;
   }

   public void save(Map<String, Number> out) {
      out.put("vomitKind", this.kind.ordinal());
      out.put("vomitIntensity", this.intensity);
      out.put("vomitRemainingTicks", this.remainingTicks);
      out.put("vomitEpisodeTicks", this.episodeTicks);
      out.put("vomitCooldownTicks", this.cooldownTicks);
      out.put("vomitRecoveryTicks", this.recoveryTicks);
      out.put("vomitRecoveryIntensity", this.recoveryIntensity);
      out.put("vomitRecoveryReduction", this.recoveryReduction);
      out.put("vomitDemand", this.demand);
   }

   public void load(Map<String, Number> data) {
      this.clear();
      int savedKind = number(data, "vomitKind", VomitingState.Kind.values().length - 1);
      this.intensity = number(data, "vomitIntensity", 2);
      this.episodeTicks = number(data, "vomitEpisodeTicks", 120);
      this.remainingTicks = Math.min(this.episodeTicks, number(data, "vomitRemainingTicks", 120));
      this.cooldownTicks = number(data, "vomitCooldownTicks", 3600);
      this.recoveryTicks = number(data, "vomitRecoveryTicks", 40);
      this.recoveryIntensity = this.recoveryTicks == 0
         ? 0
         : (data.containsKey("vomitRecoveryIntensity") ? Math.max(1, number(data, "vomitRecoveryIntensity", 2)) : 2);
      Number reduction = data.get("vomitRecoveryReduction");
      double savedReduction = reduction == null ? 0.1 : reduction.doubleValue();
      this.recoveryReduction = this.recoveryTicks > 0 && Double.isFinite(savedReduction) ? Math.max(0.0, Math.min(0.75, savedReduction)) : 0.0;
      this.demand = number(data, "vomitDemand", 2);
      this.kind = VomitingState.Kind.values()[savedKind];
      if (this.kind == VomitingState.Kind.NONE || this.intensity == 0 || this.remainingTicks == 0) {
         this.stopEpisode();
      } else if (this.kind == VomitingState.Kind.RETCH) {
         this.intensity = 1;
      }
   }

   private static int number(Map<String, Number> data, String key, int max) {
      Number number = data.get(key);
      double value = number == null ? 0.0 : number.doubleValue();
      return Double.isFinite(value) ? (int)Math.max(0.0, Math.min((double)max, value)) : 0;
   }

   public static enum Kind {
      NONE,
      NORMAL,
      BLOOD,
      RETCH;
   }
}
