/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public record InjuryOrigin(InjuryOrigin.Cause cause, boolean located, float x, float y, float z) {
   public static final InjuryOrigin UNKNOWN = unlocated(InjuryOrigin.Cause.UNKNOWN);

   public InjuryOrigin(InjuryOrigin.Cause cause, boolean located, float x, float y, float z) {
      if (cause == null) {
         cause = InjuryOrigin.Cause.UNKNOWN;
      }

      if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
         located = false;
      }

      x = located ? MedicalState.bounded(x, 1.0F) : 0.0F;
      y = located ? MedicalState.bounded(y, 1.0F) : 0.0F;
      z = located ? MedicalState.bounded(z, 1.0F) : 0.0F;
      this.cause = cause;
      this.located = located;
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public static InjuryOrigin unlocated(InjuryOrigin.Cause cause) {
      return new InjuryOrigin(cause, false, 0.0F, 0.0F, 0.0F);
   }

   public InjuryOrigin merge(InjuryOrigin other) {
      return unlocated(this.cause == other.cause ? this.cause : InjuryOrigin.Cause.MIXED);
   }

   public static enum Cause {
      UNKNOWN,
      BLUNT,
      CUT,
      PROJECTILE,
      BULLET,
      SHRAPNEL,
      FALL,
      THERMAL,
      CRUSH,
      MIXED,
      CHEMICAL;
   }
}
