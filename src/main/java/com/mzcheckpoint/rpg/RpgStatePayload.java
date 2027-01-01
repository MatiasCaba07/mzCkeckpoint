package com.mzcheckpoint.rpg;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Servidor -> cliente: estado RPG del propio jugador. */
public record RpgStatePayload(boolean enabled, int xp, int vigor, int aguante, int fuerza, int skills,
                              int stamina, int maxStamina, int combo) implements CustomPacketPayload {
    public static final Type<RpgStatePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "rpg_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RpgStatePayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeBoolean(p.enabled());
            buf.writeVarInt(p.xp());
            buf.writeVarInt(p.vigor());
            buf.writeVarInt(p.aguante());
            buf.writeVarInt(p.fuerza());
            buf.writeVarInt(p.skills());
            buf.writeVarInt(p.stamina());
            buf.writeVarInt(p.maxStamina());
            buf.writeVarInt(p.combo());
        },
        buf -> new RpgStatePayload(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
