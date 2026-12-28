package com.mzcheckpoint.soul;

import java.util.List;

/**
 * Things a player can notice about souls. There is no screen with spiritual data: each one is told once, when it happens, and may open an
 * Encyclopedia entry. None of these texts says who the protagonist is.
 */
public enum SoulObservation {
    RETURN_STRAIN("Despertaste, pero una parte de ti tardó un instante más en llegar.", "magic/soul"),
    CURSE_DRAIN("Algo tira de ti desde lejos, como si bebiera de tu interior.", "magic/od"),
    FACTOR_NEAR("El aire alrededor de ese hombre pesa. Algo dentro de ti responde.", "magic/witch_factor"),
    FACTOR_ANSWERED("Un latido que no es tuyo contesta desde muy cerca de tu corazón.", null),
    SOUL_DEPARTS("Ves una luz tenue desprenderse del cuerpo y hundirse en la tierra.", "magic/od_lagna"),
    DOCUMENT("El texto habla de factores como si fueran algo que se hereda y se sufre.", "magic/witch_factor"),
    ECHIDNA_OD(null, "magic/od"),
    ECHIDNA_LAGNA(null, "magic/od_lagna"),
    ECHIDNA_GATE(null, "magic/gate");

    /** Shown to the player the first time; null when the moment already explains itself (a conversation). */
    public final String message;
    private final String entry;

    SoulObservation(String message, String entry) { this.message = message; this.entry = entry; }

    public List<String> entries() { return entry == null ? List.of() : List.of(entry); }
}
