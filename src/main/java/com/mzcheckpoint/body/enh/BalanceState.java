/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class BalanceState {
   private double walked;
   private int movingTicks;
   private int restTicks;
   private int downTicks;
   private boolean down;

   public boolean down() {
      return this.down;
   }

   public void clear() {
      this.walked = 0.0;
      this.movingTicks = this.restTicks = this.downTicks = 0;
      this.down = false;
   }

   public boolean tick(int support, double horizontalDistance, boolean grounded, boolean enabled) {
      if (enabled && LowerBodySupport.classify(support) == LowerBodySupport.Kind.UNSTABLE) {
         double distance = Double.isFinite(horizontalDistance) ? Math.max(0.0, Math.min(0.5, horizontalDistance)) : 0.0;
         boolean moving = distance > 0.002;
         if (this.down) {
            this.downTicks++;
            this.restTicks = moving ? 0 : this.restTicks + 1;
            if (grounded && this.downTicks >= 20 && this.restTicks >= 12) {
               this.clear();
            }
         } else if (grounded && moving) {
            this.restTicks = 0;
            this.walked += distance;
            this.movingTicks++;
            if (this.walked >= 0.35 || this.movingTicks >= 12) {
               this.down = true;
               this.downTicks = this.restTicks = 0;
            }
         } else if (++this.restTicks >= 8) {
            this.walked = 0.0;
            this.movingTicks = 0;
         }

         return this.down;
      } else {
         this.clear();
         return false;
      }
   }
}
