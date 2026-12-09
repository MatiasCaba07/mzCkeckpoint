package com.mzcheckpoint.memory;

/** Kinds of things the player can remember between cycles. Persisted by name: never rename a constant. */
public enum MemoryType {
    PLACE,      // biome / dimension / landmark the player has been to
    CREATURE,   // something the player met (usually what killed them)
    DEATH,      // a way of dying
    EVENT,      // something that happened (reserved for stages 3-7)
    DECISION,   // a choice taken at a divergence point (reserved for stage 4)
    ITEM;       // an important object or its location (reserved for later)

    public static MemoryType parse(String s) {
        for (MemoryType t : values()) if (t.name().equals(s)) return t;
        return null;
    }
}
