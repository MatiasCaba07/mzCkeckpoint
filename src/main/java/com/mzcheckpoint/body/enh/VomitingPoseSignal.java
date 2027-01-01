/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public record VomitingPoseSignal(long startTick, int durationTicks, double severity, double tremor, boolean bloody) {
   public static final VomitingPoseSignal NONE = new VomitingPoseSignal(0L, 0, 0.0, 0.0, false);
   public static final int MAX_DURATION = 1200;

   public VomitingPoseSignal(long startTick, int durationTicks, double severity, double tremor, boolean bloody) {
      startTick = Math.max(0L, startTick);
      durationTicks = Math.max(0, Math.min(1200, durationTicks));
      severity = unit(severity);
      tremor = unit(tremor);
      this.startTick = startTick;
      this.durationTicks = durationTicks;
      this.severity = severity;
      this.tremor = tremor;
      this.bloody = bloody;
   }

   private static double unit(double value) {
      return Double.isFinite(value) ? Math.max(0.0, Math.min(1.0, value)) : 0.0;
   }

   public boolean active(long tick, double partial) {
      double elapsed = this.elapsed(tick, partial);
      return this.severity > 0.0 && this.durationTicks > 0 && elapsed >= 0.0 && elapsed < this.durationTicks;
   }

   public double elapsed(long tick, double partial) {
      return (double)tick - this.startTick + unit(partial);
   }

   public String encode() {
      return this.severity == 0.0 && this.tremor == 0.0
         ? ""
         : "vp1;" + this.startTick + ";" + this.durationTicks + ";" + this.severity + ";" + this.tremor + ";" + (this.bloody ? 1 : 0);
   }

   public static VomitingPoseSignal decode(String text) {
      if (text != null && !text.isEmpty() && text.length() <= 160) {
         String[] fields = text.split(";", -1);
         if (fields.length == 6 && fields[0].equals("vp1")) {
            try {
               long start = Long.parseLong(fields[1]);
               int duration = Integer.parseInt(fields[2]);
               double severity = Double.parseDouble(fields[3]);
               double tremor = Double.parseDouble(fields[4]);
               return start >= 0L
                     && duration >= 0
                     && duration <= 1200
                     && validUnit(severity)
                     && validUnit(tremor)
                     && (fields[5].equals("0") || fields[5].equals("1"))
                  ? new VomitingPoseSignal(start, duration, severity, tremor, fields[5].equals("1"))
                  : NONE;
            } catch (IllegalArgumentException var9) {
               return NONE;
            }
         } else {
            return NONE;
         }
      } else {
         return NONE;
      }
   }

   private static boolean validUnit(double value) {
      return Double.isFinite(value) && value >= 0.0 && value <= 1.0;
   }
}
