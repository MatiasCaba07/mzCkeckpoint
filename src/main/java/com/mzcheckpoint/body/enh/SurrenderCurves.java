/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderCurves {
   private SurrenderCurves() {
   }

   public static double clamp(double x) {
      return Double.isFinite(x) ? Math.max(0.0, Math.min(1.0, x)) : 0.0;
   }

   public static double smooth(double x) {
      double t = clamp(x);
      return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
   }

   public static double smoothstep(double x) {
      double t = clamp(x);
      return t * t * (3.0 - 2.0 * t);
   }

   public static double window(double t, double start, double end) {
      return end <= start ? (t >= end ? 1 : 0) : smooth((t - start) / (end - start));
   }

   public static double linear(double t, double start, double end) {
      return end <= start ? (t >= end ? 1 : 0) : clamp((t - start) / (end - start));
   }

   public static double pulse(double t, double start, double peak, double end) {
      if (!(t <= start) && !(t >= end)) {
         return t < peak ? smooth((t - start) / Math.max(1.0E-6, peak - start)) : 1.0 - smooth((t - peak) / Math.max(1.0E-6, end - peak));
      } else {
         return 0.0;
      }
   }

   public static double accelerate(double x, double power) {
      return Math.pow(clamp(x), power);
   }

   public static double decelerate(double x, double power) {
      return 1.0 - Math.pow(1.0 - clamp(x), power);
   }

   public static double spring(double t, double frequency, double damping) {
      return t <= 0.0 ? 0.0 : Math.exp(-damping * t) * Math.sin(frequency * t);
   }

   public static double settle(double t, double frequency, double damping) {
      return t <= 0.0 ? 1.0 : Math.exp(-damping * t) * Math.cos(frequency * t);
   }

   public static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   private static double hash(long seed, long index) {
      long z = seed ^ index * -7046029254386353131L;
      z = (z ^ z >>> 33) * -49064778989728563L;
      z = (z ^ z >>> 33) * -4265267296055464877L;
      z ^= z >>> 33;
      return (z >>> 11) * 1.110223E-16F * 2.0 - 1.0;
   }

   public static double noise(long seed, double t) {
      if (!Double.isFinite(t)) {
         return 0.0;
      } else {
         long i = (long)Math.floor(t);
         double f = t - i;
         double p0 = hash(seed, i - 1L);
         double p1 = hash(seed, i);
         double p2 = hash(seed, i + 1L);
         double p3 = hash(seed, i + 2L);
         return 0.5 * (2.0 * p1 + (-p0 + p2) * f + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * f * f + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * f * f * f);
      }
   }

   public static double noise(long seed, double t, double period) {
      return noise(seed, t / Math.max(1.0E-6, period));
   }

   public static final class Track {
      private final double[] times;
      private final double[] values;

      public Track(double... pairs) {
         if (pairs.length >= 2 && pairs.length % 2 == 0) {
            this.times = new double[pairs.length / 2];
            this.values = new double[pairs.length / 2];

            for (int i = 0; i < this.times.length; i++) {
               this.times[i] = pairs[i * 2];
               this.values[i] = pairs[i * 2 + 1];
               if (i > 0 && this.times[i] < this.times[i - 1]) {
                  throw new IllegalArgumentException("Times must not decrease");
               }
            }
         } else {
            throw new IllegalArgumentException("Time/value pairs required");
         }
      }

      public double at(double t) {
         int n = this.times.length;
         if (n == 1 || t <= this.times[0]) {
            return this.values[0];
         } else if (t >= this.times[n - 1]) {
            return this.values[n - 1];
         } else {
            int i = 0;

            while (i < n - 2 && t > this.times[i + 1]) {
               i++;
            }

            double span = this.times[i + 1] - this.times[i];
            if (span <= 0.0) {
               return this.values[i + 1];
            } else {
               double u = (t - this.times[i]) / span;
               double m0 = this.tangent(i) * span;
               double m1 = this.tangent(i + 1) * span;
               double u2 = u * u;
               double u3 = u2 * u;
               return (2.0 * u3 - 3.0 * u2 + 1.0) * this.values[i] + (u3 - 2.0 * u2 + u) * m0 + (-2.0 * u3 + 3.0 * u2) * this.values[i + 1] + (u3 - u2) * m1;
            }
         }
      }

      private double tangent(int i) {
         int n = this.times.length;
         if (i != 0 && i != n - 1) {
            double before = (this.values[i] - this.values[i - 1]) / Math.max(1.0E-9, this.times[i] - this.times[i - 1]);
            double after = (this.values[i + 1] - this.values[i]) / Math.max(1.0E-9, this.times[i + 1] - this.times[i]);
            return before * after <= 0.0 ? 0.0 : 2.0 / (1.0 / before + 1.0 / after);
         } else {
            return 0.0;
         }
      }

      public double end() {
         return this.times[this.times.length - 1];
      }
   }
}
