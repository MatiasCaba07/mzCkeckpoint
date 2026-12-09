package com.mzcheckpoint.client.lifaus;

/** Client fog density 0..1 for this player (no Minecraft imports: the bytecode hook reads it from the render thread). */
public final class LifausFogState {
    private LifausFogState() {}
    public static volatile double density = 0.0;
    /** Set by the hook the first time the renderer actually asks for fog values: proof that the hook is live. */
    public static volatile boolean hookSeen = false;
}
