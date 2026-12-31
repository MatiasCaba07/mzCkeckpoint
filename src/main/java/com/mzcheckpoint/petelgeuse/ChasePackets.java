package com.mzcheckpoint.petelgeuse;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Paquetes de la huida. El servidor decide todo; el cliente mueve a su jugador, dibuja y avisa que tecla se pulso. */
public final class ChasePackets {
    private ChasePackets() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> channel(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", path));
    }

    /** Recorrido (x, y, z por punto). */
    public record Start(double[] points) implements CustomPacketPayload {
        public static final Type<Start> TYPE = channel("petel_chase_start");
        public static final StreamCodec<RegistryFriendlyByteBuf, Start> CODEC = StreamCodec.of(
            (b, p) -> { b.writeVarInt(p.points().length); for (double d : p.points()) b.writeDouble(d); },
            b -> { double[] d = new double[b.readVarInt()]; for (int i = 0; i < d.length; i++) d[i] = b.readDouble(); return new Start(d); });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** mode: 0 fin, 1 huida, 2 lanzamiento del evangelio. lane = separacion lateral de este jugador. */
    public record Sync(int mode, float s, float speed, float lane, int bossId) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = channel("petel_chase_sync");
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of(
            (b, p) -> { b.writeByte(p.mode()); b.writeFloat(p.s()); b.writeFloat(p.speed()); b.writeFloat(p.lane()); b.writeVarInt(p.bossId()); },
            b -> new Sync(b.readByte(), b.readFloat(), b.readFloat(), b.readFloat(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** kind: 0 saltar, 1 izquierda, 2 derecha, 3 agacharse. */
    public record Qte(int id, int kind, int window, String text) implements CustomPacketPayload {
        public static final Type<Qte> TYPE = channel("petel_chase_qte");
        public static final StreamCodec<RegistryFriendlyByteBuf, Qte> CODEC = StreamCodec.of(
            (b, p) -> { b.writeVarInt(p.id()); b.writeByte(p.kind()); b.writeVarInt(p.window()); b.writeUtf(p.text()); },
            b -> new Qte(b.readVarInt(), b.readByte(), b.readVarInt(), b.readUtf()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Cliente -> servidor: la primera tecla de QTE que se pulso. */
    public record Press(int id, int kind) implements CustomPacketPayload {
        public static final Type<Press> TYPE = channel("petel_chase_press");
        public static final StreamCodec<RegistryFriendlyByteBuf, Press> CODEC = StreamCodec.of(
            (b, p) -> { b.writeVarInt(p.id()); b.writeByte(p.kind()); }, b -> new Press(b.readVarInt(), b.readByte()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
