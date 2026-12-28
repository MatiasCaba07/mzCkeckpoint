package com.mzcheckpoint.soul;

/**
 * Immutable snapshot of what can be perceived about a player's soul right now. It is what other systems (dialogue, future magic or
 * Authorities) receive; it stays on the server. {@code depth}: how far Echidna has already looked (0..3).
 */
public record SoulReading(int observations, boolean exceptional, int returns, SoulModel.Integrity integrity,
                          SoulModel.OdState od, SoulModel.Gate gate, boolean cursed, boolean factorTouched, int depth) {
    public static final SoulReading NONE = new SoulReading(0, false, 0, SoulModel.Integrity.INTACT, SoulModel.OdState.SERENE,
            SoulModel.Gate.CALM, false, false, 0);
}
