package com.mzcheckpoint.body;

/** Hecho producido por {@link BodyState}; quien lo recibe (el servidor) aplica las consecuencias en el juego. */
public record BodyEvent(Type type, BodyPart part, Cause cause) {
    /** DISABLED: la parte llegó a 0 y quedó inutilizada; LOSS_CONFIRMED: la parte fue destruida; FATAL: muerte por el cuerpo; DOWNED: cabeza o torso a 0 y el cuerpo queda derribado (inconsciente) en vez de morir. */
    public enum Type { DISABLED, LOSS_CONFIRMED, FATAL, DOWNED }
    public enum Cause { NONE, VITAL_PART, BOTH_ARMS, BOTH_LEGS, DOWN_EXPIRED, EXECUTED, GAVE_UP }

    public static BodyEvent disabled(BodyPart p) { return new BodyEvent(Type.DISABLED, p, Cause.NONE); }
    public static BodyEvent loss(BodyPart p) { return new BodyEvent(Type.LOSS_CONFIRMED, p, Cause.NONE); }
    public static BodyEvent downed(BodyPart p) { return new BodyEvent(Type.DOWNED, p, Cause.NONE); }
    public static BodyEvent fatal(BodyPart p, Cause c) { return new BodyEvent(Type.FATAL, p, c); }
}
