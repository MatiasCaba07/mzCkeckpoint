package com.mzcheckpoint.barrier;

import java.util.Random;

import com.mzcheckpoint.realm.RealmRules.Phase;

/** What the forest shows a player, by THEIR phase (pure). Subtle early, clearer later; never a marker or an arrow. */
public final class SignsModel {
    private SignsModel() {}

    public enum Sign { WHISPER, ASH, DRIFT, HINT_TEXT }

    /** Ticks until the next ambient sign; -1 = never (phase NONE). */
    public static int delayTicks(Phase p, Random r) {
        return switch (p) {
            case NONE -> -1;
            case SIGNS -> 2400 + r.nextInt(2400);
            case HINTS -> 1200 + r.nextInt(1200);
            case REACTION -> 600 + r.nextInt(600);
            case WORTHY -> 1800 + r.nextInt(1800);
        };
    }

    /** Which sign. DRIFT (ash leaning towards the Sanctuary) only from HINTS and only when far from it. */
    public static Sign pick(Phase p, double distToCenter, boolean hintGivenRecently, Random r) {
        if (p == Phase.NONE) return null;
        double x = r.nextDouble();
        boolean far = distToCenter > 120.0;
        if (p == Phase.SIGNS) return x < 0.5 ? Sign.WHISPER : Sign.ASH;
        if (p == Phase.WORTHY) return x < 0.4 ? Sign.WHISPER : Sign.ASH;
        if (far && x < 0.45) return Sign.DRIFT;
        if (far && !hintGivenRecently && x < 0.6) return Sign.HINT_TEXT;
        return x < 0.8 ? Sign.ASH : Sign.WHISPER;
    }

    /** How strongly the barrier shimmers near the player: 0 none, 1 faint, 2 clear, 3 calm-welcoming (WORTHY). */
    public static int shimmer(Phase p, double distToEdge) {
        double d = Math.abs(distToEdge);
        return switch (p) {
            case NONE -> 0;
            case SIGNS -> d < 6.0 ? 1 : 0;
            case HINTS -> d < 16.0 ? 1 : 0;
            case REACTION -> d < 40.0 ? 2 : 0;
            case WORTHY -> d < 24.0 ? 3 : 0;
        };
    }

    /** 0..1 volume of the whisper, rising with the phase. */
    public static float whisperVolume(Phase p) {
        return switch (p) { case NONE -> 0f; case SIGNS -> 0.15f; case HINTS -> 0.25f; case REACTION -> 0.4f; case WORTHY -> 0.2f; };
    }

    public static String distanceWord(double d) { return d > 1500 ? "muy lejos" : d > 500 ? "lejos" : "cerca"; }
}
