/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class RepeatedImpactState {
   private int hits;
   private int remaining;

   public int hits() {
      return this.hits;
   }

   public int remaining() {
      return this.remaining;
   }

   public float multiplier(float perHit, float maximum) {
      return 1.0F + Math.min(Math.max(0.0F, maximum), this.hits * Math.max(0.0F, perHit));
   }

   public void hit(int recoveryDelay, int maximumHits) {
      this.hits = Math.min(Math.max(0, Math.min(100, maximumHits)), this.hits + 1);
      this.remaining = this.hits == 0 ? 0 : Math.max(1, recoveryDelay);
   }

   public void tick(int interval) {
      if (this.hits > 0 && --this.remaining <= 0) {
         this.hits--;
         this.remaining = this.hits == 0 ? 0 : Math.max(1, interval);
      }
   }

   public void clear() {
      this.hits = this.remaining = 0;
   }

   public void load(int count, int timer) {
      this.hits = Math.max(0, Math.min(100, count));
      this.remaining = this.hits == 0 ? 0 : Math.max(1, Math.min(1728000, timer));
   }
}
