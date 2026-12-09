package com.mzcheckpoint.map;

import java.util.List;

/** Points of interest of the original map (pure). {@code verified} = false means the NAME was deduced; see AUDITORIA_MAPA_REZERO.md. */
public final class MapPlaces {
    private MapPlaces() {}

    public record Place(String id, String name, String dim, int x, int y, int z, boolean verified) {}

    public static final List<Place> ALL = List.of(
        new Place("mansion", "Mansion Roswaal", "overworld", -206, 120, -816, true),
        new Place("arbol", "Gran Arbol de Flugel", "overworld", 152, 73, -1288, true),
        new Place("tumba", "Santuario / tumba de Echidna", "overworld", -440, 125, -1145, false),
        new Place("aldea", "Aldea junto a la tumba", "overworld", -190, 80, -1160, false),
        new Place("fiesta_te", "Fiesta del te de Echidna", "overworld", -5958, 148, -39540, true),
        new Place("capital", "Capital de Lugunica", "overworld", -9, 72, -176, true),
        new Place("castillo", "Castillo real", "overworld", 500, 270, -736, false),
        new Place("coliseo", "Coliseo", "overworld", 704, 70, -431, true),
        new Place("pleyades", "Torre de las Pleyades", "overworld", 171, 70, 739, false),
        new Place("mansion_nevada", "Mansion nevada", "overworld", -193304, 96, 21732, true),
        new Place("gran_conejo", "Gran Conejo", "nether", -740, 140, -5080, true));

    public static Place byId(String id) {
        for (Place p : ALL) if (p.id().equals(id)) return p;
        return null;
    }
}
