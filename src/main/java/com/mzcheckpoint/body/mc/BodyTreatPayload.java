package com.mzcheckpoint.body.mc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** El jugador eligió en la pantalla del cuerpo una parte para tratar con la venda o la curita que tiene en la mano principal (cliente → servidor). */
public record BodyTreatPayload(int part) implements CustomPacketPayload {
    public static final Type<BodyTreatPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_treat"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BodyTreatPayload> CODEC = StreamCodec.of((buf, p) -> buf.writeVarInt(p.part()), buf -> new BodyTreatPayload(buf.readVarInt()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
