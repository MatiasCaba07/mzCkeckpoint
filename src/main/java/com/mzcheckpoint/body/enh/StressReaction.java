/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;
import java.util.random.RandomGenerator;

public final class StressReaction {
   public static final float RING_THRESHOLD = 0.7F;
   public static final float NEAR_DEATH = 0.85F;
   public static final float DECAY = (float)Math.exp(-0.05);
   public static final int RETRY_SECONDS = 15;
   private static final StressReaction.Senses ALWAYS_AWARE = new StressReaction.Senses() {
      @Override
      public boolean aware() {
         return true;
      }

      @Override
      public boolean ringing() {
         return false;
      }
   };
   private final StressReaction.Senses senses;
   private float arousal;
   private float ringing;
   private float ringingStep;
   private int cooldown;
   private int episodes;

   public StressReaction() {
      this(null);
   }

   public StressReaction(StressReaction.Senses senses) {
      this.senses = senses == null ? ALWAYS_AWARE : senses;
   }

   public float arousal() {
      return this.arousal;
   }

   public float ringing() {
      return this.ringing;
   }

   public int cooldown() {
      return this.cooldown;
   }

   public int episodes() {
      return this.episodes;
   }

   private static float unit(float value) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, value)) : 0.0F;
   }

   static float ramp(float value, float from, float to) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, (value - from) / (to - from))) : 0.0F;
   }

   public static float injurySurge(float damageFraction, boolean newSevere) {
      return unit(unit(damageFraction) * 2.2F + (newSevere ? 0.3F : 0.0F));
   }

   public static float blastSurge(float load) {
      return load >= 0.03F && Float.isFinite(load) ? unit(0.35F + 0.9F * load) : 0.0F;
   }

   public static float startle(double distance, double damageRadius) {
      if (Double.isFinite(distance) && Double.isFinite(damageRadius) && !(damageRadius <= 0.0) && !(distance < damageRadius)) {
         double outer = damageRadius * 2.5;
         return distance >= outer ? 0.0F : (float)(0.35 * (outer - distance) / (outer - damageRadius));
      } else {
         return 0.0F;
      }
   }

   public static float sustained(float circulation, float feltPain, float criticalHealth, float adrenaline) {
      float blood = ramp(75.0F - (Float.isFinite(circulation) ? circulation : 100.0F), 0.0F, 25.0F);
      float pain = ramp(feltPain, 50.0F, 100.0F) * 0.7F;
      float dying = Float.isFinite(criticalHealth) && criticalHealth < 0.3F ? 0.6F + 0.4F * ramp(0.3F - criticalHealth, 0.0F, 0.3F) : 0.0F;
      return Math.max(Math.max(blood, pain), Math.max(dying, unit(adrenaline) * 0.5F));
   }

   public void surge(float amount, MedicalSettings s, RandomGenerator random) {
      if (s.stressReaction && this.senses.aware()) {
         float value = unit(amount);
         if (!(value <= 0.0F)) {
            this.arousal = MedicalState.combined(this.arousal, value);
            this.ring(s, random);
         }
      }
   }

   public void follow(float target, float rate, MedicalSettings s) {
      if (s.stressReaction && this.senses.aware()) {
         float goal = unit(target);
         if (goal > this.arousal) {
            this.arousal = this.arousal + (goal - this.arousal) * unit(rate);
         }
      }
   }

   public void tickSecond(float sustained, MedicalSettings s, RandomGenerator random) {
      this.tickSecond(sustained, false, s, random);
   }

   public void tickSecond(float sustained, boolean asleep, MedicalSettings s, RandomGenerator random) {
      if (!s.stressReaction) {
         this.clear();
      } else {
         boolean aware = !asleep && this.senses.aware();
         float floor = aware ? unit(sustained) : 0.0F;
         if (this.arousal < floor) {
            this.arousal = this.arousal + (floor - this.arousal) * 0.25F;
         } else {
            this.arousal = floor + (this.arousal - floor) * DECAY;
         }

         if (this.arousal < 0.001F) {
            this.arousal = 0.0F;
         }

         this.ringing = aware ? Math.max(0.0F, this.ringing - this.ringingStep) : 0.0F;
         if (this.ringing < 1.0E-4F) {
            this.ringing = this.ringingStep = 0.0F;
         }

         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (floor >= 0.85F) {
            this.ring(s, random);
         }
      }
   }

   private void ring(MedicalSettings s, RandomGenerator random) {
      if (s.stressTinnitus && this.cooldown <= 0 && !(this.arousal < 0.7F) && !(this.ringing > 0.0F) && !this.senses.ringing()) {
         float strength = ramp(this.arousal, 0.7F, 1.0F);
         float chance = unit(s.stressTinnitusChance) * (0.5F + 0.5F * strength);
         boolean rings = random == null ? chance >= 0.5F : random.nextFloat() < chance;
         if (!rings) {
            this.cooldown = 15;
         } else {
            int seconds = 6 + Math.round(10.0F * strength);
            this.ringing = Math.max(this.ringing, 0.15F + 0.2F * strength);
            this.ringingStep = this.ringing / seconds;
            this.cooldown = Math.max(1, s.stressTinnitusCooldown);
            this.episodes = this.episodes + 1 & 65535;
         }
      }
   }

   public StressReaction.Signs signs(MedicalSettings s) {
      return s.stressReaction && (!(this.arousal <= 0.0F) || !(this.ringing <= 0.0F))
         ? new StressReaction.Signs(
            this.arousal,
            ramp(this.arousal, 0.35F, 0.9F),
            ramp(this.arousal, 0.55F, 1.0F) * 0.8F,
            ramp(this.arousal, 0.45F, 1.0F),
            ramp(this.arousal, 0.65F, 1.0F) * 0.5F,
            this.ringing
         )
         : StressReaction.Signs.NONE;
   }

   public void clear() {
      this.arousal = this.ringing = this.ringingStep = 0.0F;
      this.cooldown = this.episodes = 0;
   }

   public void save(Map<String, Number> out) {
      out.put("stressArousal", this.arousal);
      out.put("stressRinging", this.ringing);
      out.put("stressRingingStep", this.ringingStep);
      out.put("stressRingingCooldown", this.cooldown);
      out.put("stressEpisodes", this.episodes);
   }

   public void load(Map<String, Number> data) {
      this.clear();
      this.arousal = number(data, "stressArousal", 1.0F);
      this.ringing = number(data, "stressRinging", 1.0F);
      this.ringingStep = this.ringing > 0.0F ? number(data, "stressRingingStep", 1.0F) : 0.0F;
      if (this.ringing > 0.0F && this.ringingStep <= 0.0F) {
         this.ringingStep = this.ringing / 10.0F;
      }

      this.cooldown = (int)number(data, "stressRingingCooldown", 86400.0F);
      this.episodes = (int)number(data, "stressEpisodes", 65535.0F);
   }

   private static float number(Map<String, Number> data, String key, float max) {
      Number value = data.get(key);
      double result = value == null ? 0.0 : value.doubleValue();
      return Double.isFinite(result) ? (float)Math.max(0.0, Math.min((double)max, result)) : 0.0F;
   }

   public interface Senses {
      boolean aware();

      boolean ringing();
   }

   public record Signs(float arousal, float heartbeat, float tunnel, float tremor, float muffle, float ringing) {
      public static final StressReaction.Signs NONE = new StressReaction.Signs(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

      public boolean present() {
         return this.arousal >= 0.05F || this.ringing > 0.0F;
      }
   }
}
