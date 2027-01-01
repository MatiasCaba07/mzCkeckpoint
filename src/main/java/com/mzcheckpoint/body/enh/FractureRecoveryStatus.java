/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.List;

public final class FractureRecoveryStatus {
   private FractureRecoveryStatus() {
   }

   public static List<FractureRecoveryStatus.Blocker> blockers(MedicalState m, BodyPart part, float healthFraction, boolean wellFed, MedicalSettings s) {
      int i = part.ordinal();
      if (m.fractures[i] == 0) {
         return List.of();
      } else if (m.fractures[i] == 1) {
         return List.of(FractureRecoveryStatus.Blocker.SPLINT);
      } else {
         ArrayList<FractureRecoveryStatus.Blocker> result = new ArrayList<>();
         if (m.severe[i] && s.fullSevereTreatment) {
            if (!m.dressed[i]) {
               result.add(FractureRecoveryStatus.Blocker.BANDAGE);
            }

            if (!m.processed[i]) {
               result.add(FractureRecoveryStatus.Blocker.PROCESSING);
            }
         }

         if (m.severe[i] && m.internal[i] > 0.0F) {
            result.add(FractureRecoveryStatus.Blocker.INTERNAL);
         }

         if (healthFraction < s.minimumHealth) {
            result.add(FractureRecoveryStatus.Blocker.TISSUE);
         }

         if (m.tourniquet(part) > 0) {
            result.add(FractureRecoveryStatus.Blocker.TOURNIQUET);
         }

         if (Math.min(m.blood, m.circulation(s)) <= 25.0F) {
            result.add(FractureRecoveryStatus.Blocker.BLOOD);
         }

         if (s.woundInfections && m.infection[i] >= 0.65F) {
            result.add(FractureRecoveryStatus.Blocker.INFECTION);
         }

         if (!wellFed) {
            result.add(FractureRecoveryStatus.Blocker.FOOD);
         }

         if (!s.naturalHealing) {
            result.add(FractureRecoveryStatus.Blocker.DISABLED);
         }

         return List.copyOf(result);
      }
   }

   public static enum Blocker {
      SPLINT,
      BANDAGE,
      PROCESSING,
      INTERNAL,
      TISSUE,
      TOURNIQUET,
      BLOOD,
      INFECTION,
      FOOD,
      DISABLED;
   }
}
