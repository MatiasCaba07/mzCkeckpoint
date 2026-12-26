package com.mzcheckpoint.encyclopedia;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> that player only: the discovered ids. {@code open} = open the screen; {@code unlocked} = the id just discovered ("" if none, for the unlock effect). */
public record EncyclopediaPayload(boolean open, String unlocked, List<String> found) implements CustomPacketPayload {
    public static final Type<EncyclopediaPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "encyclopedia"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EncyclopediaPayload> CODEC = StreamCodec.of(
        (buf, p) -> { buf.writeBoolean(p.open()); buf.writeUtf(p.unlocked(), 96); buf.writeVarInt(p.found().size()); for (String s : p.found()) buf.writeUtf(s, 96); },
        buf -> { boolean o = buf.readBoolean(); String u = buf.readUtf(96); int n = Math.min(4096, buf.readVarInt()); List<String> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(buf.readUtf(96)); return new EncyclopediaPayload(o, u, l); });
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
