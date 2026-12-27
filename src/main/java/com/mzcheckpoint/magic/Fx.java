package com.mzcheckpoint.magic;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** A visual effect of a spell. Only for the eyes: the server keeps deciding what happens. */
public record Fx(int kind, double x, double y, double z, int entity, float size, int duration) implements CustomPacketPayload {
    public static final int SPIKES = 0, RING = 1, HOLE = 2, WARD = 3, SEAL = 4;

    public static final Type<Fx> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "spell_fx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.of((buf, f) -> {
        buf.writeVarInt(f.kind());
        buf.writeDouble(f.x()); buf.writeDouble(f.y()); buf.writeDouble(f.z());
        buf.writeVarInt(f.entity());
        buf.writeFloat(f.size());
        buf.writeVarInt(f.duration());
    }, buf -> new Fx(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt(), buf.readFloat(), buf.readVarInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /** To everyone near {@code at}. {@code entity} is the id the effect follows, or -1. */
    static void send(ServerLevel level, int kind, Vec3 at, int entity, double size, int duration) {
        Fx fx = new Fx(kind, at.x, at.y, at.z, entity, (float) size, duration);
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(at) < 96 * 96 && ServerPlayNetworking.canSend(p, TYPE)) ServerPlayNetworking.send(p, fx);
    }
}
