package com.mzcheckpoint.cult;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: what to show in the reading screen. {@code body} = pages joined by U+0001; {@code kind} = item id (decides the cover). */
public record GospelPayload(String kind, String title, String body) implements CustomPacketPayload {
    public static final Type<GospelPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "gospel"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GospelPayload> CODEC = StreamCodec.of(
        (buf, p) -> { buf.writeUtf(p.kind(), 64); buf.writeUtf(p.title(), 128); buf.writeUtf(p.body(), 30000); },
        buf -> new GospelPayload(buf.readUtf(64), buf.readUtf(128), buf.readUtf(30000)));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
