package com.mzcheckpoint.body.mc;

import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.body.BodyState;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.Arrays;

/**
 * Estado del cuerpo del propio jugador para el indicador de pantalla: vida y vida máxima de cada parte en décimas (orden = BodyPart.ordinal()),
 * máscara de partes perdidas y de partes con una cura en curso. Solo se envía al dueño, y solo cuando algo cambia.
 */
public record BodyHudPayload(int[] hp10, int[] max10, int lostMask, int aidMask) implements CustomPacketPayload {
    public static final Type<BodyHudPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_hud"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BodyHudPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            for (int i = 0; i < BodyPart.COUNT; i++) buf.writeVarInt(p.hp10()[i]);
            for (int i = 0; i < BodyPart.COUNT; i++) buf.writeVarInt(p.max10()[i]);
            buf.writeVarInt(p.lostMask()); buf.writeVarInt(p.aidMask());
        },
        buf -> {
            int[] hp = new int[BodyPart.COUNT], mx = new int[BodyPart.COUNT];
            for (int i = 0; i < BodyPart.COUNT; i++) hp[i] = buf.readVarInt();
            for (int i = 0; i < BodyPart.COUNT; i++) mx[i] = buf.readVarInt();
            return new BodyHudPayload(hp, mx, buf.readVarInt(), buf.readVarInt());
        });

    public static BodyHudPayload of(BodyState s) {
        int[] hp = new int[BodyPart.COUNT], mx = new int[BodyPart.COUNT];
        int lost = 0, aid = 0;
        for (BodyPart p : BodyPart.all()) {
            int i = p.ordinal();
            hp[i] = (int) Math.round(s.health(p) * 10.0);
            mx[i] = (int) Math.round(s.maxHealth(p) * 10.0);
            if (s.isLost(p)) lost |= 1 << i;
            if (s.aid(p) != BodyState.Aid.NONE) aid |= 1 << i;
        }
        return new BodyHudPayload(hp, mx, lost, aid);
    }

    public boolean sameAs(BodyHudPayload o) {
        return o != null && lostMask == o.lostMask && aidMask == o.aidMask && Arrays.equals(hp10, o.hp10) && Arrays.equals(max10, o.max10);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
