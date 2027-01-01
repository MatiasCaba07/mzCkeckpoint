package com.mzcheckpoint.rpg;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Las órdenes del inventario propio, en el servidor. Solo intercambia pilas dentro del mismo jugador (o las deja en el
 * suelo): no crea ni copia objetos. SIN COMPILAR NI PROBAR.
 */
public final class RpgInventory {
    /** Lo que se lleva puesto, en el orden en que se muestra. El índice viaja por la red. */
    public static final EquipmentSlot[] WORN = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND};
    /** Barra rápida y mochila. */
    public static final int CARRIED = 36;

    private RpgInventory() {}

    /** La pieza de armadura que es este objeto, o null si se empuña. */
    public static EquipmentSlot armorSlot(ItemStack stack) {
        Equippable e = stack.get(DataComponents.EQUIPPABLE);
        return e != null && e.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR ? e.slot() : null;
    }

    static void act(ServerPlayer p, int action, int index) {
        // con otro contenedor abierto no se mueve nada
        if (p.containerMenu != p.inventoryMenu) return;
        Inventory inv = p.getInventory();
        if (action == RpgActionPayload.UNEQUIP) {
            if (index < 0 || index >= WORN.length) return;
            ItemStack worn = p.getItemBySlot(WORN[index]);
            int free = inv.getFreeSlot();
            if (worn.isEmpty() || free < 0) return;
            p.setItemSlot(WORN[index], ItemStack.EMPTY);
            inv.setItem(free, worn);
        } else {
            if (index < 0 || index >= CARRIED) return;
            ItemStack stack = inv.getItem(index);
            if (stack.isEmpty()) return;
            if (action == RpgActionPayload.EQUIP) equip(p, inv, index, stack);
            else if (action == RpgActionPayload.OFFHAND) {
                ItemStack old = p.getItemBySlot(EquipmentSlot.OFFHAND);
                p.setItemSlot(EquipmentSlot.OFFHAND, stack);
                inv.setItem(index, old);
            } else if (action == RpgActionPayload.DROP) {
                inv.setItem(index, ItemStack.EMPTY);
                p.drop(stack, false);
            }
        }
        inv.setChanged();
        p.inventoryMenu.broadcastChanges();
    }

    private static void equip(ServerPlayer p, Inventory inv, int index, ItemStack stack) {
        EquipmentSlot armor = armorSlot(stack);
        if (armor == null) {                       // a la mano: intercambia con la casilla elegida de la barra
            int hand = inv.getSelectedSlot();
            ItemStack held = inv.getItem(hand);
            inv.setItem(hand, stack);
            inv.setItem(index, held);
            return;
        }
        ItemStack old = p.getItemBySlot(armor);
        if (stack.getCount() > 1) {                // solo se puede poner una; el resto queda donde estaba
            if (!old.isEmpty()) return;
            p.setItemSlot(armor, stack.split(1));
        } else {
            p.setItemSlot(armor, stack);
            inv.setItem(index, old);
        }
    }
}
