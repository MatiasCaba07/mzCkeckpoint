package com.mzcheckpoint.client.encyclopedia;

/** Animation timings of the Encyclopedia screen, in milliseconds (all configurable here; the opening is short and can be skipped with a click). */
public final class EncyclopediaConfig {
    private EncyclopediaConfig() { }
    public static int openMs = 450;          // the book opens (panel grows + fades in)
    public static int coverHoldMs = 1300;    // cover stays this long before the categories appear on their own (a click skips it)
    public static int cardInMs = 320;        // each category card slides/fades in
    public static int cardStaggerMs = 80;    // delay between cards
    public static int pageMs = 260;          // page / category change slide
    public static int unlockGlowMs = 2200;   // golden glow on a just-discovered entry
    public static boolean particles = true;  // discreet floating motes
}
