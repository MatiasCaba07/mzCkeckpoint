/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.random.RandomGenerator;

public final class WoundImpact {
   private final Map<Wound.Kind, Integer> created = new EnumMap<>(Wound.Kind.class);
   private final Map<Wound.Kind, Float> vesselAmounts = new EnumMap<>(Wound.Kind.class);
   private final Map<Integer, Map<String, Number>> initial = new HashMap<>();
   private boolean captured;
   private float reopeningSeverity;
   private float concussionSeverity;
   private boolean headContact;
   private float headDose;
   private float headLoadBefore;
   private float headConcussionBefore;
   private float headThreshold = 0.5F;
   private float headVariation = 0.5F;
   private float headShare = 1.0F;

   public WoundImpact headShare(float share) {
      this.headShare = MedicalState.bounded(share, 1.0F);
      return this;
   }

   public float headShare() {
      return this.headShare;
   }

   public void headContext(float load, float concussion, RandomGenerator random) {
      if (!this.headContact) {
         this.headContact = true;
         this.headLoadBefore = load;
         this.headConcussionBefore = concussion;
         this.headThreshold = random == null ? 0.5F : random.nextFloat();
         this.headVariation = random == null ? 0.5F : random.nextFloat();
      }
   }

   public float headDoseIncrease(float dose) {
      dose = MedicalState.bounded(dose, 4.0F);
      float increase = Math.max(0.0F, dose - this.headDose);
      this.headDose = Math.max(this.headDose, dose);
      return increase;
   }

   public float headLoadBefore() {
      return this.headLoadBefore;
   }

   public float headConcussionBefore() {
      return this.headConcussionBefore;
   }

   public float headThreshold() {
      return this.headThreshold;
   }

   public float headVariation() {
      return this.headVariation;
   }

   public float concussionIncrease(float severity) {
      severity = MedicalState.bounded(severity, 1.0F);
      if (!(severity <= this.concussionSeverity) && !(this.concussionSeverity >= 1.0F)) {
         float increase = (severity - this.concussionSeverity) / (1.0F - this.concussionSeverity);
         this.concussionSeverity = severity;
         return increase;
      } else {
         return 0.0F;
      }
   }

   public void reopen(WoundLedger ledger, BodyPart part, float severity) {
      if (!this.captured) {
         for (Wound w : ledger.at(part)) {
            HashMap<String, Number> saved = new HashMap<>();
            w.save(saved, "");
            this.initial.put(w.id, saved);
         }

         this.captured = true;
      }

      this.reopeningSeverity = Math.max(this.reopeningSeverity, MedicalState.bounded(severity, 1.0F));

      for (Entry<Integer, Map<String, Number>> entry : this.initial.entrySet()) {
         Wound current = ledger.find(entry.getKey());
         if (current != null && !this.created.containsValue(current.id)) {
            Wound base = Wound.load(entry.getValue(), "");
            base.reopen(this.reopeningSeverity);
            current.openness = base.openness;
            current.sutures = base.sutures;
            current.clot = base.clot;
            current.healing = base.healing;
            current.integrity = base.integrity;
         }
      }
   }

   public Wound add(WoundLedger ledger, BodyPart part, Wound.Kind kind, float severity, float vessel, InjuryOrigin origin) {
      Integer id = this.created.get(kind);
      Wound w = id == null ? null : ledger.find(id);
      if (w == null) {
         w = ledger.add(part, kind, severity, vessel, origin);
         this.created.put(kind, w.id);
      } else {
         w.vessel = MedicalState.bounded(w.vessel + Math.max(0.0F, vessel - this.vesselAmounts.getOrDefault(kind, 0.0F)), 64.0F);
         w.severity = Math.max(w.severity, severity);
         w.depth = Math.max(w.depth, Wound.injuryDepth(kind, severity));
      }

      this.vesselAmounts.put(kind, vessel);
      return w;
   }
}
