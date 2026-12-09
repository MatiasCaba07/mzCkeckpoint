package com.mzcheckpoint.leviathan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Stage 6 packets. The server decides everything (state, QTE start, result); the client only draws, animates the carry and reports key presses. */
public final class RidePackets {
    private RidePackets() {}
    private static Identifier ident(String p) { return Identifier.fromNamespaceAndPath("mzcheckpoint", p); }

    /** Server -> one client: this player is (on) / is no longer (off) on the whale's back. {@code climb} = play the 14-tick climb first. */
    public record State(int whaleId, boolean on, boolean climb) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(ident("ride_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.whaleId()); b.writeBoolean(p.on()); b.writeBoolean(p.climb()); }, b -> new State(b.readVarInt(), b.readBoolean(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server -> one client: shows a QTE ({@code kind} < 0 hides it). kind: 0 jump, 1 left, 2 right, 3 sneak, 4 sprint. */
    public record Qte(int id, int kind, int need, int window) implements CustomPacketPayload {
        public static final Type<Qte> TYPE = new Type<>(ident("ride_qte"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Qte> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id()); b.writeVarInt(p.kind() + 1); b.writeVarInt(p.need()); b.writeVarInt(p.window()); }, b -> new Qte(b.readVarInt(), b.readVarInt() - 1, b.readVarInt(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client -> server: the key of the active QTE was pressed. The server checks the id against THAT player's own QTE. */
    public record Press(int id) implements CustomPacketPayload {
        public static final Type<Press> TYPE = new Type<>(ident("ride_press"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Press> CODEC = StreamCodec.of((b, p) -> b.writeVarInt(p.id()), b -> new Press(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
