/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh.content.network;

import com.mzcheckpoint.body.enh.content.MedicalAction;
import com.mzcheckpoint.body.enh.BodyPart;
import java.util.UUID;

public record MedicalRequestData(int operation, UUID patient, int zone, int slot, int action, boolean offhand) {
   public static final int OPEN = 0;
   public static final int START = 1;
   public static final int CANCEL = 2;
   public static final int RELEASE_SILK = 3;
   public static final int INVENTORY = 4;
   public static final int STOP = 5;
   private static final int ZONE_COUNT = BodyPart.values().length;
   private static final int ACTION_COUNT = MedicalAction.values().length;

   public boolean isOpen() {
      return this.operation == 0;
   }

   public boolean isCancellation() {
      return this.operation == 2;
   }

   public boolean isTreatmentStop() {
      return this.operation == 5;
   }

   public boolean isInventorySelection() {
      return this.operation == 4 && this.zone >= 0 && this.zone < ZONE_COUNT && this.slot == -1 && this.action == -1;
   }

   public boolean isSilkRelease() {
      return this.operation == 3 && this.patient == null && this.zone == -1 && this.slot == -1 && this.action == -1 && !this.offhand;
   }

   public boolean isTreatmentStart() {
      return this.operation == 1
         && this.zone >= 0
         && this.zone < ZONE_COUNT
         && this.action >= 0
         && this.action < ACTION_COUNT
         && (this.slot >= 0 && this.slot <= 35 || this.slot == 40 || this.slot == -1);
   }
}
