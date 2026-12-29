package com.mzcheckpoint.client.body;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Armor texture of a worn piece, for the detached limbs. Everything about the equippable component is read by reflection (its accessor names are UNVERIFIED for this version):
 * asset id {@code ns:name} -> {@code ns:textures/entity/equipment/humanoid[_leggings]/name.png} (layout of 1.21.5+), accepted only if the resource exists. No dye, trim or glint.
 * Returns null when anything fails: the limb is then drawn without armor. Results are cached (client thread only).
 */
final class LimbArmorTextures {
    private LimbArmorTextures() {}
    private static final Map<String, Optional<Identifier>> CACHE = new HashMap<>();

    static Identifier of(ItemStack stack, boolean leggings) {
        if (stack == null || stack.isEmpty()) return null;
        try {
            Object type = DataComponents.class.getField("EQUIPPABLE").get(null);
            Object eq = ItemStack.class.getMethod("get", DataComponentType.class).invoke(stack, type);
            if (eq == null) return null;
            Object opt = eq.getClass().getMethod("assetId").invoke(eq);
            Object key = opt instanceof Optional<?> o ? o.orElse(null) : opt;
            if (!(key instanceof ResourceKey<?> rk)) return null;
            Identifier id = rk.identifier();
            String k = id + (leggings ? "#l" : "#h");
            Optional<Identifier> hit = CACHE.get(k);
            if (hit == null) {
                Identifier tex = Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/entity/equipment/" + (leggings ? "humanoid_leggings/" : "humanoid/") + id.getPath() + ".png");
                hit = Minecraft.getInstance().getResourceManager().getResource(tex).isPresent() ? Optional.of(tex) : Optional.empty();
                CACHE.put(k, hit);
            }
            return hit.orElse(null);
        } catch (Throwable t) { return null; }
    }
}
