/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderBladeClips {
   private static boolean registered;

   private SurrenderBladeClips() {
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         SurrenderClips.register(new SurrenderBladeSeppuku());
         SurrenderClips.register(new SurrenderBladeThroat(false));
         SurrenderClips.register(new SurrenderBladeThroat(true));
         SurrenderClips.register(new SurrenderBladeImpale());
         SurrenderClips.register(new SurrenderBladeSpade());
         SurrenderClips.register(new SurrenderBladeSupine());
         SurrenderClips.register(new SurrenderBladeFallSword());

         for (SurrenderBladeStrike.Profile profile : new SurrenderBladeStrike.Profile[]{
            SurrenderBladeStrike.AXE, SurrenderBladeStrike.PICKAXE, SurrenderBladeStrike.MACE, SurrenderBladeStrike.CLUB, SurrenderBladeStrike.HOE
         }) {
            SurrenderClips.register(new SurrenderBladeStrike(profile));
         }
      }
   }
}
