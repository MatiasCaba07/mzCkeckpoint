package com.mzcheckpoint.power;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class PowerPackets {
    private PowerPackets() {}

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }

    /** Client asks to use the ability in a slot. The server decides whether it happens. */
    public record UseSlot(int slot) implements CustomPacketPayload {
        public static final Type<UseSlot> TYPE = new Type<>(id("power_use"));
        public static final StreamCodec<RegistryFriendlyByteBuf, UseSlot> CODEC =
                StreamCodec.of((buf, p) -> buf.writeVarInt(p.slot()), buf -> new UseSlot(buf.readVarInt()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Slot(String ability, int cooldown) {}
    public record Resource(String name, int current, int max) {}

    /** What the owner's HUD shows. */
    public record Sync(List<Slot> slots, List<Resource> resources) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(id("power_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.slots().size());
            for (Slot s : p.slots()) { buf.writeUtf(s.ability()); buf.writeVarInt(s.cooldown()); }
            buf.writeVarInt(p.resources().size());
            for (Resource r : p.resources()) { buf.writeUtf(r.name()); buf.writeVarInt(r.current()); buf.writeVarInt(r.max()); }
        }, buf -> {
            List<Slot> slots = new ArrayList<>();
            for (int i = 0, n = buf.readVarInt(); i < n; i++) slots.add(new Slot(buf.readUtf(), buf.readVarInt()));
            List<Resource> res = new ArrayList<>();
            for (int i = 0, n = buf.readVarInt(); i < n; i++) res.add(new Resource(buf.readUtf(), buf.readVarInt(), buf.readVarInt()));
            return new Sync(slots, res);
        });

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
