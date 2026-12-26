package com.mzcheckpoint.weapon.whip;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class WhipPackets {
    private WhipPackets() {}

    /** Client to server: lash. {@code sweep} false when sneaking (straight lash). */
    public record Crack(boolean sweep) implements CustomPacketPayload {
        public static final Type<Crack> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "whip_crack"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Crack> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, Crack::sweep, Crack::new).cast();
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to clients: animate the rope of {@code owner}. */
    public record Anim(int owner, int kind, int target, boolean hit, double x, double y, double z) implements CustomPacketPayload {
        public static final int LASH = 0, SWEEP = 1, GRAPPLE = 2;
        public static final Type<Anim> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "whip_anim"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Anim> CODEC = StreamCodec.of(
                (b, a) -> { b.writeVarInt(a.owner); b.writeVarInt(a.kind); b.writeVarInt(a.target); b.writeBoolean(a.hit);
                    b.writeDouble(a.x); b.writeDouble(a.y); b.writeDouble(a.z); },
                b -> new Anim(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readDouble(), b.readDouble(), b.readDouble()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
