package com.mzcheckpoint;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Pestaña propia en el modo creativo con todos los ítems y bloques del mod. */
public final class CreativeTab implements ModInitializer {
    private static final String MOD_ID = "mzcheckpoint";

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(MOD_ID, "main"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.mzcheckpoint"))
            .icon(() -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MOD_ID, "protection_crystal"))))
            // se llena al abrir el inventario, cuando ya están registrados todos los ítems
            .displayItems((params, output) -> BuiltInRegistries.ITEM.stream()
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(MOD_ID))
                .forEach(output::accept))
            .build());
    }
}
