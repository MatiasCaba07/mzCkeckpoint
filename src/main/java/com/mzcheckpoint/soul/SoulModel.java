package com.mzcheckpoint.soul;

/**
 * Vocabulary and rules of the soul system (pure Java, no Minecraft classes).
 *
 * The concepts are kept apart on purpose and none of them is a shared energy pool:
 *  - SOUL: the spiritual identity of a being ({@link Nature}, {@link SoulProfile}, {@link Integrity});
 *  - OD: the individual spiritual component; here only its condition ({@link OdState}), never an amount to spend;
 *  - OD LAGNA: the world system that receives and records souls ({@link OdLagnaRecord});
 *  - MANA and GATE: the energy of magic and the individual mechanism that handles it. The mod has no magic system (it was removed), so only the
 *    condition of the Gate is derived ({@link Gate}); future magic must ask {@link SoulService#reading} instead of keeping its own copy;
 *  - WITCH FACTOR: an extraordinary element. It can disturb a soul; it is never absorbed or transferred by this system.
 */
public final class SoulModel {
    private SoulModel() {}

    public static final int MAX_RESIDUE = 100;
    public static final int STRONG_RESIDUE = 60;

    /** What kind of soul a being has. Souls are not all alike. */
    public enum Nature {
        NONE,            // not tracked
        PERSON,          // an ordinary person: the soul goes back to Od Lagna at death
        SEALED,          // the protagonist: an exceptional condition. Its meaning is never told to the player in the first arc.
        BODILESS,        // a soul that persists without a living body (Echidna in her Garden)
        SPIRIT,          // Puck, Beatrice
        FACTOR_BEARER,   // a soul that carries a Witch Factor
        MABEAST
    }

    public enum Integrity { INTACT, PERTURBED, STRAINED }

    public enum OdState { SERENE, STIRRED, DRAINED }

    public enum Gate { CALM, FORCED }

    /** Bonds that tie a soul to something else. They are derived from the systems that own them, not stored twice. */
    public enum Bond { ENVY_SCENT, WOLGARM_CURSE, RETURN_AUTHORITY }

    public static Nature natureOf(String entityPath) {
        if (entityPath == null) return Nature.NONE;
        return switch (entityPath) {
            case "rem", "ram", "emilia", "reinhard", "cultist", "cultist_adept", "cultist_leader",
                 "cultist_female", "cultist_adept_female", "cultist_leader_female" -> Nature.PERSON;
            case "cultist_champion" -> Nature.FACTOR_BEARER;
            case "echidna" -> Nature.BODILESS;
            case "puck", "beatrice" -> Nature.SPIRIT;
            case "wolgarm", "wagpig", "black_winged_rat", "leviathan" -> Nature.MABEAST;
            default -> Nature.NONE;
        };
    }

    public static Integrity integrity(int factorResidue, boolean cursed) {
        if (factorResidue >= STRONG_RESIDUE) return Integrity.STRAINED;
        return factorResidue > 0 || cursed ? Integrity.PERTURBED : Integrity.INTACT;
    }

    /** A Wolgarm feeds on its victim through the curse, so a cursed Od is drained. */
    public static OdState odState(int factorResidue, boolean cursed) {
        if (cursed) return OdState.DRAINED;
        return factorResidue > 0 ? OdState.STIRRED : OdState.SERENE;
    }

    public static Gate gate(int factorResidue, boolean cursed) {
        return cursed || factorResidue >= STRONG_RESIDUE ? Gate.FORCED : Gate.CALM;
    }
}
