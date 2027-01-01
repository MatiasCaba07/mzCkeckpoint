/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderMicro {
   private SurrenderMicro() {
   }

   static double hash(long seed, long index) {
      long x = seed * -7046029254386353131L + index * -4417276706812531889L;
      x ^= x >>> 31;
      x *= -4658895280553007687L;
      x ^= x >>> 29;
      return (x >>> 11) * 1.110223E-16F;
   }

   static double step(double x) {
      double u = Math.max(0.0, Math.min(1.0, x));
      return u * u * (3.0 - 2.0 * u);
   }

   public static double[] gaze(SurrenderSetup setup, double t) {
      if (!(t > 0.0)) {
         return new double[]{0.0, 0.0};
      } else {
         long seed = setup.seed() ^ 23063L;
         double period = 34.0 + 30.0 * hash(seed, 0L);
         long k = (long)Math.floor(t / period);
         double local = t - k * period;
         double[] from = target(seed, k - 1L);
         double[] to = target(seed, k);
         double w = step(local / 2.2);
         double fade = step(t / 12.0);
         return new double[]{(from[0] + (to[0] - from[0]) * w) * fade, (from[1] + (to[1] - from[1]) * w) * fade};
      }
   }

   static double[] target(long seed, long k) {
      return k < 0L ? new double[]{0.0, 0.0} : new double[]{(hash(seed, 2L * k + 7L) - 0.5) * 0.11, (hash(seed, 2L * k + 8L) - 0.5) * 0.05};
   }

   public static double swallow(SurrenderSetup setup, double t) {
      if (!(t > 0.0)) {
         return 0.0;
      } else {
         long seed = setup.seed() ^ 23313L;
         double period = 110.0 + 60.0 * hash(seed, 0L);
         double offset = 30.0 + 50.0 * hash(seed, 1L);
         double local = (t - offset) % period;
         if (!(t < offset) && !(local > 9.0)) {
            double down = step(local / 3.0);
            double up = step((local - 3.5) / 5.5);
            return 0.045 * (down - up);
         } else {
            return 0.0;
         }
      }
   }

   public static double tremor(SurrenderSetup setup, double t, double amount) {
      return amount <= 0.0 ? 0.0 : SurrenderCurves.noise(setup.seed() ^ 2019L, t, 1.6) * 0.03 * Math.min(1.0, amount);
   }
}
