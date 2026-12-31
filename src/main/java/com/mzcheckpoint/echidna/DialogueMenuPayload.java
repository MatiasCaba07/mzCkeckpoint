package com.mzcheckpoint.echidna;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server -> client: the options of Echidna's conversation, shown as labels that float in the world next to her. An empty list closes the menu.
 * {@code (ax, ay, az)} is where the labels hang (her head); the client picks the side facing the player. The client answers with the command
 * {@code /zerotea pick <id>} (the same one the chat buttons run), so the server logic is unchanged.
 */
public record DialogueMenuPayload(String prompt, List<Entry> options, double ax, double ay, double az, String command) implements CustomPacketPayload {
    /** Echidna's menu: the answer command is {@code /zerotea pick <id>}. */
    public DialogueMenuPayload(String prompt, List<Entry> options, double ax, double ay, double az) {
        this(prompt, options, ax, ay, az, "zerotea pick");
    }

    /**
     * {@code seen}: the player already talked about this topic (shown dimmed). {@code kind}: 0 normal talk (white),
     * 1 main quest (yellow), 2 side quest (light blue).
     */
    public record Entry(String id, String label, boolean seen, int kind) {
        public Entry(String id, String label, boolean seen) { this(id, label, seen, 0); }
    }

    public static final Type<DialogueMenuPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "dialogue_menu"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DialogueMenuPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeUtf(p.prompt(), 200);
            buf.writeVarInt(p.options().size());
            for (Entry e : p.options()) { buf.writeUtf(e.id(), 32); buf.writeUtf(e.label(), 120); buf.writeBoolean(e.seen()); buf.writeByte(e.kind()); }
            buf.writeDouble(p.ax()); buf.writeDouble(p.ay()); buf.writeDouble(p.az());
            buf.writeUtf(p.command(), 64);
        },
        buf -> {
            String prompt = buf.readUtf(200);
            int n = Math.min(16, buf.readVarInt());
            List<Entry> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(new Entry(buf.readUtf(32), buf.readUtf(120), buf.readBoolean(), buf.readByte()));
            return new DialogueMenuPayload(prompt, l, buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readUtf(64));
        });

    public static DialogueMenuPayload close() { return new DialogueMenuPayload("", List.of(), 0, 0, 0); }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
