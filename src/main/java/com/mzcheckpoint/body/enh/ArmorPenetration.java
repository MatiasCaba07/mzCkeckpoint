/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class ArmorPenetration {
   private ArmorPenetration() {
   }

   public static ArmorPenetration.Result resolve(
      ArmorPenetration.Material material,
      ArmorPenetration.Threat threat,
      float incoming,
      float condition,
      float armor,
      float toughness,
      float protection,
      float penetrationBonus,
      float roll
   ) {
      if (material != null
         && material != ArmorPenetration.Material.NONE
         && armor > 0.0F
         && Float.isFinite(armor)
         && incoming > 0.0F
         && Float.isFinite(incoming)
         && !(unit(condition) <= 0.0F)) {
         float transmission = thermalTransmission(material, condition);
         if (threat != null && threat != ArmorPenetration.Threat.BLUNT) {
            float chance = probability(material, threat, incoming, condition, armor, toughness, protection, penetrationBonus);
            return new ArmorPenetration.Result(true, chance >= 1.0F || unit(roll) < chance, chance, transmission);
         } else {
            return new ArmorPenetration.Result(true, true, 1.0F, transmission);
         }
      } else {
         return ArmorPenetration.Result.UNPROTECTED;
      }
   }

   public static float probability(
      ArmorPenetration.Material material,
      ArmorPenetration.Threat threat,
      float incoming,
      float condition,
      float armor,
      float toughness,
      float protection,
      float penetrationBonus
   ) {
      if (material == null || material == ArmorPenetration.Material.NONE || !(armor > 0.0F) || !Float.isFinite(armor) || unit(condition) <= 0.0F) {
         return 1.0F;
      } else if (threat == null || threat == ArmorPenetration.Threat.BLUNT) {
         return 1.0F;
      } else if (threat == ArmorPenetration.Threat.BITE) {
         return 0.0F;
      } else {
         float[] row = switch (material) {
            case LEATHER -> new float[]{0.62F, 0.78F, 0.78F, 0.96F, 0.65F};
            case GOLD -> new float[]{0.3F, 0.48F, 0.48F, 0.82F, 0.38F};
            case CHAIN -> new float[]{0.22F, 0.62F, 0.58F, 0.86F, 0.43F};
            case COPPER -> new float[]{0.2F, 0.4F, 0.4F, 0.78F, 0.32F};
            case IRON -> new float[]{0.14F, 0.3F, 0.3F, 0.67F, 0.24F};
            case TURTLE -> new float[]{0.28F, 0.43F, 0.43F, 0.78F, 0.34F};
            case DIAMOND -> new float[]{0.035F, 0.1F, 0.035F, 0.3F, 0.055F};
            case NETHERITE -> new float[]{0.018F, 0.065F, 0.018F, 0.19F, 0.028F};
            case CUSTOM -> {
               float strength = unit((armor + Math.max(0.0F, finite(toughness)) * 2.0F) / 14.0F);
               yield new float[]{
                  0.65F - 0.6F * strength, 0.78F - 0.66F * strength, 0.78F - 0.72F * strength, 0.95F - 0.65F * strength, 0.68F - 0.6F * strength
               };
            }
            default -> new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F};
         };

         int column = switch (threat) {
            case CUT -> 0;
            case SPIKE -> 1;
            case ARROW -> 2;
            case BULLET -> 3;
            case FRAGMENT -> 4;
            default -> 0;
         };
         float base = row[column];
         float overload = unit((finite(incoming) - 8.0F) / (24.0F + Math.max(0.0F, finite(toughness)) * 4.0F));
         float wear = 1.0F - unit(condition);
         float chance = base + (1.0F - base) * (overload * 0.65F + wear * wear * 0.38F);
         chance *= 1.0F - unit(protection) * 0.65F;
         chance += unit(penetrationBonus);
         return Math.max(0.001F, Math.min(0.995F, chance));
      }
   }

   public static float thermalTransmission(ArmorPenetration.Material material, float condition) {
      float transmission = switch (material == null ? ArmorPenetration.Material.NONE : material) {
         case NONE -> 1.0F;
         case LEATHER -> 0.8F;
         case GOLD, CHAIN, COPPER, IRON, TURTLE -> 0.6F;
         case DIAMOND -> 0.35F;
         case NETHERITE -> 0.2F;
         case CUSTOM -> 0.65F;
      };
      return unit(transmission + (1.0F - transmission) * (1.0F - unit(condition)) * 0.5F);
   }

   private static float finite(float n) {
      return Float.isFinite(n) ? n : 0.0F;
   }

   private static float unit(float n) {
      return Math.max(0.0F, Math.min(1.0F, finite(n)));
   }

   public static enum Material {
      NONE,
      LEATHER,
      GOLD,
      CHAIN,
      COPPER,
      IRON,
      TURTLE,
      DIAMOND,
      NETHERITE,
      CUSTOM;
   }

   public record Result(boolean protectedHit, boolean penetrated, float probability, float thermalTransmission) {
      public static final ArmorPenetration.Result UNPROTECTED = new ArmorPenetration.Result(false, true, 1.0F, 1.0F);

      public boolean stopped() {
         return this.protectedHit && !this.penetrated;
      }

      public boolean stopsSkin() {
         return this.stopped();
      }
   }

   public static enum Threat {
      BLUNT,
      BITE,
      CUT,
      SPIKE,
      ARROW,
      BULLET,
      FRAGMENT;
   }
}
