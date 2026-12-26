package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaSurveyMath.Area;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Simulacro con archivos de region señuelo: el estudio los detecta y no los modifica. */
public final class PriestellaSurveySim {
    private static int ok, fail;

    private static void check(boolean b, String what) {
        if (b) ok++;
        else { fail++; System.out.println("FALLA: " + what); }
    }

    /** Archivo .mca con los chunks dados (coordenadas de chunk) marcados en la tabla. */
    private static byte[] region(int[]... chunks) {
        ByteBuffer b = ByteBuffer.allocate(8192);
        for (int[] c : chunks) b.putInt(4 * ((c[0] & 31) + 32 * (c[1] & 31)), (2 << 8) | 1);
        return b.array();
    }

    public static void main(String[] args) throws IOException {
        Area city = Area.circle(0, 0, PriestellaSurveyMath.CITY_RADIUS).grow(PriestellaSurveyMath.MARGIN);
        check(city.radius() == 1756, "radio con margen");
        check(city.touches(1756, 0, 1800, 0) && !city.touches(1757, 0, 1800, 0), "borde del circulo");
        check(!city.touches(1300, 1300, 1400, 1400), "la esquina queda fuera");
        check(city.chunk(0, 0) && city.chunk(-110, 0) && !city.chunk(-112, 0), "chunks en el borde");
        Area strip = Area.rect(-64, 0, 63, 989).grow(PriestellaSurveyMath.MARGIN);
        check(strip.touches(319, 0, 319, 0) && !strip.touches(320, 0, 330, 0), "rectangulo");

        Path dir = Files.createTempDirectory("survey");
        check(PriestellaSurveyMath.generated(dir.resolve("no_existe"), city) == 0, "sin carpeta");
        check(PriestellaSurveyMath.generated(dir, city) == 0, "carpeta vacia");
        byte[] near = region(new int[] {0, 0}, new int[] {5, 9}), negative = region(new int[] {-1, -1}), far = region(new int[] {320, 320});
        Files.write(dir.resolve("r.0.0.mca"), near);
        Files.write(dir.resolve("r.-1.-1.mca"), negative);
        Files.write(dir.resolve("r.10.10.mca"), far);
        Files.write(dir.resolve("r.1.0.mca"), new byte[0]);
        // region que toca el circulo pero cuyo unico chunk queda fuera
        Files.write(dir.resolve("r.3.0.mca"), region(new int[] {120, 0}));
        check(PriestellaSurveyMath.generated(dir, city) == 3, "cuenta: " + PriestellaSurveyMath.generated(dir, city));
        check(Arrays.equals(Files.readAllBytes(dir.resolve("r.0.0.mca")), near) && Arrays.equals(Files.readAllBytes(dir.resolve("r.-1.-1.mca")), negative), "no se escribe");
        try (var files = Files.list(dir)) { check(files.count() == 5, "no aparecen archivos nuevos"); }

        System.out.println("PriestellaSurveySim: " + ok + " ok, " + fail + " fallos");
        if (fail > 0) System.exit(1);
    }
}
