package com.mzcheckpoint.explore;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to client: a short camera glance (a few seconds) at a point of the site, played by the existing director engine ({@code direct/}, {@code client/direct/DirectorClient}). */
public record ExploreCinePayload(double x, double y, double z, float seconds) implements CustomPacketPayload {
    public static final Type<ExploreCinePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "explore_cine"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ExploreCinePayload> CODEC = StreamCodec.of(
        (buf, p) -> { buf.writeDouble(p.x()); buf.writeDouble(p.y()); buf.writeDouble(p.z()); buf.writeFloat(p.seconds()); },
        buf -> new ExploreCinePayload(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
