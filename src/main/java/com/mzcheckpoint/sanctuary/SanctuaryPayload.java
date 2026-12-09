package com.mzcheckpoint.sanctuary;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: the text form of a {@link SanctuarySnapshot}. Receiving it opens the Sanctuary screen. */
public record SanctuaryPayload(String text) implements CustomPacketPayload {

    public static final Type<SanctuaryPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "sanctuary"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SanctuaryPayload> CODEC =
        StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.text(), 32767),
            buf -> new SanctuaryPayload(buf.readUtf(32767))
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
