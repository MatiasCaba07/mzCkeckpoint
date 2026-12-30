package com.mzcheckpoint.body.mc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Which body parts of a player are lost, so every client can draw them (see BodyMask). Only sent to clients that can receive it. */
public record BodySyncPayload(int entityId, int lostMask) implements CustomPacketPayload {
    public static final Type<BodySyncPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BodySyncPayload> CODEC = StreamCodec.of(
        (buf, p) -> { buf.writeVarInt(p.entityId()); buf.writeVarInt(p.lostMask()); },
        buf -> new BodySyncPayload(buf.readVarInt(), buf.readVarInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
