package com.mzcheckpoint.witch;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server -> client: the Witch's scent of THIS player only (never another player's), so the client can show the
 * presence of the Witch's shadow. {@code total} 0..1000, {@code fresh} 0..1000, {@code shielded} = the player is in a
 * place shielded from the Witch of Envy (Echidna's Garden). Only the server decides the values.
 */
public record ScentPayload(int total, int fresh, boolean shielded) implements CustomPacketPayload {
    public static final Type<ScentPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "witch_scent"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScentPayload> CODEC = StreamCodec.of(
        (b, p) -> { b.writeVarInt(clamp(p.total())); b.writeVarInt(clamp(p.fresh())); b.writeBoolean(p.shielded()); },
        b -> new ScentPayload(clamp(b.readVarInt()), clamp(b.readVarInt()), b.readBoolean()));

    private static int clamp(int v) { return Math.max(0, Math.min(ScentModel.MAX, v)); }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
