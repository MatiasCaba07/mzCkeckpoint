package com.mzcheckpoint.petelgeuse;

/** Animaciones de la mano (nombres del invisible_hand.animation.json). El indice viaja sincronizado. */
public enum HandAnim {
    APPEAR("appear", false), IDLE("idle", true), IDLE_ALT("idle_alt", true), ORBIT("orbit", true), APPROACH("approach", true), RETREAT("retreat", false),
    GRAB("grab", false), HOLD("hold", true), RELEASE("release", false), POINT("point", false), THREAT("threat", false), TURN("turn", false),
    HIT("hit", false), INTERRUPTED("interrupted", false), RECOVER("recover", false), WINDUP_SIDE("windup_side", false), SWEEP("sweep", false),
    WINDUP_DOWN("windup_down", false), SLAM("slam", false), WINDUP_FRONT("windup_front", false), THRUST("thrust", false), PUSH("push", false),
    CROSS("cross", false), CHASE("chase", true), AMBUSH("ambush", false), ENCIRCLE("encircle", true), CRUSH("crush", false), FRENZY("frenzy", true);

    public final String id;
    public final boolean loop;
    HandAnim(String id, boolean loop) { this.id = id; this.loop = loop; }
}
