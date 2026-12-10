package com.mzcheckpoint.garden;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client -> server: progress of the cinematic. It can only make the server go on EARLIER than its own timeouts, for a session the server
 * itself opened; it never carries a position or a destination. FADED: the screen is black (the server may transfer now);
 * FINISHED: the player is standing again; DECLINED: the client cannot play it (no cinematic, go on at once); ABORTED: the client gave up.
 */
public record GardenCinematicAckPayload(int action) implements CustomPacketPayload {
    public static final int FADED = 0, FINISHED = 1, DECLINED = 2, ABORTED = 3, WHITE = 4;

    public static final Type<GardenCinematicAckPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "garden_cinematic_ack"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GardenCinematicAckPayload> CODEC = StreamCodec.of(
        (buf, p) -> buf.writeByte(p.action()),
        buf -> new GardenCinematicAckPayload(buf.readByte()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
