package com.mzcheckpoint.body;

/** Hecho producido por {@link BodyState}; quien lo recibe (el servidor) aplica las consecuencias en el juego. */
public record BodyEvent(Type type, BodyPart part, Cause cause) {
    public enum Type { WINDOW_OPENED, EMERGENCY_TREATED, LOSS_CONFIRMED, FATAL }
    public enum Cause { NONE, VITAL_PART, BLEEDING, BOTH_ARMS, BOTH_LEGS }

    public static BodyEvent window(BodyPart p) { return new BodyEvent(Type.WINDOW_OPENED, p, Cause.NONE); }
    public static BodyEvent treated(BodyPart p) { return new BodyEvent(Type.EMERGENCY_TREATED, p, Cause.NONE); }
    public static BodyEvent loss(BodyPart p) { return new BodyEvent(Type.LOSS_CONFIRMED, p, Cause.NONE); }
    public static BodyEvent fatal(BodyPart p, Cause c) { return new BodyEvent(Type.FATAL, p, c); }
}
