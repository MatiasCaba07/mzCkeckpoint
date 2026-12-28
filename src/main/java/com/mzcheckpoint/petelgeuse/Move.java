package com.mzcheckpoint.petelgeuse;

/**
 * Orden para UNA mano: preparacion (avisa e interrumpible), golpe (hitbox activa una sola vez por jugador) y recuperacion (interrumpible).
 * angle: grados alrededor del objetivo respecto de la linea jefe-objetivo. spread: distancia del punto de apuntado respecto del jugador.
 */
public record Move(int delay, int hand, Kind kind, int windup, int active, int recover, float damage, float angle, float spread) {
    public enum Kind {
        SWEEP(HandAnim.WINDUP_SIDE, HandAnim.SWEEP), SLAM(HandAnim.WINDUP_DOWN, HandAnim.SLAM), THRUST(HandAnim.WINDUP_FRONT, HandAnim.THRUST),
        PUSH(HandAnim.WINDUP_FRONT, HandAnim.PUSH), GRAB(HandAnim.THREAT, HandAnim.GRAB), CHASE(HandAnim.POINT, HandAnim.CHASE),
        AMBUSH(HandAnim.THREAT, HandAnim.AMBUSH), CROSS(HandAnim.WINDUP_SIDE, HandAnim.CROSS), CRUSH(HandAnim.WINDUP_DOWN, HandAnim.CRUSH),
        ENCIRCLE(HandAnim.APPROACH, HandAnim.ENCIRCLE);

        public final HandAnim wind, act;
        Kind(HandAnim wind, HandAnim act) { this.wind = wind; this.act = act; }
    }
}
