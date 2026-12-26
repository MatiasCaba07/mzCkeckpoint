package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaTerrain.Column;
import com.mzcheckpoint.worldgen.priestella.PriestellaTerrain.Kind;

/** Pruebas puras del terreno: agua contenida, cotas, y union con terrenos naturales altos, bajos y bajo el mar. */
public final class PriestellaTerrainSim {
    private static final int[][] side = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    static final int SOLID = -2;

    /** Contenido de un bloque: SOLID, DRY (aire) o nivel de agua. El terreno sin tocar cuenta como aire: asi una fuga hacia el se detecta. */
    static int at(int x, int y, int z, int natural) {
        Integer changed = override.get(x + "," + y + "," + z);
        if (changed != null) return changed;
        for (var s : PriestellaBuild.column(x, z)) if (y >= s.y0() && y <= s.y1()) return s.material() == PriestellaBuild.Material.AGUA ? 0 : s.material() == PriestellaBuild.Material.AIRE ? -1 : SOLID;
        Column c = PriestellaTerrain.column(x, z, natural);
        return c.kind() != Kind.NATURAL && y <= c.top() ? SOLID : c.fluid(y);
    }

    private static int amount(int fluid) { return fluid == 0 || fluid == 8 ? 8 : 8 - fluid; }

    /** Reglas del agua vainilla: el bloque no cambia al recalcularse ni tiene adonde fluir. */
    static void still(int x, int y, int z, int natural) {
        int self = at(x, y, z, natural), below = at(x, y - 1, z, natural), sources = 0, most = 0;
        for (int[] s : side) {
            int n = at(x + s[0], y, z + s[1], natural);
            if (n < 0) continue;
            if (n == 0) sources++;
            most = Math.max(most, amount(n));
        }
        String where = x + "," + y + "," + z;
        if (self != 0) {
            int next = sources >= 2 && (below == SOLID || below == 0) ? 0 : at(x, y + 1, z, natural) >= 0 ? 8 : most > 1 ? 9 - most : -1;
            check(next == self, "cambiaria en " + where + ": " + self + " -> " + next);
        }
        check(below != -1, "caeria en " + where);
        // corriente sobre agua no se extiende a los lados
        if (below == SOLID || self == 0)
            for (int[] s : side) check(at(x + s[0], y, z + s[1], natural) != -1, "se extenderia en " + where);
    }

    static int ok, fail;
    /** Bloques cambiados por un mecanismo, sobre lo generado. */
    static final java.util.Map<String, Integer> override = new java.util.HashMap<>();

    private static void check(boolean condition, String what) {
        if (condition) ok++; else if (fail++ < 20) System.err.println("FALLA: " + what);
    }

    public static void main(String[] args) {
        int sea = 62, none = PriestellaTerrain.NONE;
        for (int natural : new int[] {30, 62, 70, 120}) {
            for (int x = -130; x < 130; x++) for (int z = -70; z < 1060; z++) {
                Column c = PriestellaTerrain.column(x, z, natural);
                if (c.water() != none) check(c.top() < c.water(), "fondo sobre el agua " + x + "," + z);
                if (c.highest() != none) for (int y = c.top() + 1; y <= c.highest(); y++) if (at(x, y, z, natural) >= 0) still(x, y, z, natural);
                // una columna seca bajo el nivel del mar no toca nunca terreno natural
                if (c.kind() == Kind.CIUDAD && c.water() == none && c.top() < sea)
                    for (int[] s : side) check(PriestellaTerrain.column(x + s[0], z + s[1], natural).kind() != Kind.NATURAL, "borde sin dique " + x + "," + z);
                if (c.kind() == Kind.RAMPA) check(c.top() >= Math.min(natural, 63), "rampa bajo el mar " + x + "," + z);
                check((c.kind() == Kind.NATURAL) == (PriestellaTerrain.distance(x, z) > 48), "alcance " + x + "," + z);
            }
            // la rampa termina junto al terreno natural
            check(Math.abs(PriestellaTerrain.column(0, 1500 + 47, natural).top() - natural) <= 1, "fin de rampa " + natural);
        }
        // las otras tres vias son la sur girada
        for (PriestellaFrame f : PriestellaFrame.values())
            for (int u = -60; u < 60; u++)
                for (int v = 70; v < 1040; v++) {
                    Column a = PriestellaTerrain.column(u, v, 70), b = PriestellaTerrain.column(f.x(u, v), f.z(u, v), 70);
                    check(a.equals(b), "via " + f + " distinta en " + u + "," + v);
                }
        // orilla del lago, en diagonal y sobre los ejes: el agua queda contenida
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8 + 0.01 * k;
            int cx = (int) (1500 * Math.cos(a)), cz = (int) (1500 * Math.sin(a));
            for (int x = cx - 12; x <= cx + 12; x++)
                for (int z = cz - 12; z <= cz + 12; z++) {
                    Column c = PriestellaTerrain.column(x, z, 30);
                    if (c.highest() != none) for (int y = c.top() + 1; y <= c.highest(); y++) if (at(x, y, z, 30) >= 0) still(x, y, z, 30);
                }
        }
        // cotas sobre el terreno seco, fuera de canales y vias
        int[][] floors = {{110, 49}, {240, 53}, {400, 57}, {560, 61}, {720, 65}, {808, 65}};
        for (int[] f : floors) check(PriestellaTerrain.column(40, f[0], 70).top() == f[1], "cota en z=" + f[0]);
        // agua por tramo en el cauce radial, y tabique de la esclusa en cada escalon
        int[][] waters = {{100, 46}, {168, 46}, {240, 50}, {400, 54}, {560, 58}, {720, 62}, {808, 62}, {900, 62}};
        for (int[] w : waters) check(PriestellaTerrain.column(5, w[0], 70).water() == w[1], "agua en z=" + w[0]);
        // cascada en cada escalon: labio, lamina, cuatro bloques de salto
        int[][] falls = {{174, 46, 50}, {334, 50, 54}, {502, 54, 58}, {662, 58, 62}};
        for (int[] f : falls)
            for (int x : new int[] {-11, -8, -5, -3}) {
                Column lip = PriestellaTerrain.column(x, f[0], 70), edge = PriestellaTerrain.column(x, f[0] - 1, 70);
                check(lip.top() == f[2] - 1 && lip.fluid(f[2]) == 1, "labio z=" + f[0] + " x=" + x);
                check(edge.fluid(f[1]) == 0 && edge.fluid(f[1] + 1) == 8 && edge.fluid(f[2] - 1) == 8 && edge.fluid(f[2]) == 2, "caida z=" + f[0] + " x=" + x);
            }

        System.out.println("PriestellaTerrainSim: " + ok + " ok, " + fail + " fallos");
        if (fail > 0) System.exit(1);
    }
}
