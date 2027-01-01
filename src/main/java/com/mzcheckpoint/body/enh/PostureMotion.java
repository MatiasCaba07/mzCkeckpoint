/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class PostureMotion {
   public static final int FALL_TICKS = 14;
   public static final int RISE_TICKS = 18;

   private PostureMotion() {
   }

   public static double progress(int started, int duration, int now, double partial) {
      return duration <= 0 ? 1.0 : Math.max(0.0, Math.min(1.0, (now - started + Math.max(0.0, Math.min(1.0, partial))) / duration));
   }

   public static double sample(double from, double to, int started, int duration, int now, double partial) {
      double t = progress(started, duration, now, partial);
      double eased = t * t * t * (10.0 + t * (-15.0 + 6.0 * t));
      return from + (to - from) * eased;
   }

   public static boolean active(int started, int duration, int now) {
      return duration > 0 && now - started < duration;
   }
}
