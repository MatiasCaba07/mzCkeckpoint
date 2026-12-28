package com.mzcheckpoint.sloth;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class SlothPackets {
    private SlothPackets() {}

    /** Client to server: buttons held while the hands are out (1 attack, 2 use). */
    public record Input(int buttons) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "sloth_input"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Input::buttons, Input::new).cast();
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server to whoever can see them: state of one player's hands. */
    public record Hands(int owner, boolean active, int variant, float distance, boolean flailing, boolean anchored, boolean grabbing) implements CustomPacketPayload {
        public static final Type<Hands> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "sloth_hands"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Hands> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.owner); b.writeBoolean(p.active); b.writeVarInt(p.variant); b.writeFloat(p.distance);
                    b.writeBoolean(p.flailing); b.writeBoolean(p.anchored); b.writeBoolean(p.grabbing); },
                b -> new Hands(b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readFloat(), b.readBoolean(), b.readBoolean(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
