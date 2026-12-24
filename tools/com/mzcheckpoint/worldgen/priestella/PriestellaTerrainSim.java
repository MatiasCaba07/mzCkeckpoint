package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaTerrain.Column;
import com.mzcheckpoint.worldgen.priestella.PriestellaTerrain.Kind;

/** Pruebas puras del terreno: agua contenida, cotas, y union con terrenos naturales altos, bajos y bajo el mar. */
public final class PriestellaTerrainSim {
    private static int ok, fail;

    private static void check(boolean condition, String what) {
        if (condition) ok++; else if (fail++ < 20) System.err.println("FALLA: " + what);
    }

    public static void main(String[] args) {
        int sea = 62, none = PriestellaTerrain.NONE;
        int[][] side = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int natural : new int[] {30, 62, 70, 120}) {
            for (int x = -130; x < 130; x++) for (int z = -70; z < 1060; z++) {
                Column c = PriestellaTerrain.column(x, z, natural);
                if (c.water() != none) {
                    check(c.top() < c.water(), "fondo sobre el agua " + x + "," + z);
                    for (int[] s : side) {
                        Column n = PriestellaTerrain.column(x + s[0], z + s[1], natural);
                        // el vecino tiene la misma agua, o es macizo hasta esa cota: no hay por donde escaparse
                        check(n.water() == c.water() || n.kind() != Kind.NATURAL && n.top() >= c.water(), "fuga en " + x + "," + z + " hacia " + (x + s[0]) + "," + (z + s[1]));
                    }
                }
                // una columna seca bajo el nivel del mar no toca nunca terreno natural
                if (c.kind() == Kind.CIUDAD && c.water() == none && c.top() < sea)
                    for (int[] s : side) check(PriestellaTerrain.column(x + s[0], z + s[1], natural).kind() != Kind.NATURAL, "borde sin dique " + x + "," + z);
                if (c.kind() == Kind.RAMPA) check(c.top() >= Math.min(natural, 63), "rampa bajo el mar " + x + "," + z);
                check((c.kind() == Kind.NATURAL) == (PriestellaTerrain.distance(x, z) > 48 || PriestellaPlan.radius(x, z) >= 1500), "alcance " + x + "," + z);
            }
            // la rampa termina junto al terreno natural
            check(Math.abs(PriestellaTerrain.column(-64 - 48, 400, natural).top() - natural) <= 0, "fin de rampa " + natural);
        }
        // cotas sobre el terreno seco, fuera de canales y vias
        int[][] floors = {{100, 49}, {240, 53}, {400, 57}, {560, 61}, {720, 65}, {808, 65}};
        for (int[] f : floors) check(PriestellaTerrain.column(40, f[0], 70).top() == f[1], "cota en z=" + f[0]);
        // agua por tramo en el cauce radial, y tabique de la esclusa en cada escalon
        int[][] waters = {{100, 46}, {168, 46}, {240, 50}, {400, 54}, {560, 58}, {720, 62}, {808, 62}, {900, 62}};
        for (int[] w : waters) check(PriestellaTerrain.column(5, w[0], 70).water() == w[1], "agua en z=" + w[0]);
        for (int z : new int[] {174, 334, 502, 662}) check(PriestellaTerrain.column(5, z, 70).water() == none, "tabique en z=" + z);

        System.out.println("PriestellaTerrainSim: " + ok + " ok, " + fail + " fallos");
        if (fail > 0) System.exit(1);
    }
}
