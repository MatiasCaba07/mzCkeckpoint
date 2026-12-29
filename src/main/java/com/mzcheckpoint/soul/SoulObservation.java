package com.mzcheckpoint.soul;

/**
 * Things a player can notice about souls. There is no screen with spiritual data: each one is told once, when it happens, and may open an
 * Encyclopedia entry. None of these texts says who the protagonist is or why he is different.
 */
public enum SoulObservation {
    RETURN_STRAIN("Despertaste, pero una parte de ti tardó un instante más en llegar.", "magic/soul"),
    MANY_RETURNS("Ya no sabes bien cuántas veces has abierto los ojos así. Algo en ti sí lleva la cuenta.", "magic/soul_marks"),
    BEAST_MEMORY("Se te eriza la piel antes de ver nada. Tu cuerpo no recuerda esos colmillos, pero tú sí.", "magic/soul_marks"),
    CULT_MEMORY("Un dolor viejo, sin herida, te avisa de que hay alguien del Culto cerca.", "magic/soul_marks"),
    WHALE_MEMORY("Te falta el aire, como bajo una niebla que ahora no está.", "magic/soul_marks"),
    CURSE_DRAIN("Algo tira de ti desde lejos, como si bebiera de tu interior.", "magic/od"),
    CURSE_KNOWN("Reconoces ese tirón antes de que empiece: otra vez algo se ha atado a ti.", "magic/od"),
    BOND_SEVERED("El tirón se corta de golpe. Lo que se alimentaba de ti ya no puede.", "magic/od"),
    FACTOR_NEAR("El aire alrededor de ese hombre pesa. Algo dentro de ti responde.", "magic/witch_factor"),
    FACTOR_SICK("Las náuseas no vienen del estómago. Algo en ti no soporta estar cerca de eso.", "magic/witch_factor"),
    FACTOR_ANSWERED("Un latido que no es tuyo contesta desde muy cerca de tu corazón.", null),
    SOUL_DEPARTS("Ves una luz tenue desprenderse del cuerpo y hundirse en la tierra.", "magic/od_lagna"),
    DEPARTURE_TRACE("Aquí alguien volvió a Od Lagna. Queda una tibieza en el aire.", "history/soul_departures"),
    GREAT_FALL("Algo enorme vuelve a Od Lagna, y por un momento todo el mundo parece contener la respiración.", "history/soul_departures"),
    LAGNA_SEARCHES("Algo inmenso parece buscarte y no encontrarte.", "history/od_lagna_gaps"),
    SPIRITS_GATHER("Unas lucecitas se juntan a tu alrededor, como si sintieran curiosidad.", "magic/lesser_spirits"),
    SPIRITS_SCATTER("Las lucecitas se acercan a ti, dudan, y se apartan todas a la vez.", "magic/lesser_spirits"),
    GRAVE_ECHO("Estás donde caíste. No queda nada en el suelo, y aun así algo de ti se quedó aquí.", "history/od_lagna_gaps"),
    DOCUMENT("El texto habla de factores como si fueran algo que se hereda y se sufre.", "magic/witch_factor"),
    GOSPEL_WHISPER("El libro pesa más cuando no lo lees. Por un momento crees que susurra.", "magic/witch_factor"),
    LEADER_STARE("El guía del Culto te mira como si tratara de recordar algo.", null),
    SANCTUARY_STIR("En este lugar tu pecho late fuera de ritmo, como si algo antiguo siguiera esperando aquí.", null),
    CULT_GROUND("Donde el Culto reza, el aire se pega a la piel.", null),
    MIST_STIR("En esta bruma no sabes dónde terminas tú.", null),
    GARDEN_STIR("En este jardín te sientes más liviano, como si el cuerpo no hiciera tanta falta.", "magic/soul"),
    WEDGE_PLAIN("La cuña zumba. No parece notar quién la sostiene.", null),
    WEDGE_1("La cuña vibra en tu mano como si te reconociera.", "history/wedge_resonance"),
    WEDGE_2("La vibración ya no es un zumbido: tiene un ritmo, y tu pecho intenta seguirlo.", "history/wedge_resonance"),
    WEDGE_3("Por un instante sabes cómo sostenerla antes de pensarlo. La sensación se va.", null),
    TREE_1("Bajo el árbol sientes que este lugar te tiene anotado dos veces.", "history/tree_anomaly"),
    TREE_2("Hay algo escrito aquí que no se deja leer, como una línea con el nombre raspado.", "history/tree_anomaly"),
    TREE_3("Lo anotado en este lugar empieza antes de donde puede empezar.", null),
    MIST_RECORDS("La niebla no solo tapa la vista. Algo anotado aquí se está deshaciendo sin desaparecer.", "history/mist_records"),
    RECORD_CONTRADICTION("Aquí hay algo anotado que se contradice a sí mismo.", "history/mist_records"),
    RECORD_NAMELESS("Alguien está anotado aquí, pero falta quién.", "history/mist_records"),
    ENVY_1("Un olor dulce se queda quieto a tu lado, como quien contiene el aliento.", "history/envy_silence"),
    ENVY_2("Algo te aprieta el pecho sin hacerte daño. No sabes si es una advertencia o un ruego.", "history/envy_silence"),
    ENVY_3("Unas manos que no ves te cubren los ojos un instante, con mucho cuidado.", "history/envy_silence"),
    PETEL_TOUCH("Algo que no tiene cuerpo te tocó por dentro.", "magic/witch_factor"),
    PETEL_FALL("La voz se apaga, pero nada vuelve a Od Lagna. Ese hombre no se ha ido.", "history/petelgeuse"),
    OTHERS_NOTICE(null, "history/others_notice"),
    ECHIDNA_OD(null, "history/echidna_notes_1"),
    ECHIDNA_LAGNA(null, "history/echidna_notes_2"),
    ECHIDNA_GATE(null, "history/echidna_notes_3");

    /** Shown to the player the first time; null when the moment already explains itself (a conversation). */
    public final String message;
    /** Encyclopedia entry it opens, or null. */
    public final String entry;

    SoulObservation(String message, String entry) { this.message = message; this.entry = entry; }

    /** Conversations are not new evidence for Echidna's investigation. */
    public boolean isEvidence() { return !name().startsWith("ECHIDNA_"); }

    public static boolean isEvidence(String id) { return !id.startsWith("ECHIDNA_"); }
}
