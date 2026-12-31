package com.mzcheckpoint.dialogue;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server -> client: el jugador está conversando. El cliente deja de mover al jugador durante {@code ticks}; el servidor lo
 * renueva mientras dure la charla, así que si algo falla el control vuelve solo. {@code ticks} 0 lo devuelve enseguida.
 * {@code leave}: se puede cortar la charla agachándose.
 */
public record TalkPayload(int ticks, boolean leave) implements CustomPacketPayload {
    public static final Type<TalkPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "talk"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TalkPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.ticks());
            buf.writeBoolean(p.leave());
        },
        buf -> new TalkPayload(buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
