/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class MedicalTickCadence {
   private int phase;
   private boolean refreshPending = true;

   public boolean advance() {
      if (++this.phase < 20) {
         return false;
      } else {
         this.phase = 0;
         return true;
      }
   }

   public boolean takeInitialRefresh() {
      boolean pending = this.refreshPending;
      this.refreshPending = false;
      return pending;
   }

   public void requestRefresh() {
      this.refreshPending = true;
   }

   public int phase() {
      return this.phase;
   }

   public void load(int savedPhase) {
      this.phase = Math.max(0, Math.min(19, savedPhase));
      this.requestRefresh();
   }
}
