/*
 * Adaptado de First Aid Enhanced 2.0.0 (sadcat), basado en FirstAid (Ichttt, 2017-2024). Licencia GPL-3.0-only.
 * Código decompilado y limpiado; sin dependencias de Minecraft. Ver LICENSE_FIRSTAID_ENHANCED.md.
 */
package com.mzcheckpoint.body.enh;

import java.util.Map;

public final class NauseaState {
   public static final int MAX_EXTERNAL_TICKS = 72000;
   private float medical;
   private float external;
   private float intensity;
   private float prodrome;
   private int externalTicks;
   private boolean conscious = true;

   public float medical() {
      return this.medical;
   }

   public float external() {
      return this.externalTicks > 0 ? this.external : 0.0F;
   }

   public int externalTicks() {
      return this.externalTicks;
   }

   public float intensity() {
      return this.intensity;
   }

   public float prodrome() {
      return this.conscious ? this.prodrome : 0.0F;
   }

   public boolean conscious() {
      return this.conscious;
   }

   public int degree() {
      return this.conscious ? NauseaRules.degree(this.intensity) : 0;
   }

   public boolean externalOnly() {
      return this.externalTicks > 0 && NauseaRules.degree(this.medical) < NauseaRules.degree(this.external);
   }

   public void medical(float value) {
      this.medical = NauseaRules.unit(value);
   }

   public void addExternal(float level, int ticks) {
      float value = NauseaRules.unit(level);
      if (!(value <= 0.0F) && ticks > 0) {
         if (this.externalTicks <= 0) {
            this.external = 0.0F;
         }

         this.external = Math.max(this.external, value);
         this.externalTicks = Math.max(this.externalTicks, Math.min(72000, ticks));
      }
   }

   public void clearExternal() {
      this.external = 0.0F;
      this.externalTicks = 0;
   }

   public void tick(int vomitDemand, int cooldownTicks, boolean episode, boolean conscious) {
      this.tickExternal();
      this.update(vomitDemand, cooldownTicks, episode, conscious);
   }

   public void tickExternal() {
      if (this.externalTicks > 0 && --this.externalTicks == 0) {
         this.external = 0.0F;
      }
   }

   public void update(int vomitDemand, int cooldownTicks, boolean episode, boolean conscious) {
      this.conscious = conscious;
      float value = NauseaRules.combine(this.medical, this.external());
      if (vomitDemand > 0) {
         value = Math.max(value, 0.25F);
      }

      this.intensity = value;
      this.prodrome = NauseaRules.prodrome(vomitDemand, cooldownTicks, episode);
   }

   public void clearMedical() {
      this.medical = 0.0F;
      this.prodrome = 0.0F;
      this.intensity = this.external();
   }

   public void clear() {
      this.medical = this.external = this.intensity = this.prodrome = 0.0F;
      this.externalTicks = 0;
      this.conscious = true;
   }

   public void save(Map<String, Number> out) {
      out.put("nauseaMedical", this.medical);
      out.put("nauseaExternal", this.external);
      out.put("nauseaExternalTicks", this.externalTicks);
      out.put("nauseaIntensity", this.intensity);
      out.put("nauseaProdrome", this.prodrome);
      out.put("nauseaConscious", this.conscious ? 1 : 0);
   }

   public void load(Map<String, Number> data) {
      this.clear();
      this.medical = number(data, "nauseaMedical");
      this.external = number(data, "nauseaExternal");
      Number ticks = data.get("nauseaExternalTicks");
      double t = ticks == null ? 0.0 : ticks.doubleValue();
      this.externalTicks = Double.isFinite(t) ? (int)Math.max(0.0, Math.min(72000.0, t)) : 0;
      if (this.externalTicks == 0) {
         this.external = 0.0F;
      }

      this.intensity = number(data, "nauseaIntensity");
      this.prodrome = number(data, "nauseaProdrome");
      Number awake = data.get("nauseaConscious");
      this.conscious = awake == null || awake.doubleValue() > 0.0;
   }

   private static float number(Map<String, Number> data, String key) {
      Number value = data.get(key);
      return value == null ? 0.0F : NauseaRules.unit(value.floatValue());
   }
}
