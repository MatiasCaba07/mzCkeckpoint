package com.mzcheckpoint.body.mc;

import com.mojang.serialization.DynamicOps;
import com.mzcheckpoint.body.ItemCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

/**
 * Text form of an ItemStack for the bag (SNBT of {@code ItemStack.CODEC}). UNVERIFIED APIs (compiled by CI only):
 * RegistryOps.create, TagParser.parseCompoundFully, ItemStack.CODEC. Returns null / throws on anything unreadable; the bag
 * then keeps the original text untouched.
 */
final class McItemCodec implements ItemCodec<ItemStack> {
    private final DynamicOps<Tag> ops;

    McItemCodec(HolderLookup.Provider access) { this.ops = RegistryOps.create(NbtOps.INSTANCE, access); }

    @Override public String encode(ItemStack item) {
        Tag t = ItemStack.CODEC.encodeStart(ops, item).result().orElseThrow();
        return t.toString();
    }

    @Override public ItemStack decode(String text) {
        try {
            CompoundTag tag = TagParser.parseCompoundFully(text);
            ItemStack s = ItemStack.CODEC.parse(ops, tag).result().orElse(null);
            return s == null || s.isEmpty() ? null : s;
        } catch (Exception e) {
            return null;
        }
    }
}
