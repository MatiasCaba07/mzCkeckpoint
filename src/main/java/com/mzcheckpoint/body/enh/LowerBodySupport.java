/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class LowerBodySupport {
   private LowerBodySupport() {
   }

   public static int mask(MedicalState state) {
      return (state.fractures[2] == 1 ? 1 : 0) | (state.fractures[6] == 1 ? 2 : 0) | (state.fractures[3] == 1 ? 4 : 0) | (state.fractures[7] == 1 ? 8 : 0);
   }

   public static LowerBodySupport.Kind classify(int mask) {
      boolean leftLeg = (mask & 1) != 0;
      boolean rightLeg = (mask & 2) != 0;
      boolean leftFoot = (mask & 4) != 0;
      boolean rightFoot = (mask & 8) != 0;
      if (!leftLeg && !leftFoot || !rightLeg && !rightFoot) {
         if (!leftLeg && !rightLeg) {
            return !leftFoot && !rightFoot ? LowerBodySupport.Kind.NORMAL : LowerBodySupport.Kind.LIMP;
         } else {
            return LowerBodySupport.Kind.UNSTABLE;
         }
      } else {
         return LowerBodySupport.Kind.CRAWL;
      }
   }

   public static LowerBodySupport.Kind classify(MedicalState state) {
      return classify(mask(state));
   }

   public static double maximumWalkingFraction(int mask) {
      return switch (classify(mask)) {
         case NORMAL -> 1.0;
         case LIMP -> 0.4;
         case UNSTABLE -> 0.32;
         case CRAWL -> 0.25;
      };
   }

   public static enum Kind {
      NORMAL,
      LIMP,
      UNSTABLE,
      CRAWL;
   }
}
