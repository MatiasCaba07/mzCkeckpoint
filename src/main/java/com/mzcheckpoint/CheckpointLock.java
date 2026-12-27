package com.mzcheckpoint;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * While any reason is active (village attack, boss fight) no checkpoint is created or updated, by any route, and none is
 * removed (a death loop does not step back either). Memory only: a server restart clears it, so whoever owns a reason
 * has to lock again when it resumes its event. No Minecraft imports.
 */
public final class CheckpointLock {
    private CheckpointLock() {}

    private static final Set<String> reasons = new LinkedHashSet<>();

    public static synchronized void lock(String reason) { reasons.add(reason); }
    public static synchronized void unlock(String reason) { reasons.remove(reason); }
    public static synchronized boolean locked() { return !reasons.isEmpty(); }
    public static synchronized void clear() { reasons.clear(); }
}
