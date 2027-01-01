/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh.content.treatment;

import com.mzcheckpoint.body.enh.content.MedicalAction;
import com.mzcheckpoint.body.enh.MedicalSettings;
import com.mzcheckpoint.body.enh.Wound;

public final class WoundCare {
   private WoundCare() {
   }

   public static boolean targeted(MedicalAction action) {
      if (action == null) {
         return false;
      } else {
         return switch (action) {
            case BANDAGE, PLASTER, PRESSURE_BANDAGE, ELASTIC_BANDAGE, RINSE, ETHANOL_CLEAN, SURGERY, REMOVE_DRESSING -> true;
            default -> false;
         };
      }
   }

   public static String refusal(Wound wound, MedicalAction action) {
      return refusal(wound, action, true);
   }

   public static String refusal(Wound wound, MedicalAction action, boolean infectionsEnabled) {
      if (wound == null) {
         return "firstaid.medical.wound_missing";
      } else if (!targeted(action)) {
         return "firstaid.medical.unsuitable";
      } else if (action == MedicalAction.REMOVE_DRESSING) {
         return wound.dressing == Wound.Dressing.NONE ? "firstaid.medical.no_dressing" : "";
      } else if (!wound.internal() && !(wound.healing >= 1.0F)) {
         Wound.Dressing proposed = switch (action) {
            case BANDAGE, ELASTIC_BANDAGE -> Wound.Dressing.BANDAGE;
            case PLASTER -> Wound.Dressing.PLASTER;
            case PRESSURE_BANDAGE -> Wound.Dressing.PRESSURE;
            default -> null;
         };
         if (proposed == null || wound.canDress(proposed)) {
            return switch (action) {
               case PLASTER -> wound.plasterFits() ? "" : "firstaid.medical.plaster_too_small";
               default -> "";
               case RINSE -> wound.canRinse() ? "" : "firstaid.medical.processing_done";
               case ETHANOL_CLEAN -> wound.canCleanSkin() ? "" : "firstaid.medical.processing_done";
               case SURGERY -> wound.canSuture(infectionsEnabled)
                  ? ""
                  : (
                     infectionsEnabled && wound.infection >= 0.1F
                        ? "firstaid.medical.wound_infected"
                        : (wound.contamination > 0.15F ? "firstaid.medical.wound_dirty" : "firstaid.medical.no_processing")
                  );
            };
         } else {
            return proposed == Wound.Dressing.PLASTER && !wound.plasterFits() ? "firstaid.medical.plaster_too_small" : "firstaid.medical.dressing_active";
         }
      } else {
         return "firstaid.medical.unsuitable";
      }
   }

   public static void advance(Wound wound, MedicalAction action, float share) {
      advance(wound, action, share, true);
   }

   public static void advance(Wound wound, MedicalAction action, float share, boolean infectionsEnabled) {
      if (action == MedicalAction.SURGERY) {
         wound.suture(share, infectionsEnabled);
      } else if (action == MedicalAction.RINSE) {
         wound.clean(share);
      } else if (action == MedicalAction.ETHANOL_CLEAN) {
         wound.cleanSkin(share);
      }
   }

   public static String ongoingRefusal(Wound wound, MedicalAction action) {
      return ongoingRefusal(wound, action, true);
   }

   public static String ongoingRefusal(Wound wound, MedicalAction action, boolean infectionsEnabled) {
      if (wound == null) {
         return "firstaid.medical.wound_missing";
      } else if (action == MedicalAction.SURGERY && wound.canFinishSuture(infectionsEnabled)) {
         return "";
      } else {
         String reason = refusal(wound, action, infectionsEnabled);
         return (action == MedicalAction.RINSE || action == MedicalAction.ETHANOL_CLEAN) && reason.equals("firstaid.medical.processing_done") ? "" : reason;
      }
   }

   public static boolean finish(Wound wound, MedicalAction action, MedicalSettings settings) {
      return switch (action) {
         case BANDAGE -> wound.dress(Wound.Dressing.BANDAGE, settings);
         case PLASTER -> wound.dress(Wound.Dressing.PLASTER, settings);
         case PRESSURE_BANDAGE -> wound.dress(Wound.Dressing.PRESSURE, settings);
         case ELASTIC_BANDAGE -> wound.elastic(settings);
         case RINSE, ETHANOL_CLEAN -> true;
         case SURGERY -> {
            if (!wound.canFinishSuture(settings.woundInfections)) {
               yield false;
            } else {
               wound.sutures = 1.0F;
               wound.openness = 0.0F;
               yield true;
            }
         }
         case REMOVE_DRESSING -> {
            wound.removeDressing();
            yield true;
         }
         default -> false;
      };
   }
}
