/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.function.Supplier;

public final class PotionInjury {
   private PotionInjury() {
   }

   public static float[] healingBudget(float amount, float[] capacity) {
      if (capacity.length != 8) {
         throw new IllegalArgumentException("Eight body parts required");
      } else {
         float[] result = new float[8];
         double[] available = new double[8];
         double[] allocated = new double[8];
         if (Float.isFinite(amount) && !(amount <= 0.0F)) {
            for (int i = 0; i < 8; i++) {
               available[i] = Float.isFinite(capacity[i]) ? Math.max(0.0F, capacity[i]) : 0.0;
            }

            double remaining = amount;

            for (int pass = 0; pass < 8 && remaining > 0.0; pass++) {
               int active = 0;

               for (double value : available) {
                  if (value > 0.0) {
                     active++;
                  }
               }

               if (active == 0) {
                  break;
               }

               double share = remaining / active;
               double used = 0.0;

               for (int i = 0; i < 8; i++) {
                  double accepted = Math.min(available[i], share);
                  allocated[i] += accepted;
                  available[i] -= accepted;
                  used += accepted;
               }

               remaining = Math.max(0.0, remaining - used);
            }

            for (int i = 0; i < 8; i++) {
               result[i] = (float)allocated[i];
            }

            return result;
         } else {
            return result;
         }
      }
   }

   public static boolean harm(MedicalState state, BodyPart part, float fraction, float roll) {
      if (Float.isFinite(fraction) && !(fraction <= 0.0F) && Float.isFinite(roll) && !(roll < 0.0F) && !(roll >= 1.0F)) {
         fraction = Math.min(1.0F, fraction);
         if (!(fraction < 0.02F) && !(roll >= Math.min(0.65F, fraction * 1.2F))) {
            if (state.wounds.at(part).size() >= 8) {
               return false;
            } else {
               state.wounds
                  .add(
                     part,
                     Wound.Kind.CUT,
                     Math.min(0.24F, 0.06F + fraction * 0.3F),
                     Math.min(0.12F, fraction * 0.2F),
                     InjuryOrigin.unlocated(InjuryOrigin.Cause.CHEMICAL)
                  );
               state.wounds.summarise(state);
               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean heal(MedicalState state, BodyPart part, float fraction, boolean instantaneous) {
      if (Float.isFinite(fraction) && !(fraction <= 0.0F)) {
         float share = Math.min(instantaneous ? 1.0F : 0.05F, Math.min(1.0F, fraction) * (instantaneous ? 4.0F : 0.2F));
         if (share <= 0.0F) {
            return false;
         } else {
            boolean changed = false;

            for (Wound wound : state.wounds.at(part)) {
               if ((wound.kind == Wound.Kind.CUT || wound.kind == Wound.Kind.LEGACY)
                  && !(wound.depth > 0.25F)
                  && !(wound.vessel > 0.3F)
                  && !(wound.healing >= 1.0F)) {
                  float previousClot = wound.clot;
                  wound.clot = wound.clot + (1.0F - wound.clot) * share;
                  changed |= wound.clot > previousClot;
                  if (!(wound.contamination > 0.15F) && !(wound.infection >= 0.1F)) {
                     float repair = Math.min(1.0F - wound.healing, share);
                     wound.openness = Math.max(0.0F, wound.openness - repair);
                     wound.healing += repair;
                     if (wound.healing >= 1.0F) {
                        wound.openness = 0.0F;
                        wound.clot = 1.0F;
                     }

                     changed |= repair > 0.0F;
                  }
               }
            }

            if (changed) {
               state.wounds.summarise(state);
            }

            return changed;
         }
      } else {
         return false;
      }
   }

   public static enum Effect {
      INSTANT_HEAL,
      REGENERATION,
      INSTANT_HARM;
   }

   public static final class Invocation<T, S> {
      private final ThreadLocal<PotionInjury.Invocation.Frame<T, S>> active = new ThreadLocal<>();

      public PotionInjury.Effect effect(T target) {
         PotionInjury.Invocation.Frame<T, S> frame = this.active.get();
         return frame != null && frame.target == target ? frame.effect : null;
      }

      public boolean matches(T target, S source, PotionInjury.Effect effect) {
         PotionInjury.Invocation.Frame<T, S> frame = this.active.get();
         return frame != null && frame.target == target && frame.source == source && frame.effect == effect;
      }

      public <R> R run(T target, S source, PotionInjury.Effect effect, Supplier<R> operation) {
         PotionInjury.Invocation.Frame<T, S> previous = this.active.get();
         this.active.set(new PotionInjury.Invocation.Frame<>(target, source, effect));

         Object var6;
         try {
            var6 = operation.get();
         } finally {
            if (previous == null) {
               this.active.remove();
            } else {
               this.active.set(previous);
            }
         }

         return (R)var6;
      }

      private record Frame<T, S>(T target, S source, PotionInjury.Effect effect) {
      }
   }
}
