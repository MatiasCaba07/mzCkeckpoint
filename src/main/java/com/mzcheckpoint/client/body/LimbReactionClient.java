package com.mzcheckpoint.client.body;

import com.mzcheckpoint.body.LimbReaction;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Which players just lost which limb and when (client clock), for every player that is tracked: the reaction pose is drawn for all viewers. */
public final class LimbReactionClient {
    private LimbReactionClient() {}
    private record Entry(int part, long at) {}
    private static final Map<Integer, Entry> ENTRIES = new ConcurrentHashMap<>();

    public static void start(int entityId, int part) { ENTRIES.put(entityId, new Entry(part, System.currentTimeMillis())); }
    public static void clear() { ENTRIES.clear(); }

    /** Progress 0..1 of the reaction of this entity, or -1 when none (expired entries are dropped). */
    public static float progress(int entityId) {
        if (ENTRIES.isEmpty()) return -1f;
        Entry e = ENTRIES.get(entityId);
        if (e == null) return -1f;
        float p = (System.currentTimeMillis() - e.at()) / 1000f / LimbReaction.DURATION_S;
        if (p >= 1f) { ENTRIES.remove(entityId); return -1f; }
        return p;
    }

    public static int part(int entityId) { Entry e = ENTRIES.get(entityId); return e == null ? -1 : e.part(); }
}
