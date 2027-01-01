/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class AnatomicalAbsorption {
   private AnatomicalAbsorption() {
   }

   public static float proposed(float[] damage, float[] shields) {
      if (!valid(damage, shields)) {
         return 0.0F;
      } else {
         double total = 0.0;

         for (int i = 0; i < damage.length; i++) {
            total += Math.min(damage[i], shields[i]);
         }

         return total <= Float.MAX_VALUE ? (float)total : 0.0F;
      }
   }

   public static float[] reduce(float[] damage, float[] shields, float requestedReduction) {
      float[] spent = new float[damage.length];
      if (valid(damage, shields) && Float.isFinite(requestedReduction) && !(requestedReduction < 0.0F)) {
         double natural = 0.0;

         for (int i = 0; i < damage.length; i++) {
            natural += Math.min(damage[i], shields[i]);
         }

         double total = 0.0;

         for (float share : damage) {
            total += share;
         }

         double reduction = Math.max(0.0, Math.min(total, (double)requestedReduction));

         for (int i = 0; i < damage.length; i++) {
            float shielded = Math.min(damage[i], shields[i]);
            double effective = reduction <= natural
               ? (natural > 0.0 ? shielded * (reduction / natural) : 0.0)
               : shielded + (total > natural ? (damage[i] - shielded) * (reduction - natural) / (total - natural) : 0.0);
            effective = Math.max(0.0, Math.min((double)damage[i], effective));
            spent[i] = (float)Math.min((double)shields[i], effective);
            damage[i] = (float)(damage[i] - effective);
         }

         return spent;
      } else {
         return spent;
      }
   }

   private static boolean valid(float[] damage, float[] shields) {
      if (damage.length != shields.length) {
         return false;
      } else {
         for (int i = 0; i < damage.length; i++) {
            if (!Float.isFinite(damage[i]) || damage[i] < 0.0F || !Float.isFinite(shields[i]) || shields[i] < 0.0F) {
               return false;
            }
         }

         return true;
      }
   }
}
