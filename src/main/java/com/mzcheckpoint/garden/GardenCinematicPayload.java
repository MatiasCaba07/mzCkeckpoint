package com.mzcheckpoint.garden;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: drives the Garden entry cinematic of ONE player. BEGIN: start; ARRIVED: the player is now in the Garden (yaw/pitch of arrival); CANCEL: give everything back. */
public record GardenCinematicPayload(int action, float yaw, float pitch) implements CustomPacketPayload {
    public static final int BEGIN = 0, ARRIVED = 1, CANCEL = 2, BEGIN_EXIT = 3, EXIT_ARRIVED = 4;

    public static final Type<GardenCinematicPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "garden_cinematic"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GardenCinematicPayload> CODEC = StreamCodec.of(
        (buf, p) -> { buf.writeByte(p.action()); buf.writeFloat(p.yaw()); buf.writeFloat(p.pitch()); },
        buf -> new GardenCinematicPayload(buf.readByte(), buf.readFloat(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
