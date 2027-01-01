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
public record BodyHudPayload(int[] hp10, int[] max10, int lostMask, int aidMask, int pain, int adrenaline, int morphineTicks, int flags, int addiction, int blood, int bleedMask, int fractureMask, int infectionMask) implements CustomPacketPayload {
    public static final Type<BodyHudPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_hud"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BodyHudPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            for (int i = 0; i < BodyPart.COUNT; i++) buf.writeVarInt(p.hp10()[i]);
            for (int i = 0; i < BodyPart.COUNT; i++) buf.writeVarInt(p.max10()[i]);
            buf.writeVarInt(p.lostMask()); buf.writeVarInt(p.aidMask());
            buf.writeVarInt(p.pain()); buf.writeVarInt(p.adrenaline()); buf.writeVarInt(p.morphineTicks()); buf.writeVarInt(p.flags()); buf.writeVarInt(p.addiction());
            buf.writeVarInt(p.blood()); buf.writeVarInt(p.bleedMask()); buf.writeVarInt(p.fractureMask()); buf.writeVarInt(p.infectionMask());
        },
        buf -> {
            int[] hp = new int[BodyPart.COUNT], mx = new int[BodyPart.COUNT];
            for (int i = 0; i < BodyPart.COUNT; i++) hp[i] = buf.readVarInt();
            for (int i = 0; i < BodyPart.COUNT; i++) mx[i] = buf.readVarInt();
            return new BodyHudPayload(hp, mx, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        });

    /** flags: bit 0 analgésico activo; bit 9 derribado (desde el bit 10, segundos que quedan). pain 0-5, adrenaline 0-3, morphineTicks = resto del analgésico. */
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
        return new BodyHudPayload(hp, mx, lost, aid, pain, adrenaline, morphineTicks, flags, addiction, 100, 0, 0, 0);
    }

    /** Sangre (0-100) y máscaras de partes con sangrado, fractura o infección, del modelo de trauma. */
    public BodyHudPayload withTrauma(int blood, int bleedMask, int fractureMask, int infectionMask) {
        return new BodyHudPayload(hp10, max10, lostMask, aidMask, pain, adrenaline, morphineTicks, flags, addiction, blood, bleedMask, fractureMask, infectionMask);
    }

    public BodyHudPayload withMedical(int pain, int adrenaline, int morphineTicks, int flags) {
        return new BodyHudPayload(hp10, max10, lostMask, aidMask, pain, adrenaline, morphineTicks, flags, addiction, blood, bleedMask, fractureMask, infectionMask);
    }

    public boolean sameAs(BodyHudPayload o) {
        return o != null && lostMask == o.lostMask && aidMask == o.aidMask && pain == o.pain && adrenaline == o.adrenaline && flags == o.flags && addiction == o.addiction && blood == o.blood && bleedMask == o.bleedMask && fractureMask == o.fractureMask && infectionMask == o.infectionMask && morphineTicks / 20 == o.morphineTicks / 20 && Arrays.equals(hp10, o.hp10) && Arrays.equals(max10, o.max10);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
