package com.mzcheckpoint.echidna;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: one subtitle line for the dialogues of the Garden (bottom centre). {@code who}: 0 = Echidna, 1 = the player (its name goes in {@code speaker}). */
public record SubtitlePayload(int who, String speaker, String text, int ticks) implements CustomPacketPayload {
    public static final Type<SubtitlePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "subtitle"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SubtitlePayload> CODEC = StreamCodec.of(
        (buf, p) -> { buf.writeByte(p.who()); buf.writeUtf(p.speaker(), 64); buf.writeUtf(p.text(), 400); buf.writeVarInt(p.ticks()); },
        buf -> new SubtitlePayload(buf.readByte(), buf.readUtf(64), buf.readUtf(400), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
