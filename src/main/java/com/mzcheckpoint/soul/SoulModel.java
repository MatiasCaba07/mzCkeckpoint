package com.mzcheckpoint.soul;

/**
 * Vocabulary and rules of the soul system (pure Java, no Minecraft classes).
 *
 * The concepts are kept apart on purpose and none of them is a shared energy pool:
 *  - SOUL: the spiritual identity of a being ({@link Nature}, {@link Mark}, {@link Integrity});
 *  - OD: the individual spiritual component; here only its condition ({@link OdState}), never an amount to spend;
 *  - OD LAGNA: the world system that receives and records souls ({@link OdLagnaRecord});
 *  - MANA and GATE: the energy of magic and the individual mechanism that handles it. There is no magic system (it was removed), so only the
 *    condition of the Gate is derived ({@link Gate});
 *  - WITCH FACTOR: an extraordinary element. It can disturb a soul; it is never absorbed or transferred by this system.
 */
public final class SoulModel {
    private SoulModel() {}

    public static final int MAX_INTENSITY = 100;
    public static final int STRONG = 60;
    /** From this many deaths carried by the soul, the returner is "often returned". */
    public static final int OFTEN_RETURNED = 5;

    /** What kind of soul a being has. Souls are not all alike: see the flags of each one. */
    public enum Nature {
        //              recorded by Od Lagna, record is clear
        NONE(false, false),
        PERSON(true, true),          // an ordinary person: the soul goes back to Od Lagna at death
        SEALED(false, false),        // the protagonist. Od Lagna never records him. Its meaning is not told in the first arc.
        BODILESS(false, false),      // a soul that persists without a living body (Echidna in her Garden)
        SPIRIT(false, false),        // spirits do not leave a human departure behind
        FACTOR_BEARER(true, false),  // a soul that carries a Witch Factor: the record comes out blurred
        MABEAST(false, false),       // ordinary mabeasts are not recorded one by one
        GREAT_BEAST(true, true);     // a calamity of the world (the White Whale)

        public final boolean recorded, clear;
        Nature(boolean recorded, boolean clear) { this.recorded = recorded; this.clear = clear; }
    }

    public enum Integrity { INTACT, PERTURBED, STRAINED }

    public enum OdState { SERENE, STIRRED, DRAINED }

    public enum Gate { CALM, FORCED }

    /** Bonds that tie a soul to something else. They are derived from the systems that own them, not stored twice. */
    public enum Bond { ENVY_SCENT, WOLGARM_CURSE, RETURN_AUTHORITY }

    /** Passing states. They belong to the body's timeline (rewound by a checkpoint) and fade by themselves. */
    public enum Alteration {
        FACTOR_RESIDUE(2),   // near a Witch Factor
        WHISPER(5),          // holding a Gospel
        DEATH_ECHO(5),       // standing where you died in a cycle that no longer happened
        PLACE_STIR(5);       // places where something remains

        public final int decay;
        Alteration(int decay) { this.decay = decay; }
    }

    /** Permanent marks. Return by Death does not erase them; each one changes what its bearer notices. */
    public enum Mark {
        RETURNED, RETURNED_OFTEN, DEVOURED, CULT_WOUND, WHALE_SHADOW, BOND_BROKEN, FACTOR_TOUCHED, OWN_GRAVE,
        WEDGE_RESONANCE, TREE_ANOMALY, MIST_TOUCHED
    }

    public static Nature natureOf(String entityPath) {
        if (entityPath == null) return Nature.NONE;
        return switch (entityPath) {
            case "rem", "ram", "emilia", "reinhard", "cultist", "cultist_adept", "cultist_leader",
                 "cultist_female", "cultist_adept_female", "cultist_leader_female" -> Nature.PERSON;
            case "cultist_champion", "petelgeuse", "petelgeuse_spider" -> Nature.FACTOR_BEARER;
            case "echidna" -> Nature.BODILESS;
            case "puck", "beatrice" -> Nature.SPIRIT;
            case "wolgarm", "wagpig", "black_winged_rat", "guiltylowe", "orthrus", "snow_blight", "black_serpent", "coffin_centipede", "crimson_scorpion", "great_rabbit", "hungry_horse_king", "feathered_mole", "sandworm", "ash_crow", "ember_salamander", "cave_spider", "root_beetle", "ruin_lizard", "cliff_stalker", "plains_runner", "lake_turtle", "river_biter", "borer_mole", "swamp_toad", "frost_fox", "thorn_deer", "horned_wolf", "misfortune_bird", "abonsconda", "courtesan_bear", "benescy", "possum", "horned_mouse" -> Nature.MABEAST;
            case "leviathan" -> Nature.GREAT_BEAST;
            default -> Nature.NONE;
        };
    }

    public static Integrity integrity(int residue, int whisper, boolean cursed) {
        if (residue >= STRONG || (cursed && residue > 0)) return Integrity.STRAINED;
        return residue > 0 || whisper >= STRONG || cursed ? Integrity.PERTURBED : Integrity.INTACT;
    }

    /** A Wolgarm feeds on its victim through the active curse, so a cursed Od is drained. */
    public static OdState odState(int residue, int whisper, boolean cursed) {
        if (cursed) return OdState.DRAINED;
        return residue > 0 || whisper > 0 ? OdState.STIRRED : OdState.SERENE;
    }

    public static Gate gate(int residue, boolean cursed) {
        return cursed || residue >= STRONG ? Gate.FORCED : Gate.CALM;
    }
}
