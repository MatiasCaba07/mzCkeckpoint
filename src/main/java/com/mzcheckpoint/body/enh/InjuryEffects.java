/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class InjuryEffects {
   private InjuryEffects() {
   }

   public static float local(MedicalState state, BodyPart part, float hp, MedicalSettings rules) {
      int i = part.ordinal();
      float structural = state.fractures[i] == 1 ? (state.severe[i] ? 0.12F : 0.08F) : (state.fractures[i] == 2 ? (state.severe[i] ? 0.025F : 0.015F) : 0.0F);
      float discomfort = state.fractures[i] == 1 ? (state.severe[i] ? 0.23F : 0.14F) : (state.fractures[i] == 2 ? (state.severe[i] ? 0.155F : 0.085F) : 0.0F);
      if (state.fractures[i] == 2) {
         float support = state.recoveryCare[i] == 3 ? 0.6F : (state.recoveryCare[i] == 2 ? 0.8F : 1.0F);
         structural *= support;
         discomfort *= support;
      }

      float deficit = 1.0F - MedicalState.bounded(hp, 1.0F);
      structural += deficit * 0.03F + state.internal[i] * 0.1F;
      if (part.limb() && state.tourniquet(part) > 0) {
         structural += 0.1F;
      }

      discomfort += deficit * 0.09F;
      if (rules.burns) {
         structural += state.burns[i] * (state.burnDressed[i] ? 0.02F : 0.04F);
         discomfort += state.burns[i] * (state.burnDressed[i] ? 0.1F : 0.18F);
      }

      return Math.min(0.5F, structural + discomfort * painScale(state, rules));
   }

   private static float painScale(MedicalState state, MedicalSettings rules) {
      return rules.pain ? 1.0F - MedicalState.bounded(state.painRelief(), 1.0F) : 0.0F;
   }

   public static float mobility(MedicalState state, float[] hp, MedicalSettings rules) {
      float left = Math.max(local(state, BodyPart.LEFT_LEG, hp[2], rules), local(state, BodyPart.LEFT_FOOT, hp[3], rules));
      float right = Math.max(local(state, BodyPart.RIGHT_LEG, hp[6], rules), local(state, BodyPart.RIGHT_FOOT, hp[7], rules));
      return Math.min(0.65F, left + right + state.internal[4] * 0.25F + state.internal[0] * 0.12F + state.sedation());
   }

   public static float dexterity(MedicalState state, float[] hp, MedicalSettings rules) {
      return Math.min(
         0.65F, local(state, BodyPart.LEFT_ARM, hp[1], rules) + local(state, BodyPart.RIGHT_ARM, hp[5], rules) + state.internal[0] * 0.15F + state.sedation()
      );
   }

   public static float miningMultiplier(MedicalState state, float[] hp, MedicalSettings rules) {
      float ordinary = Math.max(0.15F, 1.0F - dexterity(state, hp, rules) - miningWeakness(state, rules) - (rules.pain ? state.feltPain() * 0.002F : 0.0F));
      float baseline = ordinary
         * Math.min(armMining(state, 1, rules), armMining(state, 5, rules))
         * (rules.woundInfections ? 1.0F - state.infectionSymptoms.confusion() * 0.3F : 1.0F)
         * AlcoholRules.profile(state.systemic.intoxication).miningSpeedMultiplier()
         * concussionMining(state, rules)
         * poisoningMining(state, rules);
      return ActivitySymptoms.applyMiningFatigue(
         ActivitySymptoms.boundMiningMultiplier(baseline), state.systemic.stamina, state.systemic.fatigue, rules.stamina
      );
   }

   public static float miningMultiplier(MedicalState state, float[] hp, MedicalSettings rules, BodyPart workingArm) {
      if (workingArm != BodyPart.LEFT_ARM && workingArm != BodyPart.RIGHT_ARM) {
         throw new IllegalArgumentException("Mining requires a working arm");
      } else {
         int i = workingArm.ordinal();
         float dexterity = Math.min(0.65F, local(state, workingArm, hp[i], rules) + state.internal[0] * 0.15F + state.sedation());
         float ordinary = Math.max(0.15F, 1.0F - dexterity - miningWeakness(state, rules) - (rules.pain ? state.feltPain() * 0.002F : 0.0F));
         float baseline = ordinary
            * armMining(state, i, rules)
            * (rules.woundInfections ? 1.0F - state.infectionSymptoms.confusion() * 0.3F : 1.0F)
            * AlcoholRules.profile(state.systemic.intoxication).miningSpeedMultiplier()
            * concussionMining(state, rules)
            * poisoningMining(state, rules);
         return ActivitySymptoms.applyMiningFatigue(
            ActivitySymptoms.boundMiningMultiplier(baseline), state.systemic.stamina, state.systemic.fatigue, rules.stamina
         );
      }
   }

   private static float concussionMining(MedicalState state, MedicalSettings rules) {
      return rules.concussionSymptoms ? state.concussionSymptoms(rules).miningMultiplier() : 1.0F;
   }

   public static float poisoningMining(MedicalState state, MedicalSettings rules) {
      return rules.foodPoisoning.enabled && state.foodPoisoning.symptomatic() ? 1.0F - 0.3F * state.foodPoisoning.intensity() : 1.0F;
   }

   private static float miningWeakness(MedicalState state, MedicalSettings rules) {
      float infection = rules.woundInfections ? state.infectionSymptoms.fatigue() * 0.25F : 0.0F;
      return Math.min(0.65F, TraumaRules.fatigue(state.circulation(rules), state.blood) + infection);
   }

   public static boolean morphineMasksArmPain(MedicalState state, MedicalSettings rules) {
      return !rules.pain || state.drugEffect(MedicalState.Drug.MORPHINE, rules) * rules.morphineSuppression >= 0.8F;
   }

   private static float armMining(MedicalState state, int i, MedicalSettings rules) {
      if (state.fractures[i] != 0 && !morphineMasksArmPain(state, rules)) {
         float base = state.severe[i] ? 0.09F : 0.3F;
         if (state.fractures[i] == 2) {
            base *= state.recoveryCare[i] >= 3 ? 2.0F : (state.recoveryCare[i] == 2 ? 1.6F : 1.2F);
         }

         return Math.min(0.65F, base);
      } else {
         return 1.0F;
      }
   }

   public static float armLoadDamage(MedicalState state, BodyPart part, float maximum, MedicalSettings rules) {
      int i = part.ordinal();
      if ((part == BodyPart.LEFT_ARM || part == BodyPart.RIGHT_ARM) && state.fractures[i] != 0) {
         if (rules.analgesicLoadProtection && state.painRelief() >= 0.5F) {
            return 0.0F;
         } else {
            float care = state.fractures[i] == 1 ? 1.0F : (state.recoveryCare[i] >= 3 ? 0.35F : (state.recoveryCare[i] == 2 ? 0.5F : 0.7F));
            return Math.max(0.0F, maximum) * rules.armLoadDamage * (state.severe[i] ? 1.5F : 1.0F) * care;
         }
      } else {
         return 0.0F;
      }
   }

   public static boolean requiresCrawling(MedicalState state) {
      return LowerBodySupport.classify(state) == LowerBodySupport.Kind.CRAWL;
   }

   public static float jumpMultiplier(MedicalState state, float[] hp, MedicalSettings rules) {
      float left = Math.max(jumpLoad(state, 2, hp[2], rules), jumpLoad(state, 3, hp[3], rules));
      float right = Math.max(jumpLoad(state, 6, hp[6], rules), jumpLoad(state, 7, hp[7], rules));
      float pain = rules.pain ? state.feltPain() * 3.0E-4F : 0.0F;
      return Math.max(0.25F, 1.0F - left - right - state.internal[4] * 0.25F - state.internal[0] * 0.12F - pain - fatigue(state, rules) * 0.4F);
   }

   private static float jumpLoad(MedicalState state, int i, float hp, MedicalSettings rules) {
      float fracture = state.fractures[i] == 1 ? (state.severe[i] ? 0.3F : 0.22F) : (state.fractures[i] == 2 ? (state.severe[i] ? 0.02F : 0.015F) : 0.0F);
      if (state.fractures[i] == 2) {
         fracture *= state.recoveryCare[i] == 3 ? 0.6F : (state.recoveryCare[i] == 2 ? 0.8F : 1.0F);
      }

      float discomfort = (1.0F - MedicalState.bounded(hp, 1.0F)) * 0.012F;
      if (rules.burns) {
         discomfort += state.burns[i] * (state.burnDressed[i] ? 0.015F : 0.03F);
      }

      float ischaemia = state.tourniquet(BodyPart.of(i)) > 0 ? 0.06F : 0.0F;
      return fracture + discomfort * painScale(state, rules) + state.internal[i] * 0.03F + ischaemia;
   }

   public static float fatigue(MedicalState state) {
      return fatigue(state, new MedicalSettings());
   }

   public static float fatigue(MedicalState state, MedicalSettings rules) {
      float exertion = rules.stamina ? FatigueRules.weakness(state.systemic.stamina, state.systemic.fatigue) : 0.0F;
      float infection = rules.woundInfections ? state.infectionSymptoms.fatigue() * 0.25F : 0.0F;
      return Math.min(0.65F, Math.max(TraumaRules.fatigue(state.circulation(rules), state.blood), exertion) + infection);
   }

   public static float headDimming(MedicalState state, float ticks) {
      return headDimming(state, ticks, true);
   }

   public static float headDimming(MedicalState state, float ticks, boolean bluntTrauma) {
      return MedicalState.bounded(Math.max(state.internal[0], bluntTrauma ? state.concussion * 0.6F : 0.0F), 1.0F)
         * (0.35F + 0.2F * (1.0F + (float)Math.sin(ticks * 0.055F)));
   }
}
