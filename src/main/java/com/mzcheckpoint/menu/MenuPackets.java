package com.mzcheckpoint.menu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The server describes a menu (rows of text with buttons); the client only draws it and reports clicks. */
public final class MenuPackets {
    private MenuPackets() { }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }

    public record Btn(Component label, String action) { }
    public record Row(Component text, List<Btn> buttons) { }

    public record Page(String menu, Component title, List<Component> tabs, int tab, List<Row> rows, List<String> inputs)
            implements CustomPacketPayload {
        public static final Type<Page> TYPE = new Type<>(id("menu_page"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Page> CODEC = StreamCodec.of(Page::write, Page::read);

        private static void text(RegistryFriendlyByteBuf buf, Component c) { ComponentSerialization.STREAM_CODEC.encode(buf, c); }
        private static Component text(RegistryFriendlyByteBuf buf) { return ComponentSerialization.STREAM_CODEC.decode(buf); }

        private static void write(RegistryFriendlyByteBuf buf, Page p) {
            buf.writeUtf(p.menu);
            text(buf, p.title);
            buf.writeVarInt(p.tabs.size());
            for (Component c : p.tabs) text(buf, c);
            buf.writeVarInt(p.tab);
            buf.writeVarInt(p.rows.size());
            for (Row r : p.rows) {
                text(buf, r.text);
                buf.writeVarInt(r.buttons.size());
                for (Btn b : r.buttons) { text(buf, b.label); buf.writeUtf(b.action); }
            }
            buf.writeVarInt(p.inputs.size());
            for (String s : p.inputs) buf.writeUtf(s);
        }

        private static Page read(RegistryFriendlyByteBuf buf) {
            String menu = buf.readUtf();
            Component title = text(buf);
            List<Component> tabs = new ArrayList<>();
            for (int i = 0, n = buf.readVarInt(); i < n; i++) tabs.add(text(buf));
            int tab = buf.readVarInt();
            List<Row> rows = new ArrayList<>();
            for (int i = 0, n = buf.readVarInt(); i < n; i++) {
                Component line = text(buf);
                List<Btn> buttons = new ArrayList<>();
                for (int j = 0, m = buf.readVarInt(); j < m; j++) {
                    Component label = text(buf);
                    buttons.add(new Btn(label, buf.readUtf()));
                }
                rows.add(new Row(line, buttons));
            }
            List<String> inputs = new ArrayList<>();
            for (int i = 0, n = buf.readVarInt(); i < n; i++) inputs.add(buf.readUtf());
            return new Page(menu, title, tabs, tab, rows, inputs);
        }

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Action(String menu, int tab, String action, List<String> inputs) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(id("menu_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of((buf, a) -> {
            buf.writeUtf(a.menu());
            buf.writeVarInt(a.tab());
            buf.writeUtf(a.action());
            buf.writeVarInt(a.inputs().size());
            for (String s : a.inputs()) buf.writeUtf(s);
        }, buf -> {
            String menu = buf.readUtf(32);
            int tab = buf.readVarInt();
            String action = buf.readUtf(128);
            List<String> inputs = new ArrayList<>();
            for (int i = 0, n = Math.min(4, buf.readVarInt()); i < n; i++) inputs.add(buf.readUtf(32));
            return new Action(menu, tab, action, inputs);
        });

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
