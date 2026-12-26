package com.mzcheckpoint.weapon.flail;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class FlailPackets {
    private FlailPackets() {}

    /** Client to server: attack. {@code spin} when sneaking. */
    public record Swing(boolean spin) implements CustomPacketPayload {
        public static final Type<Swing> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "flail_swing"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Swing> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, Swing::spin, Swing::new).cast();
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to clients: a swing started (or a turn was queued). */
    public record Started(int owner, boolean spin) implements CustomPacketPayload {
        public static final Type<Started> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "flail_started"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Started> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.owner); b.writeBoolean(p.spin); }, b -> new Started(b.readVarInt(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to clients: where the head is while it swings. */
    public record Head(int owner, double x, double y, double z, double vx, double vy, double vz) implements CustomPacketPayload {
        public static final Type<Head> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "flail_head"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Head> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.owner); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
                    b.writeDouble(p.vx); b.writeDouble(p.vy); b.writeDouble(p.vz); },
                b -> new Head(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
