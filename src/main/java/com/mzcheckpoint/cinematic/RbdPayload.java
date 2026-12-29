package com.mzcheckpoint.cinematic;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** S2C: you died and will return. {@code fromYaw}: direction of the damage relative to where the player was looking. {@code category}: DeathScene.Category ordinal. */
public record RbdPayload(int tier, int cause, float fromYaw, int category) implements CustomPacketPayload {
    public static final Type<RbdPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "rbd"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RbdPayload> CODEC = StreamCodec.of(
            (b, p) -> { b.writeVarInt(p.tier()); b.writeVarInt(p.cause()); b.writeFloat(p.fromYaw()); b.writeVarInt(p.category()); },
            b -> new RbdPayload(b.readVarInt(), b.readVarInt(), b.readFloat(), b.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
