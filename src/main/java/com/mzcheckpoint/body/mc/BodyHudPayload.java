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
public record BodyHudPayload(int[] hp10, int[] max10, int lostMask, int aidMask, int pain, int adrenaline, int morphineTicks, int flags, int addiction) implements CustomPacketPayload {
    public static final Type<BodyHudPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_hud"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BodyHudPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            for (int i = 0; i < BodyPart.COUNT; i++) buf.writeVarInt(p.hp10()[i]);
            for (int i = 0; i < BodyPart.COUNT; i++) buf.writeVarInt(p.max10()[i]);
            buf.writeVarInt(p.lostMask()); buf.writeVarInt(p.aidMask());
            buf.writeVarInt(p.pain()); buf.writeVarInt(p.adrenaline()); buf.writeVarInt(p.morphineTicks()); buf.writeVarInt(p.flags()); buf.writeVarInt(p.addiction());
        },
        buf -> {
            int[] hp = new int[BodyPart.COUNT], mx = new int[BodyPart.COUNT];
            for (int i = 0; i < BodyPart.COUNT; i++) hp[i] = buf.readVarInt();
            for (int i = 0; i < BodyPart.COUNT; i++) mx[i] = buf.readVarInt();
            return new BodyHudPayload(hp, mx, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        });

    /** flags: bit 0 analgésico activo; bits 1-5 síntomas de abstinencia (MedState.EP_*, desplazados 1); bit 6 adicción subiendo; bit 7 subiendo mucho; bit 8 bajando. */
    public static BodyHudPayload of(BodyState s) { return of(s, 0, 0, 0, 0, 0); }

    public static BodyHudPayload of(BodyState s, int pain, int adrenaline, int morphineTicks, int flags, int addiction) {
        int[] hp = new int[BodyPart.COUNT], mx = new int[BodyPart.COUNT];
        int lost = 0, aid = 0;
        for (BodyPart p : BodyPart.all()) {
            int i = p.ordinal();
            hp[i] = (int) Math.round(s.health(p) * 10.0);
            mx[i] = (int) Math.round(s.maxHealth(p) * 10.0);
            if (s.isLost(p)) lost |= 1 << i;
            if (s.aid(p) != BodyState.Aid.NONE) aid |= 1 << i;
        }
        return new BodyHudPayload(hp, mx, lost, aid, pain, adrenaline, morphineTicks, flags, addiction);
    }

    public boolean sameAs(BodyHudPayload o) {
        return o != null && lostMask == o.lostMask && aidMask == o.aidMask && pain == o.pain && adrenaline == o.adrenaline && flags == o.flags && addiction == o.addiction && morphineTicks / 20 == o.morphineTicks / 20 && Arrays.equals(hp10, o.hp10) && Arrays.equals(max10, o.max10);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
