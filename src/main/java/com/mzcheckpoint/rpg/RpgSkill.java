package com.mzcheckpoint.rpg;

/** Habilidades: cada una cambia cómo se juega, no solo un número. El orden define el bit en la red: agregar solo al final. */
public enum RpgSkill {
    PASO_LIGERO("paso_ligero", 2),
    REFLEJOS("reflejos", 2),
    TAJO_AMPLIO("tajo_amplio", 3),
    SEGUNDO_ALIENTO("segundo_aliento", 2);

    public final String id;
    public final int cost;

    RpgSkill(String id, int cost) { this.id = id; this.cost = cost; }
}
