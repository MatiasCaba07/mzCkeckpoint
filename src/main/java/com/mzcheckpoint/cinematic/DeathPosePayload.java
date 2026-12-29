package com.mzcheckpoint.cinematic;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** S2C to the dying player and everybody tracking him: the pose his body takes (see DeathScene.POSE_*), so all clients draw the same death. */
public record DeathPosePayload(int entityId, int pose) implements CustomPacketPayload {
    public static final Type<DeathPosePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "death_pose"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DeathPosePayload> CODEC = StreamCodec.of(
            (b, p) -> { b.writeVarInt(p.entityId()); b.writeVarInt(p.pose()); },
            b -> new DeathPosePayload(b.readVarInt(), b.readVarInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
