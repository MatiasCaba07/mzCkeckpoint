/*
 * Adaptado de First Aid Enhanced 2.0.0 (sadcat), basado en FirstAid (Ichttt, 2017-2024). Licencia GPL-3.0-only.
 * Código decompilado y limpiado; sin dependencias de Minecraft. Ver LICENSE_FIRSTAID_ENHANCED.md.
 */
package com.mzcheckpoint.body.enh;

public final class NauseaRules {
   public static final float MILD = 0.12F;
   public static final float MODERATE = 0.4F;
   public static final float SEVERE = 0.75F;
   public static final float VOMIT_FLOOR = 0.25F;
   public static final int PRODROME_TICKS = 160;
   public static final int RELIEF_TICKS = 200;
   public static final float MAX_YAW = 1.6F;
   public static final float MAX_PITCH = 1.2F;
   public static final float MAX_DROOP = 1.0F;
   public static final float MAX_LAG = 0.07F;

   private NauseaRules() {
   }

   public static float gastric(float nausea) {
      float n = unit(nausea);
      return n <= 0.01F ? 0.0F : 0.12F + 0.88F * n;
   }

   public static float alcohol(int level) {
      return level >= 6 ? 1.0F : (level == 5 ? 0.7F : (level == 4 ? 0.35F : 0.0F));
   }

   public static float bleeding(float internal) {
      float value = finite(internal);
      return value <= 0.1F ? 0.0F : 0.25F + 0.75F * ramp(value, 0.1F, 0.65F);
   }

   public static float concussion(float nausea) {
      float n = unit(nausea);
      return n < 0.15F ? 0.0F : 0.8F * n;
   }

   public static float circulation(float circulation, float threshold) {
      float c = Float.isFinite(circulation) ? circulation : 100.0F;
      float t = Float.isFinite(threshold) ? threshold : 0.0F;
      return c >= t ? 0.0F : 0.2F + 0.8F * ramp(t - c, 0.0F, 25.0F);
   }

   public static float pain(float pain) {
      float p = finite(pain);
      return p < 75.0F ? 0.0F : 0.2F + 0.45F * ramp(p, 75.0F, 100.0F);
   }

   public static float external(int amplifier) {
      return amplifier <= 0 ? 0.3F : (amplifier == 1 ? 0.6F : 0.9F);
   }

   public static float medical(NauseaRules.Sources s) {
      return s == null
         ? 0.0F
         : combine(
            gastric(s.gastric()),
            alcohol(s.alcoholLevel()),
            bleeding(s.internalBleeding()),
            concussion(s.concussion()),
            circulation(s.circulation(), s.circulationThreshold()),
            pain(s.pain())
         );
   }

   public static float combine(float... values) {
      float strongest = 0.0F;
      float sum = 0.0F;

      for (float value : values) {
         float v = unit(value);
         sum += v;
         strongest = Math.max(strongest, v);
      }

      float others = Math.min(1.0F, sum - strongest);
      return unit(strongest + (1.0F - strongest) * 0.5F * others);
   }

   public static int degree(float intensity) {
      float i = unit(intensity);
      return i >= 0.75F ? 3 : (i >= 0.4F ? 2 : (i >= 0.12F ? 1 : 0));
   }

   public static float level(int degree) {
      return degree >= 3 ? 1.0F : (degree == 2 ? 0.65F : (degree == 1 ? 0.35F : 0.0F));
   }

   public static float prodrome(int demand, int cooldownTicks, boolean episode) {
      if (episode) {
         return 1.0F;
      } else {
         return demand <= 0 ? 0.0F : ramp(160 - Math.max(0, cooldownTicks), 0.0F, 160.0F);
      }
   }

   public static float relief(int ticksSinceEpisode) {
      return ticksSinceEpisode >= 0 && ticksSinceEpisode < 200 ? 0.5F * (1.0F - ticksSinceEpisode / 200.0F) : 0.0F;
   }

   public static float wavePeriod(float prodrome) {
      return 9.5F - 5.5F * unit(prodrome);
   }

   public static float wave(float phase) {
      double x = phase - Math.floor(phase);
      float rise = (float)(0.5 - 0.5 * Math.cos((Math.PI * 2) * x));
      return rise * rise;
   }

   public static float surge(float level, float prodrome, float episode, float wave, float relief) {
      float l = unit(level);
      float p = unit(prodrome);
      float w = unit(wave);
      float s = l * (0.45F + 0.55F * w) + p * l * (0.25F + 0.35F * w) + unit(episode) * 0.35F;
      return unit(s * (1.0F - unit(relief)));
   }

   public static NauseaRules.Visual visual(
      float level, float prodrome, float episode, float wave, float relief, float seconds, float motion, float neurological
   ) {
      float l = unit(level);
      if (l <= 0.0F) {
         return NauseaRules.Visual.NONE;
      } else {
         float surge = surge(l, prodrome, episode, wave, relief);
         float p = unit(prodrome);
         float veil = unit(0.6F * surge);
         float pallor = unit(l * (0.1F + 0.2F * unit(wave)) + 0.15F * p * l);
         float t = Float.isFinite(seconds) ? seconds : 0.0F;
         float scale = unit(motion) * (1.0F - 0.6F * unit(neurological));
         float drift = (float)(0.62 * Math.sin(0.4461061568097506 * t) + 0.38 * Math.sin(0.8607963870836034 * t + 1.9));
         float bob = (float)Math.sin(0.33300882128051806 * t + 0.7);
         float yaw = clamp(1.6F * l * (0.6F + 0.4F * surge) * drift * scale, 1.6F);
         float pitch = clamp(1.2F * l * (0.6F + 0.4F * surge) * bob * scale, 1.2F)
            + 1.0F * l * Math.max(p * (0.4F + 0.6F * unit(wave)), 0.6F * unit(episode)) * scale;
         float lag = l >= level(2) ? 0.07F * unit(motion) * (0.35F + 0.65F * surge) * l : 0.0F;
         return new NauseaRules.Visual(veil, pallor, yaw, pitch, lag);
      }
   }

   public static float smoothLevel(float current, float target) {
      return target > current ? Math.min(target, current + 0.033333335F) : Math.max(target, current - 0.016666668F);
   }

   public static float smoothProdrome(float current, float target) {
      float value = current + (unit(target) - current) * 0.08F;
      return target <= 0.0F && value < 0.002F ? 0.0F : value;
   }

   public static float smoothEpisode(float current, boolean active) {
      float value = current + ((active ? 1 : 0) - current) * (active ? 0.1F : 0.06F);
      return !active && value < 0.002F ? 0.0F : value;
   }

   public static float swallowChance(float level, float prodrome) {
      return unit(0.3F * unit(level) + 0.55F * unit(prodrome));
   }

   public static int swallowCooldownTicks(float prodrome) {
      return Math.round(120.0F - 70.0F * unit(prodrome));
   }

   static float ramp(float value, float from, float to) {
      return !Float.isFinite(value) ? 0.0F : Math.max(0.0F, Math.min(1.0F, (value - from) / (to - from)));
   }

   public static float unit(float value) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, value)) : 0.0F;
   }

   private static float finite(float value) {
      return Float.isFinite(value) ? Math.max(0.0F, value) : 0.0F;
   }

   private static float clamp(float value, float limit) {
      return Float.isFinite(value) ? Math.max(-limit, Math.min(limit, value)) : 0.0F;
   }

   public record Sources(float gastric, int alcoholLevel, float internalBleeding, float concussion, float circulation, float circulationThreshold, float pain) {
      public static final NauseaRules.Sources NONE = new NauseaRules.Sources(0.0F, 0, 0.0F, 0.0F, 100.0F, 0.0F, 0.0F);
   }

   public record Visual(float veil, float pallor, float yaw, float pitch, float lag) {
      public static final NauseaRules.Visual NONE = new NauseaRules.Visual(0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
   }
}
