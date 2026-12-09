package com.mzcheckpoint.memory;

/** One remembered thing. Unique per (type, key) inside a {@link MemoryBook}. */
public final class MemoryEntry {
    public final MemoryType type;
    public final String key;
    public String label;
    public int firstCycle, lastCycle, seen;
    public boolean hasPos;
    public String dim = "";
    public int x, y, z;

    MemoryEntry(MemoryType type, String key, String label) {
        this.type = type;
        this.key = key;
        this.label = label;
    }

    public String id() { return type.name() + ":" + key; }
}
