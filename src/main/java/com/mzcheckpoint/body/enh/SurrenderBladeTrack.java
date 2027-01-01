/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Arrays;

public final class SurrenderBladeTrack {
   public static final int AUTO = 0;
   public static final int FLAT = 1;
   public static final int IMPACT = 2;
   public static final int STEP = 3;
   private double[] times = new double[8];
   private double[] values = new double[8];
   private volatile double[] in;
   private volatile double[] out;
   private int[] modes = new int[8];
   private int size;

   public SurrenderBladeTrack key(double time, double value, int mode) {
      if (Double.isFinite(time) && Double.isFinite(value)) {
         this.in = this.out = null;
         int at = this.size;

         while (at > 0 && this.times[at - 1] > time) {
            at--;
         }

         if (at > 0 && Math.abs(this.times[at - 1] - time) < 1.0E-9) {
            this.values[at - 1] = value;
            this.modes[at - 1] = mode;
            return this;
         } else {
            if (this.size == this.times.length) {
               this.times = Arrays.copyOf(this.times, this.size * 2);
               this.values = Arrays.copyOf(this.values, this.size * 2);
               this.modes = Arrays.copyOf(this.modes, this.size * 2);
            }

            System.arraycopy(this.times, at, this.times, at + 1, this.size - at);
            System.arraycopy(this.values, at, this.values, at + 1, this.size - at);
            System.arraycopy(this.modes, at, this.modes, at + 1, this.size - at);
            this.times[at] = time;
            this.values[at] = value;
            this.modes[at] = mode;
            this.size++;
            return this;
         }
      } else {
         throw new IllegalArgumentException("Finite key required");
      }
   }

   public int size() {
      return this.size;
   }

   public double time(int index) {
      return this.times[index];
   }

   public int mode(int index) {
      return this.modes[index];
   }

   public double last() {
      return this.size == 0 ? 0.0 : this.values[this.size - 1];
   }

   public double lastTime() {
      return this.size == 0 ? 0.0 : this.times[this.size - 1];
   }

   public double valueBefore(double time) {
      double result = this.size == 0 ? 0.0 : this.values[0];

      for (int i = 0; i < this.size && this.times[i] <= time + 1.0E-9; i++) {
         result = this.values[i];
      }

      return result;
   }

   synchronized void prepare() {
      if (this.in == null) {
         double[] in = new double[this.size];
         double[] out = new double[this.size];

         for (int i = 0; i < this.size; i++) {
            double before = i > 0 ? this.slope(i - 1) : 0.0;
            double after = i < this.size - 1 ? this.slope(i) : 0.0;
            double t = 0.0;
            if (i > 0 && i < this.size - 1 && this.modes[i] == 0 && before * after > 0.0) {
               t = 2.0 / (1.0 / before + 1.0 / after);
            }

            in[i] = t;
            out[i] = t;
            if (this.modes[i] == 1 || this.modes[i] == 3) {
               in[i] = 0.0;
               out[i] = 0.0;
            }

            if (this.modes[i] == 2) {
               in[i] = i > 0 ? before * 1.6 : 0.0;
               out[i] = 0.0;
            }
         }

         for (int i = 0; i < this.size - 1; i++) {
            double secant = this.slope(i);
            if (secant == 0.0) {
               out[i] = 0.0;
               in[i + 1] = this.modes[i + 1] == 2 ? 0.0 : in[i + 1];
            } else {
               double a = out[i] / secant;
               double b = in[i + 1] / secant;
               if (a < 0.0) {
                  out[i] = 0.0;
               }

               if (b < 0.0) {
                  in[i + 1] = 0.0;
               }

               double sum = Math.max(0.0, a) + Math.max(0.0, b);
               if (sum > 3.0) {
                  double k = 3.0 / sum;
                  if (this.modes[i + 1] != 2) {
                     in[i + 1] = in[i + 1] * k;
                  }

                  out[i] *= k;
               }
            }
         }

         this.out = out;
         this.in = in;
      }
   }

   private double slope(int i) {
      double span = this.times[i + 1] - this.times[i];
      return span <= 1.0E-9 ? 0.0 : (this.values[i + 1] - this.values[i]) / span;
   }

   public double at(double time) {
      if (this.size == 0) {
         return 0.0;
      } else if (this.size != 1 && !(time <= this.times[0])) {
         if (time >= this.times[this.size - 1]) {
            return this.values[this.size - 1];
         } else {
            this.prepare();
            int lo = 0;
            int hi = this.size - 1;

            while (hi - lo > 1) {
               int mid = lo + hi >>> 1;
               if (this.times[mid] <= time) {
                  lo = mid;
               } else {
                  hi = mid;
               }
            }

            if (this.modes[hi] == 3) {
               return this.values[lo];
            } else {
               double span = this.times[hi] - this.times[lo];
               if (span <= 1.0E-9) {
                  return this.values[hi];
               } else {
                  double u = (time - this.times[lo]) / span;
                  double u2 = u * u;
                  double u3 = u2 * u;
                  return (2.0 * u3 - 3.0 * u2 + 1.0) * this.values[lo]
                     + (u3 - 2.0 * u2 + u) * this.out[lo] * span
                     + (-2.0 * u3 + 3.0 * u2) * this.values[hi]
                     + (u3 - u2) * this.in[hi] * span;
               }
            }
         }
      } else {
         return this.values[0];
      }
   }
}
