/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class NeuroSenses {
   public static final float STRESS_LOUDNESS = 0.2F;
   public static final float RISE = 0.25F;
   public static final float FALL = 0.05F;
   public static final float SILENT = 0.004F;

   private NeuroSenses() {
   }

   public static float fading(float level, float peak) {
      level = MedicalState.bounded(level, 1.0F);
      if (level <= 0.0F) {
         return 0.0F;
      } else {
         return Float.isFinite(peak) && peak > level ? level * level / peak : level;
      }
   }

   public static float peak(float level, float heard) {
      level = MedicalState.bounded(level, 1.0F);
      if (level <= 0.0F) {
         return 0.0F;
      } else {
         float audible = Float.isFinite(heard) ? Math.max(1.0E-4F, heard) : level;
         return audible >= level ? level : Math.min(10000.0F, level * level / audible);
      }
   }

   public static float loadedPeak(float level, Number stored) {
      double value = stored == null ? 0.0 : stored.doubleValue();
      if (!Double.isFinite(value)) {
         value = 0.0;
      }

      return Math.max(MedicalState.bounded(level, 1.0F), (float)Math.min(10000.0, value));
   }

   public static NeuroSenses.Ringing ringing(MedicalState state, MedicalSettings s) {
      if (state != null && s != null) {
         float blast = s.blastBarotrauma ? state.blastCourse.loudness() : 0.0F;
         float head = s.bluntTrauma && s.concussionSymptoms ? state.concussionCourse.loudness() : 0.0F;
         float stress = s.stressReaction && s.stressTinnitus ? state.stressReaction.ringing() : 0.0F;
         float arousal = s.stressReaction ? MedicalState.bounded(state.stressReaction.arousal(), 1.0F) : 0.0F;
         float injury = Math.min(1.0F, Math.max(blast, head) * (1.0F + 0.2F * arousal));
         float level = Math.max(injury, stress);
         if (!(level > 0.0F)) {
            return NeuroSenses.Ringing.NONE;
         } else {
            NeuroSenses.Source source = injury >= stress
               ? (blast >= head ? NeuroSenses.Source.BLAST : NeuroSenses.Source.CONCUSSION)
               : NeuroSenses.Source.STRESS;
            return new NeuroSenses.Ringing(level, source);
         }
      } else {
         return NeuroSenses.Ringing.NONE;
      }
   }

   public static float approach(float level, float target) {
      level = MedicalState.bounded(level, 1.0F);
      target = MedicalState.bounded(target, 1.0F);
      float next = level + (target - level) * (target > level ? 0.25F : 0.05F);
      return target == 0.0F && next < 0.004F ? 0.0F : next;
   }

   public static float beatPitch(float rate) {
      float bpm = Float.isFinite(rate) ? rate : 0.0F;
      return Math.max(1.0F, Math.min(2.0F, bpm / 90.0F));
   }

   public static final class Gate {
      public static final int FADE_OUT_TICKS = 4;
      public static final int FADE_IN_TICKS = 40;
      private float gain = 1.0F;

      public float tick(boolean aware) {
         this.gain = aware ? Math.min(1.0F, this.gain + 0.025F) : Math.max(0.0F, this.gain - 0.25F);
         if (this.gain < 1.0E-4F) {
            this.gain = 0.0F;
         } else if (this.gain > 0.9999F) {
            this.gain = 1.0F;
         }

         return this.gain;
      }

      public float gain() {
         return this.gain;
      }

      public boolean silenced() {
         return this.gain <= 0.0F;
      }

      public void reset() {
         this.gain = 1.0F;
      }
   }

   public record Ringing(float loudness, NeuroSenses.Source source) {
      public static final NeuroSenses.Ringing NONE = new NeuroSenses.Ringing(0.0F, NeuroSenses.Source.NONE);

      public boolean present() {
         return this.loudness > 0.0F;
      }
   }

   public static enum Source {
      NONE,
      STRESS,
      CONCUSSION,
      BLAST;
   }

   public static final class Voice {
      public static final int RETRY_TICKS = 40;
      public static final float START = 0.01F;
      private boolean voiced;
      private int retry;

      public NeuroSenses.Voice.Action tick(float target, boolean silenced, boolean alive) {
         if (this.retry > 0) {
            this.retry--;
         }

         if (this.voiced && !alive) {
            this.voiced = false;
         }

         if (this.voiced && silenced) {
            this.voiced = false;
            return NeuroSenses.Voice.Action.STOP;
         } else if (!this.voiced && !silenced && target > 0.01F && this.retry == 0) {
            this.voiced = true;
            this.retry = 40;
            return NeuroSenses.Voice.Action.START;
         } else {
            return NeuroSenses.Voice.Action.KEEP;
         }
      }

      public boolean voiced() {
         return this.voiced;
      }

      public void clear() {
         this.voiced = false;
         this.retry = 0;
      }

      public static enum Action {
         KEEP,
         START,
         STOP;
      }
   }
}
