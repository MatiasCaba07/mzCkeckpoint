package com.mzcheckpoint.memory;

/** How a cycle ended. Persisted by name: never rename a constant. */
public enum CycleResult {
    OPEN,    // still running
    DEATH,   // the player died (normal way to end a cycle)
    RESET;   // closed defensively because a new cycle began while it was still open

    public static CycleResult parse(String s) {
        for (CycleResult r : values()) if (r.name().equals(s)) return r;
        return OPEN;
    }
}
