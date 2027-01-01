package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.List;

/**
 * Reparte el daño de un golpe entre partes del cuerpo (§4). Determinista: no hay azar. El mismo golpe da siempre el
 * mismo reparto. Los pesos de las fuentes de daño sin punto de impacto son una tabla fija por tipo (provisional).
 */
public final class DamageLocalizer {
    private DamageLocalizer() {}

    public enum Kind { MELEE, PROJECTILE, FALL, EXPLOSION, FIRE, DROWN, POISON, MAGIC, OTHER }

    public record Hit(BodyPart part, double amount) {}

    /**
     * @param heightFrac punto de impacto sobre la altura del jugador, 0 = pies, 1 = coronilla (solo cuerpo a cuerpo y proyectil)
     * @param lateral    desplazamiento lateral del impacto respecto del eje del cuerpo: negativo izquierda, positivo derecha,
     *                   en [-1, 1] (±1 = borde del cuerpo)
     * @param exposed    partes expuestas a una explosión (null = todas); las ocultas no reciben daño
     */
    public static List<Hit> localize(BodyBalance bal, Kind kind, double amount, double heightFrac, double lateral, boolean[] exposed) {
        List<Hit> out = new ArrayList<>();
        if (!(amount > 0) || Double.isNaN(amount) || Double.isInfinite(amount)) return out;
        double a = amount * bal.damageScale();
        switch (kind) {
            case MELEE:
            case PROJECTILE:
                out.add(new Hit(pointHit(bal, heightFrac, lateral), a));
                break;
            case FALL:
                // caída: pies 60 %, piernas 40 %, repartido por igual entre los dos lados
                add(out, BodyPart.FOOT_L, a * 0.30); add(out, BodyPart.FOOT_R, a * 0.30);
                add(out, BodyPart.LEG_L, a * 0.20); add(out, BodyPart.LEG_R, a * 0.20);
                break;
            case EXPLOSION:
                explosion(out, a, exposed);
                break;
            case FIRE:
                table(out, a, new double[] {0.05, 0.25, 0.05, 0.05, 0.20, 0.20, 0.10, 0.10});
                break;
            case DROWN:
                add(out, BodyPart.HEAD, a);
                break;
            case POISON:
                add(out, BodyPart.TORSO, a);
                break;
            case MAGIC:
                table(out, a, new double[] {0.20, 0.40, 0.10, 0.10, 0.05, 0.05, 0.05, 0.05});
                break;
            default:
                add(out, BodyPart.TORSO, a);
        }
        return out;
    }

    /** Parte alcanzada por un golpe puntual. */
    public static BodyPart pointHit(BodyBalance bal, double heightFrac, double lateral) {
        double h = Math.max(0, Math.min(1, Double.isNaN(heightFrac) ? 0.5 : heightFrac));
        double lat = Double.isNaN(lateral) ? 0 : Math.max(-1, Math.min(1, lateral));
        boolean right = lat >= 0;
        if (h >= bal.zoneHeadMin()) return BodyPart.HEAD;
        if (h >= bal.zoneTorsoMin()) {
            if (Math.abs(lat) >= bal.zoneArmSide()) return right ? BodyPart.ARM_R : BodyPart.ARM_L;
            return BodyPart.TORSO;
        }
        if (h >= bal.zoneLegMin()) return right ? BodyPart.LEG_R : BodyPart.LEG_L;
        return right ? BodyPart.FOOT_R : BodyPart.FOOT_L;
    }

    private static void explosion(List<Hit> out, double a, boolean[] exposed) {
        double wsum = 0;
        double[] w = {1, 2, 1, 1, 1.5, 1.5, 1, 1};   // el torso pesa más; los pies y manos menos
        for (int i = 0; i < 8; i++) if (exposed == null || exposed[i]) wsum += w[i];
        if (wsum <= 0) return;
        for (int i = 0; i < 8; i++) if (exposed == null || exposed[i]) add(out, BodyPart.all()[i], a * w[i] / wsum);
    }

    private static void table(List<Hit> out, double a, double[] weights) {
        for (int i = 0; i < 8; i++) add(out, BodyPart.all()[i], a * weights[i]);
    }

    private static void add(List<Hit> out, BodyPart p, double amount) { if (amount > 0) out.add(new Hit(p, amount)); }
}
