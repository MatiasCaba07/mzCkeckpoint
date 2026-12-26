package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Parcel;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Surface;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Zone;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Pruebas puras del modelo de Priestella contra las tablas de docs/priestella/diseno.md (secciones 5 y 16). */
public final class PriestellaPlanSim {
    private static int ok, fail;

    private static void check(boolean condition, String what) {
        if (condition) ok++; else if (fail++ < 20) System.err.println("FALLA: " + what);
    }

    public static void main(String[] args) {
        // radios, cotas y agua, escritos como en la tabla de la seccion 16
        int N = PriestellaPlan.NONE;
        Object[][] table = {
            {Zone.CENTRO, 0, 162, 49, 46}, {Zone.CANAL_1, 162, 174, N, 46}, {Zone.ANILLO_1, 174, 322, 53, 50}, {Zone.CANAL_2, 322, 334, N, 50},
            {Zone.ANILLO_2, 334, 490, 57, 54}, {Zone.CANAL_3, 490, 502, N, 54}, {Zone.ANILLO_3, 502, 650, 61, 58}, {Zone.CANAL_4, 650, 662, N, 58},
            {Zone.ANILLO_4, 662, 800, 65, 62}, {Zone.MURALLA, 800, 816, 88, N}, {Zone.MUELLES, 816, 832, N, 62}};
        for (Object[] row : table) {
            Zone zone = (Zone) row[0];
            int r0 = (int) row[1], r1 = (int) row[2];
            check(zone.r0 == r0 && zone.r1 == r1 && zone.floor == (int) row[3] && zone.water == (int) row[4], "tabla " + zone);
            // en una diagonal y en el eje sur, el primer y el ultimo bloque de la franja radial son de esa zona
            check(PriestellaPlan.zoneAt(0, r0) == zone && PriestellaPlan.zoneAt(0, r1 - 1) == zone, "limites en z " + zone);
            int d = (int) Math.ceil((r0 + 2) / Math.sqrt(2));
            check(PriestellaPlan.zoneAt(d, d) == zone, "diagonal " + zone);
            if (zone.canal()) check(r1 - r0 == 12, "ancho de canal " + zone);
        }

        // vias radiales: 22 de ancho = 9 + 4 + 9, en los cuatro ejes
        for (int axis = 0; axis < 4; axis++) {
            int walk = 0, water = 0;
            for (int o = -40; o < 40; o++) {
                Surface s = axis == 0 ? PriestellaPlan.surfaceAt(400, o) : axis == 1 ? PriestellaPlan.surfaceAt(o, 400)
                    : axis == 2 ? PriestellaPlan.surfaceAt(-401, o) : PriestellaPlan.surfaceAt(o, -401);
                if (s == Surface.PASEO_CENTRAL) walk++;
                if (s == Surface.CAUCE_RADIAL) water++;
            }
            check(walk == 4 && water == 18, "radial " + axis + ": paseo " + walk + ", cauces " + water);
        }

        // eje sur: el agua sube 4 veces, 4 bloques cada vez, en el borde exterior de cada canal
        int last = Zone.CENTRO.water;
        List<Integer> steps = new ArrayList<>();
        for (int z = 0; z < 800; z++) {
            int y = PriestellaPlan.zoneAt(5, z).water;
            if (y != last) { check(y - last == 4, "escalon en z=" + z); steps.add(z); last = y; }
        }
        check(steps.equals(List.of(174, 334, 502, 662)), "esclusas en " + steps);

        check(PriestellaPlan.districtAt(100, 100) == 1 && PriestellaPlan.districtAt(-100, 100) == 2
            && PriestellaPlan.districtAt(-100, -100) == 3 && PriestellaPlan.districtAt(100, -100) == 4, "distritos");

        int bridge = 0;
        for (int x = -40; x < 40; x++) if (PriestellaPlan.surfaceAt(x, 900) == Surface.PUENTE) bridge++;
        check(bridge >= 10 && bridge <= 14, "puente " + bridge);
        check(PriestellaPlan.surfaceAt(0, 1000) == Surface.LAGO && PriestellaPlan.surfaceAt(0, 1500) == Surface.EXTERIOR, "final del lago");

        var chunks = new HashSet<Long>();
        for (int x = -100; x < 100; x++) for (int z = 0; z < 1100; z++)
            if (PriestellaPlan.inPrototype(x, z)) chunks.add(((long) (x >> 4) << 32) ^ (z >> 4));
        check(chunks.size() == 496, "chunks de la franja " + chunks.size());

        // parcelas
        List<Parcel> parcels = PriestellaPlan.parcels();
        check(parcels.equals(PriestellaPlan.parcels()), "determinismo");
        Parcel prev = null;
        for (Parcel p : parcels) {
            check(p.front() >= 5 - 1e-6 && p.front() <= 11 + 1e-6, "frente " + p.front());
            check(p.depth() >= 12 && p.depth() <= 16, "fondo " + p.depth());
            check(p.r0() >= p.zone().r0 + PriestellaPlan.QUAY - 1e-9 && p.r1() <= p.zone().r1 - PriestellaPlan.QUAY + 1e-9, "dentro del anillo " + p);
            // las esquinas quedan a 16 o mas de los ejes (via radial + calle)
            for (double r : new double[] {p.r0(), p.r1()}) for (double a : new double[] {p.a0(), p.a1()})
                check(Math.min(Math.abs(r * Math.cos(a)), Math.abs(r * Math.sin(a))) >= 16 - 1e-6, "cerca de un eje " + p);
            check(p.a0() >= (p.district() - 1) * Math.PI / 2 && p.a1() <= p.district() * Math.PI / 2, "distrito de la parcela " + p);
            if (prev != null && prev.zone() == p.zone() && prev.row() == p.row() && prev.district() == p.district())
                check(p.a0() >= prev.a1() - 1e-9, "solape " + p);
            prev = p;
        }

        // ~40 % reservado en cada anillo; con las ~110 del centro, dentro de 5.500-7.000
        StringBuilder count = new StringBuilder();
        for (Zone zone : Zone.values()) if (zone.ring()) {
            long all = parcels.stream().filter(p -> p.zone() == zone).count();
            long built = parcels.stream().filter(p -> p.zone() == zone && !p.reserved()).count();
            double share = 1 - built / (double) all;
            check(share >= 0.39 && share <= 0.43, "reserva " + zone + " " + share);
            count.append(zone).append('=').append(built).append(' ');
        }
        long built = parcels.stream().filter(p -> !p.reserved()).count();
        long center = parcels.stream().filter(p -> p.zone() == Zone.CENTRO && !p.reserved()).count();
        check(center >= 100 && center <= 180, "centro " + center);
        check(built >= 5500 && built <= 7000, "edificios " + built);
        System.out.println("parcelas " + parcels.size() + ", con casa " + built + " (" + count.toString().trim() + ")");
        System.out.println("PriestellaPlanSim: " + ok + " ok, " + fail + " fallos");
        if (fail > 0) System.exit(1);
    }
}
