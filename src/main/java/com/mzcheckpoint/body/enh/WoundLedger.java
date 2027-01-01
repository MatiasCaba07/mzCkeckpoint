/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class WoundLedger {
   public static final int MAX_PER_PART = 8;
   public static final int MAX_RECORDS = 64;
   private final List<Wound> records = new ArrayList<>();
   public final ScarLedger scars = new ScarLedger();
   private int nextId = 1;
   private final float[] repairFraction = new float[8];

   public float repairFraction(BodyPart part) {
      return this.repairFraction[part.ordinal()];
   }

   public List<Wound> all() {
      return List.copyOf(this.records);
   }

   public List<Wound> at(BodyPart part) {
      return this.records.stream().filter(w -> w.part == part).toList();
   }

   public Wound find(int id) {
      return this.records.stream().filter(w -> w.id == id).findFirst().orElse(null);
   }

   public Wound add(BodyPart part, Wound.Kind kind, float severity, float vessel) {
      return this.add(part, kind, severity, vessel, InjuryOrigin.UNKNOWN);
   }

   public Wound add(BodyPart part, Wound.Kind kind, float severity, float vessel, InjuryOrigin origin) {
      if (this.at(part).size() < 8) {
         while (this.nextId <= 0 || this.find(this.nextId) != null) {
            this.nextId = this.nextId == Integer.MAX_VALUE ? 1 : this.nextId + 1;
         }

         Wound w = new Wound(this.nextId, part, kind, severity, vessel);
         w.origin = origin;
         this.nextId = this.nextId == Integer.MAX_VALUE ? 1 : this.nextId + 1;
         this.records.add(w);
         return w;
      } else {
         Wound merge = this.records.stream().filter(wx -> wx.part == part && wx.kind == kind).findFirst().orElse(null);
         if (merge != null) {
            float flow = merge.flow() + MedicalState.bounded(vessel, 64.0F);
            if (merge.kind == Wound.Kind.BURN) {
               merge.area = merge.area * (1.0F - merge.healing);
            }

            merge.removeDressing();
            merge.openness = merge.internal() ? 0.0F : 1.0F;
            merge.vessel = MedicalState.bounded(flow, 64.0F);
            merge.severity = Math.max(merge.severity, MedicalState.bounded(severity, 1.0F));
            merge.depth = Math.max(merge.depth, Wound.injuryDepth(kind, MedicalState.bounded(severity, 1.0F)));
            if (kind == Wound.Kind.BURN) {
               merge.prepared = false;
            }

            merge.sutures = 0.0F;
            merge.healing = 0.0F;
            merge.clot = 0.0F;
            merge.origin = merge.origin.merge(origin);
            return merge;
         } else {
            List<Wound> zone = this.at(part);
            Wound first = null;
            Wound second = null;

            label73:
            for (int i = 0; i < zone.size(); i++) {
               for (int j = i + 1; j < zone.size(); j++) {
                  if (zone.get(i).kind == zone.get(j).kind) {
                     first = zone.get(i);
                     second = zone.get(j);
                     break label73;
                  }
               }
            }

            if (first == null) {
               throw new IllegalStateException("Wound capacity has no compatible pair");
            } else {
               float flowx = first.flow() + second.flow();
               if (first.kind == Wound.Kind.BURN) {
                  first.area = MedicalState.combined(first.area * (1.0F - first.healing), second.area * (1.0F - second.healing));
               }

               first.removeDressing();
               first.openness = first.internal() ? 0.0F : 1.0F;
               first.clot = 0.0F;
               first.vessel = MedicalState.bounded(flowx, 64.0F);
               first.healing = 0.0F;
               first.sutures = 0.0F;
               first.prepared = false;
               first.severity = Math.max(first.severity, second.severity);
               first.depth = Math.max(first.depth, second.depth);
               first.contamination = Math.max(first.contamination, second.contamination);
               first.infection = Math.max(first.infection, second.infection);
               first.skinContamination = Math.max(first.skinContamination, second.skinContamination);
               first.exposure = Math.max(first.exposure, second.exposure);
               first.origin = first.origin.merge(second.origin);
               this.records.remove(second);
               return this.add(part, kind, severity, vessel, origin);
            }
         }
      }
   }

   public void clear() {
      this.records.clear();
      this.scars.clear();
      this.nextId = 1;
      Arrays.fill(this.repairFraction, 0.0F);
   }

   public float loss(BodyPart part, boolean internal) {
      float total = 0.0F;

      for (Wound w : this.records) {
         if (w.part == part && w.internal() == internal) {
            total += w.flow();
         }
      }

      return total;
   }

   public float pain(BodyPart part) {
      float sum = 0.0F;

      for (Wound w : this.records) {
         if (w.part == part) {
            sum += w.pain();
         }
      }

      return Math.min(35.0F, sum);
   }

   public float pain(BodyPart part, MedicalSettings s) {
      float sum = 0.0F;

      for (Wound w : this.records) {
         if (w.part == part) {
            sum += w.pain(s);
         }
      }

      return Math.min(60.0F, sum);
   }

   public void reopen(BodyPart part, float severity) {
      for (Wound w : this.records) {
         if (w.part == part) {
            w.reopen(severity);
         }
      }
   }

   public void reduceFlow(BodyPart part, boolean internal, float amount) {
      float total = this.loss(part, internal);
      if (total > 0.0F && amount > 0.0F) {
         float share = Math.min(1.0F, amount / total);

         for (Wound w : this.records) {
            if (w.part == part && w.internal() == internal) {
               w.reduceFlow(w.flow() * share);
            }
         }
      }
   }

   public boolean canControlBleeding(BodyPart part) {
      return this.records.stream().anyMatch(w -> w.part == part && w.canControlBleeding());
   }

   public float controlBleeding(BodyPart part, float amount) {
      float before = this.loss(part, false);
      this.reduceFlow(part, false, amount);
      return before - this.loss(part, false);
   }

   public boolean dress(BodyPart part, Wound.Dressing dressing) {
      boolean result = false;

      for (Wound w : this.records) {
         if (w.part == part) {
            result |= w.dress(dressing);
         }
      }

      return result;
   }

   public boolean dress(BodyPart part, Wound.Dressing dressing, MedicalSettings settings) {
      boolean result = false;

      for (Wound w : this.records) {
         if (w.part == part) {
            result |= w.dress(dressing, settings);
         }
      }

      return result;
   }

   public void clean(BodyPart part, float share) {
      for (Wound w : this.records) {
         if (w.part == part && !w.internal()) {
            w.clean(share);
         }
      }
   }

   public void cleanSkin(BodyPart part, float share) {
      for (Wound w : this.records) {
         if (w.part == part && !w.internal()) {
            w.cleanSkin(share);
         }
      }
   }

   public void prepareBurn(BodyPart part) {
      this.prepareBurn(part, new MedicalSettings());
   }

   public void prepareBurn(BodyPart part, MedicalSettings settings) {
      for (Wound w : this.records) {
         if (w.part == part && w.kind == Wound.Kind.BURN) {
            w.prepared = true;
            w.dress(Wound.Dressing.BANDAGE, settings);
         }
      }
   }

   public void reduceBurn(BodyPart part, float reduction) {
      if (reduction > 0.0F) {
         List<Wound> burns = this.at(part).stream().filter(wx -> wx.kind == Wound.Kind.BURN).toList();
         float total = 0.0F;

         for (Wound w : burns) {
            total = MedicalState.combined(total, w.area * (1.0F - w.healing));
         }

         float target = Math.max(0.0F, total - reduction);
         float low = 0.0F;
         float high = 1.0F;

         for (int i = 0; i < 24; i++) {
            float scale = (low + high) * 0.5F;
            float area = 0.0F;

            for (Wound w : burns) {
               area = MedicalState.combined(area, w.area * (1.0F - w.healing) * scale);
            }

            if (area > target) {
               high = scale;
            } else {
               low = scale;
            }
         }

         for (Wound w : burns) {
            w.area *= target == 0.0F ? 0.0F : (low + high) * 0.5F;
         }
      }
   }

   public boolean canSuture(BodyPart part) {
      return this.canSuture(part, true);
   }

   public boolean canSuture(BodyPart part, boolean infectionsEnabled) {
      return this.records.stream().anyMatch(w -> w.part == part && w.canSuture(infectionsEnabled));
   }

   public void suture(BodyPart part, float share) {
      this.suture(part, share, true);
   }

   public void suture(BodyPart part, float share, boolean infectionsEnabled) {
      for (Wound w : this.records) {
         if (w.part == part) {
            w.suture(share, infectionsEnabled);
         }
      }
   }

   public void water(BodyPart part, boolean sea) {
      for (Wound w : this.records) {
         if (w.part == part) {
            w.contactWater(sea);
         }
      }
   }

   public void water(BodyPart part, boolean sea, MedicalSettings s) {
      for (Wound w : this.records) {
         if (w.part == part) {
            w.contactWater(sea, s);
         }
      }
   }

   public void summarise(MedicalState state) {
      Arrays.fill(state.bleeding, 0.0F);
      Arrays.fill(state.internal, 0.0F);
      Arrays.fill(state.infection, 0.0F);
      Arrays.fill(state.contaminated, false);
      Arrays.fill(state.burns, 0.0F);
      Arrays.fill(state.burnDepth, (byte)0);
      Arrays.fill(state.burnDressed, false);
      Arrays.fill(state.burnProcessed, false);
      boolean[] hasBurn = new boolean[8];
      boolean[] uncoveredBurn = new boolean[8];
      boolean[] unpreparedBurn = new boolean[8];
      boolean[] hasExternal = new boolean[8];
      boolean[] uncovered = new boolean[8];

      for (Wound w : this.records) {
         int i = w.part.ordinal();
         if (w.internal()) {
            state.internal[i] = state.internal[i] + w.flow();
         } else {
            state.bleeding[i] = state.bleeding[i] + w.flow();
         }

         state.infection[i] = Math.max(state.infection[i], w.infection);
         state.contaminated[i] = state.contaminated[i] | w.contamination > 0.05F;
         if (!w.internal() && w.healing < 1.0F) {
            hasExternal[i] = true;
            uncovered[i] |= w.dressing == Wound.Dressing.NONE;
         }

         if (w.kind == Wound.Kind.BURN && w.area > 0.0F && w.healing < 1.0F) {
            state.burns[i] = MedicalState.combined(state.burns[i], w.area * (1.0F - w.healing));
            state.burnDepth[i] = (byte)Math.max(state.burnDepth[i], w.depth < 0.34F ? 1 : (w.depth < 0.67F ? 2 : 3));
            hasBurn[i] = true;
            uncoveredBurn[i] |= w.dressing == Wound.Dressing.NONE;
            unpreparedBurn[i] |= !w.prepared;
         }
      }

      for (int ix = 0; ix < 8; ix++) {
         state.burnDressed[ix] = hasBurn[ix] && !uncoveredBurn[ix];
         state.burnProcessed[ix] = hasBurn[ix] && !unpreparedBurn[ix];
         if (hasExternal[ix]) {
            state.dressed[ix] = !uncovered[ix];
         }
      }
   }

   public void tick(MedicalState state, float coagulation, float load, boolean antibiotic, boolean strong, MedicalSettings settings) {
      this.tick(state, coagulation, load, antibiotic, strong, settings, true, true);
   }

   public void tick(
      MedicalState state, float coagulation, float load, boolean antibiotic, boolean strong, MedicalSettings settings, boolean wellFed, boolean alive
   ) {
      this.tick(state, coagulation, load, antibiotic ? (strong ? 1.0F : 0.5F) : 0.0F, settings, wellFed, alive);
   }

   public void tick(MedicalState state, float coagulation, float load, float antibioticPotency, MedicalSettings settings, boolean wellFed, boolean alive) {
      Arrays.fill(this.repairFraction, 0.0F);
      float[] remaining = new float[8];
      float reserve = Math.min(state.blood, state.circulation(settings));

      for (Wound w : this.records) {
         float before = w.healing;
         float weight = Math.max(0.1F, w.severity);
         int i = w.part.ordinal();
         remaining[i] += weight * (1.0F - before);
         w.tick(
            coagulation,
            reserve,
            load,
            antibioticPotency,
            settings,
            state.tissueRepairAllowed(w.part, wellFed, alive, settings),
            settings.woundInfections ? state.infectionSymptoms.healingMultiplier() : 1.0F
         );
         this.repairFraction[i] = this.repairFraction[i] + weight * Math.max(0.0F, w.healing - before);
      }

      for (int i = 0; i < 8; i++) {
         this.repairFraction[i] = remaining[i] > 0.0F ? MedicalState.bounded(this.repairFraction[i] / remaining[i], 1.0F) : 0.0F;
      }

      this.records.removeIf(wx -> {
         boolean healed = wx.healing >= 1.0F && wx.infection == 0.0F && wx.dressing == Wound.Dressing.NONE;
         if (healed) {
            this.scars.record(wx);
         }

         return healed;
      });
      this.summarise(state);
   }

   public void save(Map<String, Number> out) {
      out.put("woundCount", this.records.size());
      out.put("nextWoundId", this.nextId);
      this.scars.save(out);

      for (int i = 0; i < this.records.size(); i++) {
         this.records.get(i).save(out, "w" + i + "_");
      }
   }

   public void load(Map<String, Number> data) {
      this.clear();
      this.nextId = Math.max(1, Wound.number(data, "nextWoundId", Integer.MAX_VALUE));
      int count = Wound.number(data, "woundCount", 64);

      for (int i = 0; i < count; i++) {
         Wound w = Wound.load(data, "w" + i + "_");
         if (w != null && this.find(w.id) == null && this.at(w.part).size() < 8) {
            this.records.add(w);
         }
      }

      this.scars.load(data);
   }

   public void migrate(MedicalState state) {
      this.clear();

      for (BodyPart part : BodyPart.values()) {
         int i = part.ordinal();
         if (state.bleeding[i] > 0.0F || state.burns[i] == 0.0F && (state.contaminated[i] || state.infection[i] > 0.0F)) {
            Wound w = this.add(part, Wound.Kind.LEGACY, Math.max(0.1F, state.bleeding[i]), state.bleeding[i]);
            w.contamination = state.contaminated[i] ? 0.2F : 0.0F;
            w.infection = state.infection[i];
            w.exposure = state.exposureSeconds[i];
            if (state.dressed[i]) {
               w.dressing = Wound.Dressing.BANDAGE;
            }

            if (w.dressing != Wound.Dressing.NONE) {
               w.vessel /= 0.75F;
            }

            if (state.bleeding[i] == 0.0F) {
               w.clot = 1.0F;
            }
         }

         if (state.burns[i] > 0.0F) {
            Wound wx = this.add(part, Wound.Kind.BURN, state.burns[i], 0.0F);
            wx.area = state.burns[i];
            wx.prepared = state.burnProcessed[i];
            wx.depth = state.burnDepth[i] == 3 ? 0.8F : (state.burnDepth[i] == 2 ? 0.5F : 0.2F);
            wx.contamination = state.contaminated[i] ? 0.2F : 0.0F;
            wx.infection = state.infection[i];
            wx.exposure = state.exposureSeconds[i];
            if (state.burnDressed[i]) {
               wx.dressing = Wound.Dressing.BANDAGE;
            }
         }

         if (state.internal[i] > 0.0F) {
            this.add(part, Wound.Kind.INTERNAL, state.internal[i], state.internal[i]);
         }
      }

      this.summarise(state);
   }

   public void migrateBurnRecords(MedicalState state) {
      for (BodyPart part : BodyPart.values()) {
         List<Wound> burns = this.at(part).stream().filter(wx -> wx.kind == Wound.Kind.BURN).toList();
         int i = part.ordinal();
         if (burns.isEmpty() && state.burns[i] > 0.0F) {
            burns = List.of(this.add(part, Wound.Kind.BURN, state.burns[i], 0.0F));
         }

         float share = burns.isEmpty() ? 0.0F : (float)(1.0 - Math.pow(1.0F - state.burns[i], 1.0 / burns.size()));

         for (Wound w : burns) {
            w.area = share;
            w.healing = 0.0F;
            w.depth = state.burnDepth[i] == 3 ? 0.8F : (state.burnDepth[i] == 2 ? 0.5F : 0.2F);
            w.prepared = state.burnProcessed[i];
            if (state.burnDressed[i] && w.dressing == Wound.Dressing.NONE) {
               w.dress(Wound.Dressing.BANDAGE);
            }
         }
      }
   }
}
