/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh.content.network;

public final class PartHealthBounds {
   public static final int MAX_HEALTH = 128;
   public static final int MAX_ABSORPTION = 32;

   private PartHealthBounds() {
   }

   public static boolean valid(int maximum, float absorption, float current) {
      return maximum >= 2
         && maximum <= 128
         && Float.isFinite(absorption)
         && absorption >= 0.0F
         && absorption <= 32.0F
         && Float.isFinite(current)
         && current >= 0.0F
         && current <= maximum;
   }

   public static float current(float value, int maximum) {
      return bounded(value, Math.max(2, Math.min(128, maximum)));
   }

   public static float bounded(float value, int maximum) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min((float)Math.max(0, maximum), value)) : 0.0F;
   }

   public static int hearts(float value) {
      return ((int)Math.ceil(bounded(value, 128)) + 1) / 2;
   }
}
