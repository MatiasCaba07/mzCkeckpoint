package com.mzcheckpoint.npc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Servidor -> cliente: las misiones abiertas del jugador. La principal va primera. */
public record QuestPayload(List<Entry> quests) implements CustomPacketPayload {
    /** {@code located}: si hay un lugar (x, y, z del mundo) al que señalar. */
    public record Entry(String id, boolean main, String title, String goal, boolean located, int x, int y, int z) {}

    public static final Type<QuestPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "quests"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QuestPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.quests().size());
            for (Entry e : p.quests()) {
                buf.writeUtf(e.id(), 64);
                buf.writeBoolean(e.main());
                buf.writeUtf(e.title(), 128);
                buf.writeUtf(e.goal(), 256);
                buf.writeBoolean(e.located());
                buf.writeInt(e.x());
                buf.writeInt(e.y());
                buf.writeInt(e.z());
            }
        },
        buf -> {
            int n = Math.min(buf.readVarInt(), 32);
            List<Entry> out = new ArrayList<>();
            for (int i = 0; i < n; i++)
                out.add(new Entry(buf.readUtf(64), buf.readBoolean(), buf.readUtf(128), buf.readUtf(256), buf.readBoolean(),
                    buf.readInt(), buf.readInt(), buf.readInt()));
            return new QuestPayload(out);
        });

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
