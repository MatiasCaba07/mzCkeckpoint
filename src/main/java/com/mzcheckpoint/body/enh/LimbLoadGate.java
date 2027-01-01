/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Arrays;

public final class LimbLoadGate {
   private final long[] last = new long[]{Long.MIN_VALUE, Long.MIN_VALUE};

   public boolean accept(boolean left, long tick, int interval) {
      int i = left ? 0 : 1;
      if (this.last[i] != Long.MIN_VALUE && tick >= this.last[i] && tick - this.last[i] < Math.max(5, interval)) {
         return false;
      } else {
         this.last[i] = tick;
         return true;
      }
   }

   public void clear() {
      Arrays.fill(this.last, Long.MIN_VALUE);
   }
}
