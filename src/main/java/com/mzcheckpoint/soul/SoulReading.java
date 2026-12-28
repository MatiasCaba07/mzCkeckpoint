package com.mzcheckpoint.soul;

import java.util.Set;

/**
 * Immutable snapshot of what can be perceived about a player's soul right now (server side). It is what dialogue and future systems receive.
 * {@code evidence}: things the player has experienced (not counting conversations). {@code stage}: how far Echidna's investigation got
 * (0..3). {@code choice}: 0 = not answered, 1 = wants to know, 2 = would rather not. {@code fresh}: there is new evidence since she last
 * looked. {@code lookedThisVisit}: she already looked during this tea. {@code blurred}: blurred entries in Od Lagna's record.
 */
public record SoulReading(int evidence, boolean exceptional, int returns, SoulModel.Integrity integrity, SoulModel.OdState od,
                          SoulModel.Gate gate, boolean cursed, boolean factorTouched, Set<SoulModel.Mark> marks, int stage, int choice,
                          boolean fresh, boolean lookedThisVisit, int blurred) {
    public static final SoulReading NONE = new SoulReading(0, false, 0, SoulModel.Integrity.INTACT, SoulModel.OdState.SERENE,
            SoulModel.Gate.CALM, false, false, Set.of(), 0, 0, true, false, 0);

    public boolean has(SoulModel.Mark m) { return marks.contains(m); }

    /** True when looking again can move the investigation forward. */
    public boolean canAdvance() { return !lookedThisVisit && (stage == 0 || fresh); }
}
