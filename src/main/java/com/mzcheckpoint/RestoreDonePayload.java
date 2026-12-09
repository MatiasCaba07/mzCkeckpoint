package com.mzcheckpoint;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RestoreDonePayload(boolean success) implements CustomPacketPayload {

    public static final Type<RestoreDonePayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "restore_done"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RestoreDonePayload> CODEC =
        StreamCodec.of(
            (buf, payload) -> buf.writeBoolean(payload.success()),
            buf -> new RestoreDonePayload(buf.readBoolean())
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
