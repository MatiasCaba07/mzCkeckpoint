/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.List;

public interface SurrenderClip {
   String id();

   int duration(SurrenderSetup var1);

   int noReturn(SurrenderSetup var1);

   SurrenderPose sample(double var1, SurrenderSetup var3);

   List<SurrenderEvent> events(SurrenderSetup var1);

   default SurrenderPose rest(SurrenderSetup setup) {
      return SurrenderCollapse.rest(setup);
   }

   default int recoverTicks(double from, SurrenderSetup setup) {
      return SurrenderCollapse.recoverTicks(this, from, setup);
   }

   default SurrenderPose recover(double from, double elapsed, SurrenderSetup setup) {
      return SurrenderCollapse.recover(this, from, elapsed, setup);
   }

   default double fallStart(SurrenderSetup setup) {
      return Double.POSITIVE_INFINITY;
   }

   default int collapseTicks(double from, SurrenderSetup setup) {
      return 26;
   }

   default SurrenderPose collapse(double from, double elapsed, SurrenderSetup setup, boolean faceDown) {
      return SurrenderCollapse.fall(this, from, elapsed, setup, faceDown);
   }

   default int deathTicks(double from, SurrenderSetup setup) {
      return 20;
   }

   default SurrenderPose death(double from, double elapsed, SurrenderSetup setup) {
      return SurrenderCollapse.dead(this, from, elapsed, setup);
   }

   default double carryLimit(double from, SurrenderSetup setup) {
      return this.noReturn(setup);
   }

   default int deathTick(SurrenderSetup setup) {
      for (SurrenderEvent event : this.events(setup)) {
         if (event.type() == SurrenderEvent.Type.DEATH) {
            return event.tick();
         }
      }

      return -1;
   }
}
