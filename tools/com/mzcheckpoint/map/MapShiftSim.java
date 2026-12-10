package com.mzcheckpoint.map;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Pure checks of the rigid displacement used for RezeroMap (regions) worlds: the shifted room, tree and zones are the original ones moved, nothing else changes. */
public final class MapShiftSim {
    static int fails;
    static void check(boolean ok, String what) { if (!ok) { fails++; System.out.println("FALLA: " + what); } else System.out.println("ok: " + what); }

    public static void main(String[] a) throws Exception {
        final int dx = 3640, dy = 21, dz = 8400;
        // ---- room, pad, tomb door
        List<MapSanctuary.Cell> before = MapSanctuary.cells();
        List<int[]> tombBefore = MapSanctuary.tombDoorCells();
        int rx0 = MapSanctuary.ROOM_X0, rz0 = MapSanctuary.ROOM_Z0, fy = MapSanctuary.FLOOR_Y;
        MapSanctuary.shift(dx, dy, dz);
        List<MapSanctuary.Cell> after = MapSanctuary.cells();
        boolean same = before.size() == after.size();
        for (int i = 0; same && i < before.size(); i++) {
            var b = before.get(i); var c = after.get(i);
            same = c.x() == b.x() + dx && c.y() == b.y() + dy && c.z() == b.z() + dz && c.kind() == b.kind();
        }
        check(same, "las " + after.size() + " celdas del portal son las originales desplazadas");
        check(MapSanctuary.ROOM_X0 == rx0 + dx && MapSanctuary.ROOM_Z0 == rz0 + dz && MapSanctuary.FLOOR_Y == fy + dy, "sala y suelo desplazados");
        check(MapSanctuary.GATE_X == -485 + dx && MapSanctuary.GATE_Y == 81 + dy && MapSanctuary.GATE_Z == -1151 + dz, "ancla de la puerta al Jardin desplazada");
        var tombAfter = MapSanctuary.tombDoorCells();
        boolean tomb = tombAfter.size() == 6 && tombBefore.size() == 6;
        for (int i = 0; tomb && i < 6; i++) tomb = tombAfter.get(i)[0] == tombBefore.get(i)[0] + dx && tombAfter.get(i)[1] == tombBefore.get(i)[1] + dy && tombAfter.get(i)[2] == tombBefore.get(i)[2] + dz;
        check(tomb, "puerta de la tumba 2x3 desplazada");
        check(MapSanctuary.kindAt(-485, 80, -1148) == null && MapSanctuary.kindAt(-485 + dx, 80 + dy, -1148 + dz) == MapSanctuary.Kind.GLOWFLOOR, "las coordenadas originales ya no son el portal; las nuevas si");
        check(MapSanctuary.lzOf(MapSanctuary.GATE_Z) == -18, "lz relativo al ancla");
        MapSanctuary.shift(0, 0, 0);

        // ---- tree + manifest
        Path bin = Path.of("src/main/resources/data/mzcheckpoint/great_tree.bin");
        TreeManifest man = Files.isRegularFile(bin) ? TreeManifest.parse(Files.readAllBytes(bin)) : null;
        check(man != null, "great_tree.bin se interpreta con la caja original");
        long woodBefore = 0, leafBefore = 0;
        for (int x = MapTree.X0; x <= MapTree.X1; x++) for (int y = MapTree.Y0; y <= MapTree.Y1; y++) for (int z = MapTree.Z0; z <= MapTree.Z1; z++) { if (man.isWood(x, y, z)) woodBefore++; if (man.isLeaf(x, y, z)) leafBefore++; }
        MapTree.shift(dx, dy, dz);
        long woodAfter = 0, leafAfter = 0; boolean mismatch = false;
        for (int x = MapTree.X0; x <= MapTree.X1; x++) for (int y = MapTree.Y0; y <= MapTree.Y1; y++) for (int z = MapTree.Z0; z <= MapTree.Z1; z++) {
            boolean w = man.isWood(x, y, z), l = man.isLeaf(x, y, z);
            if (w) woodAfter++; if (l) leafAfter++;
        }
        check(woodAfter == woodBefore && leafAfter == leafBefore && woodAfter == man.woodCount() && leafAfter == man.leafCount(), "el manifiesto sigue siendo el mismo arbol: " + woodAfter + " maderas, " + leafAfter + " hojas");
        check(MapTree.inBox(MapTree.AXIS_X, MapTree.BASE_Y, MapTree.AXIS_Z) && !MapTree.inBox(152, 72, -1288), "caja del arbol en el mundo nuevo, no en el del mapa");
        check(!man.isWood(152, 100, -1288) && man.removeInFall("minecraft:oak_wood", MapTree.AXIS_X, MapTree.STUMP_TOP_Y + 20, MapTree.AXIS_Z) == man.isWood(MapTree.AXIS_X, MapTree.STUMP_TOP_Y + 20, MapTree.AXIS_Z), "la caida usa coordenadas del mundo");
        check(MapTree.AXIS_X == 152 + dx && MapTree.AXIS_Z == -1288 + dz && MapTree.BASE_Y == 72 + dy && MapTree.STUMP_TOP_Y == 79 + dy && MapTree.SHIFT_Z == dz, "eje, base y tocon desplazados");
        MapTree.shift(0, 0, 0);
        check(MapTree.AXIS_X == 152 && MapTree.CROWN_TOP_Y == 207, "shift(0,0,0) restaura el arbol");

        // ---- zones
        check(MapZones.ALL.size() == 7 && MapZones.BARRIER_X == -306, "zonas del mapa por defecto");
        MapZones.configureRegions(new int[] {dx, dz}, new int[] {152 + dx, -1288 + dz});
        check(MapZones.ALL.size() == 2 && MapZones.BARRIER_X == -306 + dx && MapZones.BARRIER_Z == -1159 + dz, "regiones: solo santuario y arbol, desplazados");
        check(MapZones.contains(-306 + dx, -1159 + dz, 0) && !MapZones.contains(-9, -176, 0), "se protege el Santuario nuevo y no la capital del mapa original");
        MapZones.configureRegions(null, null);
        check(MapZones.ALL.isEmpty(), "regiones sin sitio: sin zonas");
        MapZones.reset();
        check(MapZones.ALL.size() == 7 && MapZones.BARRIER_Z == -1159, "reset restaura las zonas");
        System.out.println(fails == 0 ? "MapShiftSim OK" : "MapShiftSim FALLOS: " + fails);
        if (fails > 0) System.exit(1);
    }
}
