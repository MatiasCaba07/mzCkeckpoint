/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh.content.treatment;

import com.mzcheckpoint.body.enh.content.MedicalAction;
import com.mzcheckpoint.body.enh.BodyPart;
import com.mzcheckpoint.body.enh.MedicalSettings;
import com.mzcheckpoint.body.enh.MedicalState;

public final class TreatmentPolicy {
   private TreatmentPolicy() {
   }

   public static <C, S> String refusal(
      TreatmentDefinition<C, S> definition, C context, S source, BodyPart part, boolean unconscious, boolean blockedInjection, int sourceCount
   ) {
      String ongoing = ongoingRefusal(definition, part, unconscious, blockedInjection);
      if (!ongoing.isEmpty()) {
         return ongoing;
      } else {
         String supplies = supplyRefusal(definition, source, sourceCount);
         return !supplies.isEmpty() ? supplies : definition.refusal(context, source, part);
      }
   }

   public static <C, S> String supplyRefusal(TreatmentDefinition<C, S> definition, S source, int sourceCount) {
      if (definition == null) {
         return "firstaid.medical.item_changed";
      } else {
         int cost = definition.itemCost(source);
         if (cost >= 0 && (!inventoryFree(definition.selector()) || cost == 0)) {
            return sourceCount < cost ? "firstaid.medical.supply_empty" : "";
         } else {
            return "firstaid.medical.item_changed";
         }
      }
   }

   public static String ongoingRefusal(TreatmentDefinition<?, ?> definition, BodyPart part, boolean unconscious, boolean blockedInjection) {
      if (definition == null || part == null || !definition.parts().contains(part)) {
         return "firstaid.medical.unsuitable";
      } else if (definition.method() == ApplicationMethod.ORAL && unconscious) {
         return "firstaid.medical.oral_unavailable";
      } else {
         if (definition.method() == ApplicationMethod.INJECTION) {
            if (!part.injectionSite()) {
               return "firstaid.medical.unsuitable";
            }

            if (blockedInjection) {
               return "firstaid.medical.injection_tourniquet";
            }
         }

         return "";
      }
   }

   public static int duration(int ticks) {
      return Math.max(1, Math.min(1728000, ticks));
   }

   public static boolean canPrepare(MedicalState state, BodyPart part, float healthFraction, MedicalSettings settings) {
      int i = part.ordinal();
      return state.wounds.canControlBleeding(part)
         || state.wounds.at(part).stream().anyMatch(w -> w.canRinse())
         || state.fractures[i] == 2 && (state.recoveryCare[i] < 3 || state.severe[i] && !state.processed[i])
         || settings.burns && state.burns[i] >= 0.25F && !state.burnProcessed[i]
         || settings.directHealing
            && state.fractures[i] != 1
            && Float.isFinite(healthFraction)
            && healthFraction < settings.minimumHealth
            && !state.processed[i];
   }

   public static boolean canOperate(MedicalState state, BodyPart part, float healthFraction, MedicalSettings settings) {
      int i = part.ordinal();
      return state.wounds.canSuture(part, settings.woundInfections)
         || state.wounds.canControlBleeding(part)
         || state.internal[i] > 0.0F
         || state.fractures[i] == 2 && (state.recoveryCare[i] < 2 || state.severe[i] && !state.processed[i])
         || settings.burns && state.burns[i] >= 0.25F && !state.burnProcessed[i]
         || settings.directHealing && Float.isFinite(healthFraction) && healthFraction < settings.minimumHealth && !state.processed[i];
   }

   public static boolean infectionNeedsTreatment(MedicalState state, MedicalSettings settings) {
      if (settings.foodPoisoning.enabled && state.foodPoisoning.antibioticIndicated()) {
         return true;
      } else if (!settings.woundInfections) {
         return false;
      } else {
         for (float infection : state.infection) {
            if (infection > 0.0F) {
               return true;
            }
         }

         return state.wounds.all().stream().anyMatch(w -> w.infection > 0.0F);
      }
   }

   public static boolean inventoryFree(MedicalAction action) {
      return action == MedicalAction.REMOVE_TOURNIQUET || action == MedicalAction.REMOVE_DRESSING;
   }
}
