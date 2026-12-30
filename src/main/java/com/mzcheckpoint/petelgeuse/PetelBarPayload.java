package com.mzcheckpoint.petelgeuse;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Servidor -> cliente: estado de la barra de Petelgeuse. La vida (0..1) es la real de la entidad; el cliente solo la dibuja.
 * flags: 1 = expuesto, 2 = derrotado. show=false la oculta.
 */
public record PetelBarPayload(float progress, int phase, int flags, boolean show) implements CustomPacketPayload {
    public static final int EXPOSED = 1, DEFEATED = 2;
    public static final Type<PetelBarPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "petel_bar"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PetelBarPayload> CODEC = StreamCodec.of(
        (b, p) -> { b.writeFloat(p.progress()); b.writeByte(p.phase()); b.writeByte(p.flags()); b.writeBoolean(p.show()); },
        b -> new PetelBarPayload(Math.max(0f, Math.min(1f, b.readFloat())), Math.max(1, Math.min(3, b.readByte())), b.readByte(), b.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
