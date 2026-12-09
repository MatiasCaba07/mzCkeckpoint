package com.mzcheckpoint.memory;

import java.util.ArrayList;
import java.util.List;

/**
 * What is known about one cycle (= one life, from the moment the player is back at a checkpoint until the next
 * death). It stores facts, never a copy of the world.
 */
public final class CycleRecord {
    public final int id;
    public long startMs, endMs;
    public CycleResult result = CycleResult.OPEN;
    public String startDim = "", endDim = "";
    public int startX, startY, startZ;   // where the cycle began (the checkpoint the player came back to)
    public int endX, endY, endZ;         // where it ended
    public String cause = "";
    public int newMemories;
    public final List<String> events = new ArrayList<>();

    CycleRecord(int id) { this.id = id; }

    public boolean isOpen() { return result == CycleResult.OPEN; }
}
