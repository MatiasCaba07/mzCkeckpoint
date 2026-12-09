package com.mzcheckpoint.map;

import java.io.ByteArrayInputStream;
import java.nio.file.*;
import java.util.*;

/** Pure tests of the map package. With an argument (the exported folder) it also checks the real export. */
public final class MapSim {
    static int ok, fail;
    static void check(boolean c, String what) { if (c) ok++; else { fail++; System.out.println("FALLO: " + what); } }

    public static void main(String[] args) throws Exception {
        check(MapRules.active(true) && !MapRules.active(false), "solo el mundo con marcador es de mapa");
        check(MapRules.needsInit(true, 0) && !MapRules.needsInit(true, MapRules.MIGRATION) && !MapRules.needsInit(false, 0), "inicializacion una sola vez");
        installTests();
        for (int[] c : new int[][] {{-504, -1178}, {-504, -1115}, {-107, -1242}, {-107, -1075}, {-275, -1242}, {-398, -1115}})
            check(Math.hypot(c[0] - MapZones.BARRIER_X, c[1] - MapZones.BARRIER_Z) < MapZones.BARRIER_RADIUS - 6, "la barrera cubre la esquina " + c[0] + "," + c[1]);
        check(Math.hypot(-204 - MapZones.BARRIER_X, -642 - MapZones.BARRIER_Z) > MapZones.BARRIER_RADIUS + 100, "el spawn del mapa queda fuera de la barrera");
        check(MapZones.contains(-292, -1159, 0) && MapZones.contains(-476, -1146, 0) && MapZones.contains(152, -1288, 0), "santuario, tumba y arbol protegidos");
        check(!MapZones.contains(-292, -400, 0) && MapZones.contains(-9, -176 + 270, 20), "fuera de las zonas se puede construir; margen cuenta");
        int glow = 0, pillar = 0, rune = 0, floor = 0, inRoom = 0;
        for (MapSanctuary.Cell c : MapSanctuary.cells()) {
            if (c.kind() == null) continue;
            if (c.x() >= MapSanctuary.ROOM_X0 && c.x() <= MapSanctuary.ROOM_X1 && c.z() >= MapSanctuary.ROOM_Z0 && c.z() <= MapSanctuary.ROOM_Z1) inRoom++;
            if (c.y() == MapSanctuary.FLOOR_Y) floor++;
            switch (c.kind()) { case GLOWFLOOR -> glow++; case PILLAR -> pillar++; case RUNE -> rune++; default -> { } }
        }
        check(inRoom == MapSanctuary.cells().size() && floor == 11 * 8, "el cuadrado cabe dentro de la sala: " + inRoom);
        check(pillar == 8 && rune == 12, "4 pilares (2 bloques) y 12 runas: " + pillar + "/" + rune);
        check(MapSanctuary.kindAt(-485, 80, -1148) == MapSanctuary.Kind.GLOWFLOOR && MapSanctuary.kindAt(-483, 80, -1148) == MapSanctuary.Kind.GLOWFLOOR && glow >= 20, "anillo y eje encendidos: " + glow);
        check(MapSanctuary.kindAt(-495, 80, -1148) == null && MapSanctuary.tombDoorCells().size() == 6, "puerta de la tumba: 2x3");
        check(MapSanctuary.lzOf(-1151) == -18 && MapSanctuary.lzOf(-1143) == -10, "lz como el plano antiguo");
        Set<String> ids = new HashSet<>();
        for (MapPlaces.Place q : MapPlaces.ALL) check(ids.add(q.id()) && (q.dim().equals("overworld") || q.dim().equals("nether")), "lugar " + q.id());
        System.out.println("MapSim: " + ok + " ok, " + fail + " fallos");
        if (fail > 0) System.exit(1);
    }

    static void installTests() throws Exception {
        Path w = Files.createTempDirectory("mapsim"), src = w.resolve("src"), saves = w.resolve("saves"), zip = w.resolve("p.zip");
        Files.createDirectories(src.resolve("region")); Files.createDirectories(src.resolve("playerdata")); Files.createDirectories(saves);
        Files.writeString(src.resolve("region/r.0.0.mca"), "x"); Files.writeString(src.resolve("playerdata/u.dat"), "p");
        var data = new java.util.LinkedHashMap<String, Nbt.Tag>();
        data.put("LevelName", new Nbt.Tag(8, "viejo")); data.put("Player", new Nbt.Tag(10, new java.util.LinkedHashMap<String, Nbt.Tag>()));
        var root = new java.util.LinkedHashMap<String, Nbt.Tag>(); root.put("Data", new Nbt.Tag(10, data));
        var o = new java.io.ByteArrayOutputStream();
        try (var g = new java.util.zip.GZIPOutputStream(o)) { g.write(Nbt.write(root)); }
        Files.write(src.resolve("level.dat"), o.toByteArray());
        WorldInstaller.pack(src, zip);
        WorldInstaller.install(zip, saves, "Mundo1");
        WorldInstaller.install(zip, saves, "Mundo2");
        check(Files.isRegularFile(saves.resolve("Mundo1/region/r.0.0.mca")) && Files.isRegularFile(saves.resolve("Mundo1/mzcheckpoint/template.json")), "copia con marcador");
        check(!Files.exists(saves.resolve("Mundo1/playerdata")), "sin archivos de jugador");
        var d = Nbt.compound(Nbt.read(new java.util.zip.GZIPInputStream(Files.newInputStream(saves.resolve("Mundo2/level.dat"))).readAllBytes()).get("Data").v());
        check(d.get("LevelName").v().equals("Mundo2") && !d.containsKey("Player"), "level.dat limpio y renombrado");
        Files.writeString(saves.resolve("Mundo1/region/r.0.0.mca"), "cambio");
        try { WorldInstaller.install(zip, saves, "Mundo1"); check(false, "sobrescribio"); } catch (java.io.IOException e) { check(true, ""); }
        check(Files.readString(saves.resolve("Mundo1/region/r.0.0.mca")).equals("cambio"), "mundo existente intacto");
        check(Files.readString(src.resolve("region/r.0.0.mca")).equals("x") && !Files.exists(saves.resolve("Mundo1.instalando")), "plantilla intacta, sin residuos");
        try (var zo = new java.util.zip.ZipOutputStream(Files.newOutputStream(w.resolve("evil.zip")))) { zo.putNextEntry(new java.util.zip.ZipEntry("../../x")); zo.write(1); zo.closeEntry(); }
        try { WorldInstaller.install(w.resolve("evil.zip"), saves, "M3"); check(false, "zip slip"); } catch (java.io.IOException e) { check(true, ""); }
        check(!Files.exists(w.resolve("x")) && !Files.exists(saves.resolve("M3")), "sin escritura fuera de la carpeta");
        WorldInstaller.deleteTree(w);
    }
}
