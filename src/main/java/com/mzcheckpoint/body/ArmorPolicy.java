package com.mzcheckpoint.body;

/**
 * Política conservadora de equipo (decisión A11): una pieza cuya parte del cuerpo se perdió no se destruye ni se tira:
 * pasa intacta a la bolsa y vuelve cuando el cuerpo se recupera (restauración de Return by Death). El peto NO depende de
 * los brazos. Sin mixin: se evalúa desde el tick del servidor.
 */
public final class ArmorPolicy {
    private ArmorPolicy() {}

    public record Locked(boolean leggings, boolean boots, boolean offhand) {
        public boolean has(BagSource s) {
            switch (s) {
                case ARMOR_LEGGINGS: return leggings;
                case ARMOR_BOOTS: return boots;
                default: return offhand;
            }
        }
    }

    /** @param offhandArm brazo que sostiene la mano secundaria (ARM_L para diestros; ver CAMBIOS: pendiente getMainArm) */
    public static Locked locked(BodyState s, BodyPart offhandArm) {
        boolean legs = s.isLost(BodyPart.LEG_L) || s.isLost(BodyPart.LEG_R);
        boolean feet = s.isLost(BodyPart.FOOT_L) || s.isLost(BodyPart.FOOT_R);
        return new Locked(legs, feet || legs, s.isLost(offhandArm));
    }

    /** Vías cuyo objeto puede volver a usarse: las que ya no están bloqueadas. */
    public static boolean releasable(BagSource s, Locked l) { return !l.has(s); }
}
