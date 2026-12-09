package com.mzcheckpoint.leviathan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: look towards (x,y,z) for {@code ticks} ticks (eased in and out), then give the view back. mode 0 = follow the (single) whale, mode 1 = show every whale in turn (stage 5). Only the view is turned; the player keeps control of movement. */
public record IntroCamPayload(int ticks, double x, double y, double z, int mode) implements CustomPacketPayload {
    public static final Type<IntroCamPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "intro_cam"));
    public static final StreamCodec<RegistryFriendlyByteBuf, IntroCamPayload> CODEC = StreamCodec.of(
        (b, p) -> { b.writeVarInt(Math.max(1, Math.min(400, p.ticks()))); b.writeDouble(p.x()); b.writeDouble(p.y()); b.writeDouble(p.z()); b.writeVarInt(p.mode()); },
        b -> new IntroCamPayload(Math.max(1, Math.min(400, b.readVarInt())), b.readDouble(), b.readDouble(), b.readDouble(), b.readVarInt()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
