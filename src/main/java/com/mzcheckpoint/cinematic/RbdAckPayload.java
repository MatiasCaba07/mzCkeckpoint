package com.mzcheckpoint.cinematic;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** C2S: the player has control again (finished, skipped or aborted): the protection can end. */
public record RbdAckPayload(boolean completed) implements CustomPacketPayload {
    public static final Type<RbdAckPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "rbd_ack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RbdAckPayload> CODEC = StreamCodec.of(
            (b, p) -> b.writeBoolean(p.completed()), b -> new RbdAckPayload(b.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
