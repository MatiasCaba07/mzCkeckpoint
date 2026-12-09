package com.mzcheckpoint.map;

/** Pure rules of the base world (template) system. */
public final class MapRules {
    private MapRules() {}

    /** Version of the one-time preparation. Raise it only together with an explicit, non destructive migration step. */
    public static final int MIGRATION = 3;

    /** A world is a Re:Zero world only if the installer left the template marker in it. Other worlds are never touched. */
    public static boolean active(boolean templateMarker) { return templateMarker; }

    /** The preparation runs once per world: never again once the stored version is current (Return by Death never clears it). */
    public static boolean needsInit(boolean templateMarker, int storedVersion) { return templateMarker && storedVersion < MIGRATION; }
}
