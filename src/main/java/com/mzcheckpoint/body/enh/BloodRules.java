/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class BloodRules {
   public static final float SAMPLE = 8.0F;
   public static final float BAG = 20.0F;
   public static final float SYRINGE = 5.0F;
   public static final float MINIMUM_DONOR_BLOOD = 90.0F;
   public static final int PLAYER_COOLDOWN = 12000;
   public static final int VILLAGER_COOLDOWN = 24000;
   public static final int COLLECTION_TICKS = 60;
   public static final int TRANSFUSION_TICKS = 200;

   private BloodRules() {
   }

   public static boolean canDonate(float blood) {
      return Float.isFinite(blood) && blood >= 90.0F && blood <= 100.0F;
   }

   public static float afterDonation(float blood) {
      return Math.max(0.0F, blood - 8.0F);
   }

   public static boolean canTransfuse(float blood) {
      return Float.isFinite(blood) && blood >= 0.0F && blood < 100.0F;
   }

   public static float afterTransfusion(float blood) {
      return Math.min(100.0F, Math.max(0.0F, blood) + 20.0F);
   }

   public static float afterSyringe(float blood) {
      return Math.min(100.0F, Math.max(0.0F, blood) + 5.0F);
   }

   public static long remaining(long now, long next, int maximum) {
      return Math.min((long)maximum, Math.max(0L, next - now));
   }
}
