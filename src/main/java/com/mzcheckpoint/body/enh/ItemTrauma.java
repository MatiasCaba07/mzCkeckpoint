/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Set;

public final class ItemTrauma {
   public static final ItemTrauma.Profile BLUNT = new ItemTrauma.Profile(ItemTrauma.Shape.BLUNT, 0.2F, 0.0F);
   public static final ItemTrauma.Profile EDGE = new ItemTrauma.Profile(ItemTrauma.Shape.EDGE, 0.2F, 1.0F);
   public static final ItemTrauma.Profile POINT = new ItemTrauma.Profile(ItemTrauma.Shape.POINT, 0.15F, 1.0F);
   public static final ItemTrauma.Profile ABRASION = new ItemTrauma.Profile(ItemTrauma.Shape.EDGE, 0.08F, 0.25F);
   private static final Set<String> POINTS = Set.of(
      "pointed_dripstone", "trident", "arrow", "spectral_arrow", "tipped_arrow", "flint", "amethyst_shard", "prismarine_shard", "echo_shard", "quartz"
   );
   private static final Set<String> EDGES = Set.of("shears", "glass", "glass_pane");

   private ItemTrauma() {
   }

   public static ItemTrauma.Shape shape(String registryId) {
      if (registryId != null && registryId.startsWith("minecraft:")) {
         String id = registryId.substring("minecraft:".length());
         if (POINTS.contains(id) || tool(id, "pickaxe") || tool(id, "spear")) {
            return ItemTrauma.Shape.POINT;
         } else {
            return !EDGES.contains(id)
                  && !tool(id, "sword")
                  && !tool(id, "axe")
                  && !tool(id, "hoe")
                  && !id.endsWith("_stained_glass")
                  && !id.endsWith("_stained_glass_pane")
               ? ItemTrauma.Shape.BLUNT
               : ItemTrauma.Shape.EDGE;
         }
      } else {
         return ItemTrauma.Shape.BLUNT;
      }
   }

   private static boolean tool(String id, String kind) {
      for (String material : new String[]{"wooden", "stone", "iron", "golden", "diamond", "netherite", "copper"}) {
         if (id.equals(material + "_" + kind)) {
            return true;
         }
      }

      return false;
   }

   public static ItemTrauma.Profile held(String id) {
      ItemTrauma.Shape shape = shape(id);
      return shape == ItemTrauma.Shape.POINT ? POINT : (shape == ItemTrauma.Shape.EDGE ? new ItemTrauma.Profile(shape, cutThreshold(id), 1.0F) : BLUNT);
   }

   public static ItemTrauma.Profile contact(String id) {
      if (id == null) {
         return BLUNT;
      } else {
         return switch (id) {
            case "minecraft:stalagmite", "minecraft:falling_stalactite", "minecraft:trident", "minecraft:mob_fangs", "minecraft:sting", "minecraft:arrow" -> POINT;
            case "minecraft:cactus", "minecraft:sweet_berry_bush", "minecraft:thorns" -> ABRASION;
            default -> BLUNT;
         };
      }
   }

   public static boolean nonContact(String id) {
      if (id == null) {
         return false;
      } else {
         return switch (id) {
            case "minecraft:magic", "minecraft:indirect_magic", "minecraft:wither", "minecraft:dragon_breath", "minecraft:wither_skull", "minecraft:fireball", "minecraft:unattributed_fireball", "minecraft:lightning_bolt", "minecraft:sonic_boom", "firstaid:poison" -> true;
            default -> false;
         };
      }
   }

   public static boolean bluntProjectile(String id) {
      return "minecraft:snowball".equals(id) || "minecraft:egg".equals(id) || "minecraft:ender_pearl".equals(id) || "minecraft:llama_spit".equals(id);
   }

   public static boolean heldMeleeSource(String id) {
      if (id == null) {
         return false;
      } else {
         return switch (id) {
            case "minecraft:player_attack", "minecraft:mob_attack", "minecraft:mob_attack_no_aggro", "minecraft:mace_smash", "minecraft:spear" -> true;
            default -> false;
         };
      }
   }

   public static float sharpnessBonus(ItemTrauma.Shape shape, int level) {
      return shape == ItemTrauma.Shape.BLUNT ? 0.0F : Math.min(5, Math.max(0, level)) * 0.025F;
   }

   public static float piercingBonus(int level) {
      return Math.min(4, Math.max(0, level)) * 0.035F;
   }

   public static float breachBonus(int level) {
      return Math.min(4, Math.max(0, level)) * 0.045F;
   }

   public static float cutThreshold(String registryId) {
      if (registryId == null) {
         return 0.2F;
      } else if (shape(registryId) == ItemTrauma.Shape.POINT) {
         return 0.15F;
      } else if (registryId.equals("minecraft:shears")) {
         return 0.12F;
      } else {
         return !registryId.endsWith("_hoe") && !registryId.endsWith("glass") && !registryId.endsWith("glass_pane") ? 0.2F : 0.28F;
      }
   }

   public record Profile(ItemTrauma.Shape shape, float threshold, float bleedingFactor) {
   }

   public static enum Shape {
      BLUNT,
      EDGE,
      POINT;
   }
}
