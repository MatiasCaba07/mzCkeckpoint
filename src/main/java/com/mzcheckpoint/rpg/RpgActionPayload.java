package com.mzcheckpoint.rpg;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Cliente -> servidor: una intención. El servidor decide si se puede.
 * {@code forward}/{@code side} solo se usan al esquivar; {@code index} es la mejora o la casilla del inventario.
 */
public record RpgActionPayload(int action, int index, float forward, float side) implements CustomPacketPayload {
    public static final int DODGE = 0, HEAVY = 1, GUARD = 2, RAISE = 3, LEARN = 4, EQUIP = 5, OFFHAND = 6, UNEQUIP = 7, DROP = 8;

    public static final Type<RpgActionPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "rpg_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RpgActionPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeVarInt(p.action());
            buf.writeVarInt(p.index());
            buf.writeFloat(p.forward());
            buf.writeFloat(p.side());
        },
        buf -> new RpgActionPayload(buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
