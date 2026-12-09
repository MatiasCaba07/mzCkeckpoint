package com.mzcheckpoint;

import java.util.ArrayDeque;

/**
 * The rules that decide WHICH checkpoint a respawn goes back to. Kept free of Minecraft classes so they can be
 * tested on their own (see CheckpointPolicyTest in the delivery notes).
 *
 * - A normal death goes back to the newest checkpoint and leaves the history alone (nothing is consumed).
 * - A death loop (DeathLog.LOOP_DEATHS deaths inside DeathLog.LOOP_WINDOW_MS) means the newest checkpoint is a
 *   trap, so it is dropped and the respawn goes one checkpoint further back. Each new loop steps back once more,
 *   as many times as needed, until only the oldest retained checkpoint is left: that one is never dropped, so
 *   there is always somewhere to go back to. The history is NEVER cleared.
 *
 * Dropping the newest checkpoint is not optional: the block journal reverts the world to the start of the
 * target's segment and discards every newer segment, so newer checkpoints could no longer be restored.
 */
final class CheckpointPolicy {
    private CheckpointPolicy() {}

    record Pick<T>(T cp, boolean steppedBack) {}

    /** Appends {@code cp}, keeping at most {@code max} (the oldest ones fall off). */
    static <T> void push(ArrayDeque<T> history, T cp, int max) {
        history.addLast(cp);
        while (history.size() > max) history.pollFirst();
    }

    /** The checkpoint to restore (the history is trimmed on a loop step), or null when there is none. */
    static <T> Pick<T> select(ArrayDeque<T> history, boolean loop) {
        if (history == null || history.isEmpty()) return null;
        boolean stepped = false;
        if (loop && history.size() > 1) {
            history.pollLast();
            stepped = true;
        }
        return new Pick<>(history.peekLast(), stepped);
    }
}
