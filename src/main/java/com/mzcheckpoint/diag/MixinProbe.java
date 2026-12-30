package com.mzcheckpoint.diag;

/**
 * Counts how many times each of this feature's mixins actually ran. All of them use {@code require = 0}, so a descriptor that does not match the running version
 * injects nothing and says nothing; a counter that stays at 0 while the situation it covers happens is the only visible sign. Read by the {@code /cuerpodiag} client
 * command and by a one-time warning in the client log (see MixinProbeClient). No Minecraft imports: usable from any side.
 */
public final class MixinProbe {
    private MixinProbe() {}

    public enum Id {
        EXTRACT("LivingEntityRenderer#extractRenderState (máscara, pose de muerte, reacción)", true),
        SUBMIT("LivingEntityRenderer#submit (objeto de la mano)", true),
        MODEL("HumanoidModel#setupAnim (ocultar miembros, poses)", false),
        PLAYER_MODEL("PlayerModel#setupAnim (mangas y pantalones)", false),
        FIRST_PERSON("ItemInHandRenderer#renderHandsWithItems (mano en primera persona)", false),
        DEATH_SCREEN("DeathScreen#render/renderBackground (oculta la pantalla durante la escena)", false),
        POSE("Player#updatePlayerPose (gateo)", true);

        public final String what;
        /** true: it must run constantly once a world is open (any entity / player), so 0 hits after a while means it is NOT applied. */
        public final boolean expectedAlways;
        Id(String what, boolean expectedAlways) { this.what = what; this.expectedAlways = expectedAlways; }
    }

    private static final int[] HITS = new int[Id.values().length];

    public static void hit(Id id) { if (HITS[id.ordinal()] < Integer.MAX_VALUE) HITS[id.ordinal()]++; }
    public static int hits(Id id) { return HITS[id.ordinal()]; }
}
