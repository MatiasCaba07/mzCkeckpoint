package com.mzcheckpoint.leviathan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: health of the Giant Whale for the custom boss bar (single source: the real entity health; clones/parts never send one) (0..1). {@code show=false} hides it. Only the server decides the value. */
public record LeviathanBarPayload(float progress, boolean show) implements CustomPacketPayload {
    public static final Type<LeviathanBarPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "leviathan_bar"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LeviathanBarPayload> CODEC = StreamCodec.of(
        (b, p) -> { b.writeFloat(Math.max(0F, Math.min(1F, p.progress()))); b.writeBoolean(p.show()); },
        b -> new LeviathanBarPayload(Math.max(0F, Math.min(1F, b.readFloat())), b.readBoolean()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
