package com.mzcheckpoint.lifaus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: the mist density this player should see, as a whole percent 0..100 (see {@link LifausFog}). Per player, never global. */
public record LifausFogPayload(int percent) implements CustomPacketPayload {

    public static final Type<LifausFogPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "lifaus_fog"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LifausFogPayload> CODEC =
        StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(Math.max(0, Math.min(100, payload.percent()))),
            buf -> new LifausFogPayload(Math.max(0, Math.min(100, buf.readVarInt())))
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
