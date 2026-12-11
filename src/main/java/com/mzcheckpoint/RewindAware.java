package com.mzcheckpoint;

/**
 * Optional: a mod entity whose own state (beyond position, health, effects, equipment, name) must come back exactly as
 * it was at the checkpoint when Return by Death restores the world ({@link Rewind}). The state is an immutable object
 * kept in memory only, like the rest of the snapshot. Restored BEFORE health, so health limits that depend on it
 * (e.g. a pack leader's extra health) are already in place.
 */
public interface RewindAware {
    Object rewindState();

    void restoreRewind(Object state);
}
