package com.mzcheckpoint.witch;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> that player only: the Witch's hand rises now, for {@code ticks} ticks (M2). */
public record PresencePayload(int ticks) implements CustomPacketPayload {
    public static final Type<PresencePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "witch_presence"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PresencePayload> CODEC = StreamCodec.of(
        (b, p) -> b.writeVarInt(p.ticks()), b -> new PresencePayload(Math.max(1, Math.min(200, b.readVarInt()))));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
