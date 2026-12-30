package com.mzcheckpoint.petelgeuse;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Servidor -> cliente: cinematica (0 = entrada, 1 = transformacion, 2 = final, 3 = posesión) alrededor de la posicion y orientacion del jefe. */
public record PetelCinePayload(int kind, double x, double y, double z, float yaw) implements CustomPacketPayload {
    public static final Type<PetelCinePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "petel_cine"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PetelCinePayload> CODEC = StreamCodec.of(
        (buf, p) -> { buf.writeByte(p.kind()); buf.writeDouble(p.x()); buf.writeDouble(p.y()); buf.writeDouble(p.z()); buf.writeFloat(p.yaw()); },
        buf -> new PetelCinePayload(buf.readByte(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
