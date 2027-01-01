/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh.content.treatment;

import java.util.Objects;

public record TreatmentResult(boolean applied, String refusalKey) {
   public TreatmentResult(boolean applied, String refusalKey) {
      Objects.requireNonNull(refusalKey);
      if (applied != refusalKey.isEmpty()) {
         throw new IllegalArgumentException("Successful results have no refusal; rejected results require a translation key");
      } else {
         this.applied = applied;
         this.refusalKey = refusalKey;
      }
   }

   public static TreatmentResult success() {
      return new TreatmentResult(true, "");
   }

   public static TreatmentResult refused(String key) {
      return new TreatmentResult(false, key);
   }
}
