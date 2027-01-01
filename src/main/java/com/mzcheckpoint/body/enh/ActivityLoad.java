/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class ActivityLoad {
   private static final float MOVEMENT_THRESHOLD = 0.1F;
   private float impulse;
   private boolean jumped;
   private long jumpTick;

   public void swing(boolean tool) {
      this.impulse = Math.min(1.0F, this.impulse + (tool ? 0.35F : 0.25F));
   }

   public boolean jump(long tick) {
      if (this.jumped && this.jumpTick == tick) {
         return false;
      } else {
         this.jumped = true;
         this.jumpTick = tick;
         this.impulse = Math.min(1.0F, this.impulse + 0.4F);
         return true;
      }
   }

   public float take(boolean eligible, boolean sprinting, boolean swimming, boolean crawling, float distance) {
      float movement = bounded(distance, 2.0F);
      boolean moving = movement > 0.1F;
      float sustained = sprinting && moving
         ? 0.65F + 0.35F * Math.min(1.0F, movement)
         : (swimming ? 0.5F : (crawling && moving ? 0.55F : (moving ? 0.15F : 0.0F)));
      float effort = Math.min(1.0F, sustained + this.impulse);
      this.impulse = 0.0F;
      return eligible ? effort : 0.0F;
   }

   private static float bounded(float value, float max) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(max, value)) : 0.0F;
   }

   public void clear() {
      this.impulse = 0.0F;
      this.jumped = false;
      this.jumpTick = 0L;
   }
}
