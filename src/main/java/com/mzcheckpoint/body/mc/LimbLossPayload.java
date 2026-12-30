package com.mzcheckpoint.body.mc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** S2C: a player just lost a limb (BodyPart ordinal) at this position. The owner's client may play the loss scene; the rest only need the entity. */
public record LimbLossPayload(int entityId, int part, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<LimbLossPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "limb_loss"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LimbLossPayload> CODEC = StreamCodec.of(
        (b, p) -> { b.writeVarInt(p.entityId()); b.writeVarInt(p.part()); b.writeDouble(p.x()); b.writeDouble(p.y()); b.writeDouble(p.z()); },
        b -> new LimbLossPayload(b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
