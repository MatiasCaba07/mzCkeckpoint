/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ScarLedger {
   public static final int MAX_PER_PART = 3;
   public static final int MAX_SCARS = 16;
   public static final float MIN_SUTURES = 0.5F;
   private final List<ScarLedger.Scar> scars = new ArrayList<>();

   public List<ScarLedger.Scar> all() {
      return List.copyOf(this.scars);
   }

   public int size() {
      return this.scars.size();
   }

   public static boolean leavesScar(Wound wound) {
      return wound != null
         && !wound.internal()
         && (wound.kind == Wound.Kind.CUT || wound.kind == Wound.Kind.LEGACY)
         && wound.healing >= 1.0F
         && wound.sutures >= 0.5F;
   }

   public boolean record(Wound wound) {
      if (!leavesScar(wound)) {
         return false;
      } else {
         InjuryOrigin origin = wound.origin;
         if (origin.located()) {
            return this.add(new ScarLedger.Scar(wound.part, origin.x(), origin.y(), origin.z(), wound.severity));
         } else {
            float offset = (float)(wound.id * 0.6180339887 % 1.0);
            return this.add(new ScarLedger.Scar(wound.part, 0.5F, 0.3F + 0.4F * offset, 0.0F, wound.severity));
         }
      }
   }

   public boolean add(ScarLedger.Scar scar) {
      if (scar == null) {
         return false;
      } else {
         int onPart = 0;
         ScarLedger.Scar smallestOnPart = null;
         ScarLedger.Scar smallest = null;

         for (ScarLedger.Scar existing : this.scars) {
            if (existing.part() == scar.part()) {
               onPart++;
               if (smallestOnPart == null || existing.size() < smallestOnPart.size()) {
                  smallestOnPart = existing;
               }
            }

            if (smallest == null || existing.size() < smallest.size()) {
               smallest = existing;
            }
         }

         ScarLedger.Scar replaced = onPart >= 3 ? smallestOnPart : (this.scars.size() >= 16 ? smallest : null);
         if (replaced != null) {
            if (replaced.size() >= scar.size()) {
               return false;
            }

            this.scars.remove(replaced);
         }

         this.scars.add(scar);
         return true;
      }
   }

   public void clear() {
      this.scars.clear();
   }

   public void save(Map<String, Number> out) {
      out.put("scarCount", this.scars.size());

      for (int i = 0; i < this.scars.size(); i++) {
         ScarLedger.Scar scar = this.scars.get(i);
         String p = "scar" + i + "_";
         out.put(p + "part", scar.part().ordinal());
         out.put(p + "x", scar.x());
         out.put(p + "y", scar.y());
         out.put(p + "z", scar.z());
         out.put(p + "size", scar.size());
      }
   }

   public void load(Map<String, Number> data) {
      this.clear();
      int count = Wound.number(data, "scarCount", 16);

      for (int i = 0; i < count; i++) {
         String p = "scar" + i + "_";
         if (data.containsKey(p + "part")) {
            int part = Wound.number(data, p + "part", 7);
            this.add(
               new ScarLedger.Scar(
                  BodyPart.of(part),
                  Wound.value(data, p + "x", 1.0F),
                  Wound.value(data, p + "y", 1.0F),
                  Wound.value(data, p + "z", 1.0F),
                  Wound.value(data, p + "size", 1.0F)
               )
            );
         }
      }
   }

   public record Scar(BodyPart part, float x, float y, float z, float size) {
      public Scar(BodyPart part, float x, float y, float z, float size) {
         x = MedicalState.bounded(x, 1.0F);
         y = MedicalState.bounded(y, 1.0F);
         z = MedicalState.bounded(z, 1.0F);
         size = MedicalState.bounded(size, 1.0F);
         this.part = part;
         this.x = x;
         this.y = y;
         this.z = z;
         this.size = size;
      }
   }
}
