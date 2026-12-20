package com.mzcheckpoint.echidna;

import java.util.LinkedHashMap;
import java.util.Map;

/** Real duration (ticks, rounded up) of every Echidna voice clip, measured from the converted OGG files. Pure Java (used by the dialogue timing and EchidnaSim). */
public final class VoiceTimings {
    private VoiceTimings() {}

    /** Silence after a spoken line before the next beat starts (ticks). */
    public static final int GAP_TICKS = 5;
    /**
     * Lines whose text carries a dynamic value ({n}, deaths, cause, divergences) were recorded with that value left out, so subtitle and audio would not match.
     * While false they stay text-only. Set to true only after the clips are checked by ear and the subtitles adapted.
     */
    public static final boolean PLAY_DYNAMIC = true;

    /** Clips used by the tea ceremony (sounds/echidna/ceremony/). */
    public static final Map<String, Integer> CEREMONY = new LinkedHashMap<>();
    /** Lines of the player's character (sounds/player/), played for that player only when he picks a menu option. */
    public static final Map<String, Integer> PLAYER = new LinkedHashMap<>();
    /** Clips prepared for features that do not exist yet (sounds/echidna/future/): NOT played by anything. */
    public static final Map<String, Integer> FUTURE = new LinkedHashMap<>();
    static {
        PLAYER.put("who", 229);
        PLAYER.put("why", 137);
        PLAYER.put("scent", 173);
        PLAYER.put("death", 170);
        PLAYER.put("death_again", 202);
        PLAYER.put("trials", 154);
        PLAYER.put("closing", 175);
        PLAYER.put("wake", 158);
        PLAYER.put("leave_early", 128);
        PLAYER.put("say_pour", 79);
        PLAYER.put("say_intro", 107);
        PLAYER.put("say_who_a", 84);
        PLAYER.put("say_who_b", 91);
        PLAYER.put("say_why_a", 72);
        PLAYER.put("say_why_b", 85);
        PLAYER.put("say_scent", 76);
        PLAYER.put("say_death_none", 100);
        PLAYER.put("say_death_a", 86);
        PLAYER.put("say_death_b", 64);
        PLAYER.put("say_trials_a", 70);
        PLAYER.put("say_trials_b", 64);
        Map<String, Integer> t = CEREMONY;
        t.put("react_who_again", 62);
        t.put("react_who", 45);
        t.put("react_why_again", 83);
        t.put("react_why", 71);
        t.put("react_scent_again", 119);
        t.put("react_scent", 85);
        t.put("react_death_again", 103);
        t.put("react_death_none", 74);
        t.put("react_death", 101);
        t.put("react_trials_again", 106);
        t.put("react_trials", 96);
        t.put("react_closing", 90);
        t.put("react_leave", 82);
        t.put("react_wake", 78);
        t.put("nudge_01", 96);
        t.put("nudge_02", 108);
        t.put("nudge_03", 123);
        t.put("inter_who", 39);
        t.put("inter_why", 44);
        t.put("inter_intro", 51);
        t.put("inter_scent", 59);
        t.put("inter_death", 51);
        t.put("wake_01", 58);
        t.put("closing_01", 120);
        t.put("closing_02", 112);
        t.put("death_01", 121);
        t.put("death_02", 80);
        t.put("death_03", 179);
        t.put("death_04", 167);
        t.put("death_05", 174);
        t.put("death_06", 140);
        t.put("death_07", 139);
        t.put("dismount_note_01", 138);
        t.put("dismount_note_02", 52);
        t.put("greet_first_01", 35);
        t.put("greet_first_02", 122);
        t.put("greet_first_03", 76);
        t.put("greet_return_01", 24);
        t.put("greet_return_02", 112);
        t.put("intro_01", 63);
        t.put("intro_02", 144);
        t.put("intro_03", 83);
        t.put("intro_04", 194);
        t.put("invite_01", 80);
        t.put("leave_early_01", 53);
        t.put("leave_early_02", 91);
        t.put("pour_02", 92);
        t.put("pour_01", 115);
        t.put("scent_01", 106);
        t.put("scent_02", 141);
        t.put("scent_03", 108);
        t.put("scent_04", 135);
        t.put("scent_05", 149);
        t.put("scent_06", 103);
        t.put("trials_01", 68);
        t.put("trials_02", 168);
        t.put("trials_03", 83);
        t.put("trials_04", 98);
        t.put("welcome_back_01", 43);
        t.put("welcome_back_02", 76);
        t.put("welcome_back_03", 120);
        t.put("welcome_back_04", 121);
        t.put("who_01", 125);
        t.put("who_02", 164);
        t.put("who_03", 164);
        t.put("who_repeat_01", 112);
        t.put("who_repeat_02", 79);
        t.put("why_01", 136);
        t.put("why_02", 122);
        t.put("why_03", 121);
        t.put("why_repeat_01", 105);
        t = FUTURE;
        t.put("deaths_01", 129);
        t.put("deaths_06", 190);
        t.put("farewell_01", 128);
        t.put("greeting_01", 148);
        t.put("greeting_02", 172);
        t.put("mabeasts_01", 160);
        t.put("secret_01", 148);
        t.put("tea_01", 132);
        t.put("tea_03", 167);
        t.put("witch_01", 121);
    }

    public static int ticks(String clip) { Integer v = CEREMONY.get(clip); return v == null ? 0 : v; }
}
