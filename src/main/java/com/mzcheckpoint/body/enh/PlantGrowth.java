/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class PlantGrowth {
   public float progress;
   public boolean regrowth;

   public int stage(float activeTicks, int initialTicks, int regrowthTicks, float multiplier) {
      this.progress = Math.max(0.0F, Math.min(2400000.0F, this.progress + activeTicks * Math.max(1.0F, multiplier)));
      if (this.regrowth) {
         return this.progress >= regrowthTicks ? 3 : 2;
      } else {
         return Math.min(3, (int)(this.progress * 3.0F / Math.max(1, initialTicks)));
      }
   }

   public void harvestSilk() {
      this.progress = 0.0F;
      this.regrowth = true;
   }
}
