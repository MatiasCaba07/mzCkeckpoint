/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;
import java.util.random.RandomGenerator;

public final class ConcussionCourse {
   public static final int SETTLED = 86400;
   private float load;
   private float tinnitus;
   private float tinnitusStep;
   private float tinnitusPeak;
   private int age = 86400;
   private int emesis;
   private int hits;

   public float load() {
      return this.load;
   }

   public int age() {
      return this.age;
   }

   public float tinnitus() {
      return this.tinnitus;
   }

   public float loudness() {
      return NeuroSenses.fading(this.tinnitus, this.tinnitusPeak);
   }

   public int emesis() {
      return this.emesis;
   }

   public int hits() {
      return this.hits;
   }

   public float contact(float dose) {
      float before = this.load;
      this.load = ConcussionRules.addLoad(this.load, dose);
      return before;
   }

   public void onset(float severity, float combined, int baseRecoverySeconds, RandomGenerator random) {
      this.age = 0;
      this.hits = this.hits + 1 & 65535;
      if (ConcussionSymptoms.rings(severity, random)) {
         float ring = ConcussionSymptoms.tinnitusOnset(severity);
         float heard = Math.max(this.loudness(), ring);
         int seconds = ConcussionSymptoms.tinnitusSeconds(severity, baseRecoverySeconds);
         float remaining = this.tinnitusStep > 0.0F ? this.tinnitus / this.tinnitusStep : 0.0F;
         if (ring > this.tinnitus || seconds > remaining) {
            this.tinnitus = Math.max(this.tinnitus, ring);
            this.tinnitusStep = this.tinnitus / Math.max((float)seconds, remaining);
            this.tinnitusPeak = NeuroSenses.peak(this.tinnitus, heard);
         }
      }

      this.emesis = Math.max(this.emesis, ConcussionSymptoms.emesisEpisodes(combined, random));
   }

   public void tickSecond(int loadHalfLifeSeconds, int baseRecoverySeconds) {
      this.load = ConcussionRules.decayLoad(this.load, loadHalfLifeSeconds);
      if (this.age < 86400) {
         this.age++;
      }

      this.tinnitus = Math.max(0.0F, this.tinnitus - this.tinnitusStep);
      if (this.tinnitus < 1.0E-4F) {
         this.tinnitus = this.tinnitusStep = this.tinnitusPeak = 0.0F;
      }

      if (this.emesis > 0 && this.age > ConcussionSymptoms.emesisWindow(baseRecoverySeconds)) {
         this.emesis = 0;
      }
   }

   public void vomited() {
      if (this.emesis > 0) {
         this.emesis--;
      }
   }

   public void clear() {
      this.load = this.tinnitus = this.tinnitusStep = this.tinnitusPeak = 0.0F;
      this.age = 86400;
      this.emesis = this.hits = 0;
   }

   public void save(Map<String, Number> out) {
      out.put("headLoad", this.load);
      out.put("concussionAge", this.age);
      out.put("tinnitus", this.tinnitus);
      out.put("tinnitusStep", this.tinnitusStep);
      out.put("tinnitusPeak", this.tinnitusPeak);
      out.put("concussionEmesis", this.emesis);
      out.put("concussionHits", this.hits);
   }

   public void load(Map<String, Number> data) {
      this.clear();
      this.load = number(data, "headLoad", 4.0F);
      this.age = data.containsKey("concussionAge") ? (int)number(data, "concussionAge", 86400.0F) : 86400;
      this.tinnitus = number(data, "tinnitus", 1.0F);
      this.tinnitusStep = number(data, "tinnitusStep", 1.0F);
      if (this.tinnitus == 0.0F) {
         this.tinnitusStep = 0.0F;
      } else if (this.tinnitusStep == 0.0F) {
         this.tinnitusStep = this.tinnitus / 30.0F;
      }

      this.tinnitusPeak = this.tinnitus == 0.0F ? 0.0F : NeuroSenses.loadedPeak(this.tinnitus, data.get("tinnitusPeak"));
      this.emesis = (int)number(data, "concussionEmesis", 2.0F);
      this.hits = (int)number(data, "concussionHits", 65535.0F);
   }

   private static float number(Map<String, Number> data, String key, float max) {
      Number value = data.get(key);
      double result = value == null ? 0.0 : value.doubleValue();
      return Double.isFinite(result) ? (float)Math.max(0.0, Math.min((double)max, result)) : 0.0F;
   }
}
