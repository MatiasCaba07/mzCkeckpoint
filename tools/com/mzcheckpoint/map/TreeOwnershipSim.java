package com.mzcheckpoint.map;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Ownership of the tree's blocks: the fall may remove ONLY manifest blocks (real manifest of the original map), simulated on a fake world incl. a restart. */
final class TreeOwnershipSim {
    static int ok, fail;
    static void check(boolean c, String w) { if (c) ok++; else { fail++; System.out.println("FALLO: " + w); } }
    record P(int x, int y, int z) {}

    /** Fake world: a map of positions to block ids (absent = air). */
    static final class W implements TreeManifest.Grid {
        final Map<P, String> b = new HashMap<>();
        @Override public String blockAt(int x, int y, int z) { return b.get(new P(x, y, z)); }
        @Override public void clear(int x, int y, int z) { b.remove(new P(x, y, z)); }
    }

    static void run() {
        TreeManifest m = TreeManifest.get();
        check(m != null, "el manifiesto empaquetado carga (resources/data/mzcheckpoint/great_tree.bin)");
        if (m == null) return;
        check(m.woodCount() == 44848 && m.leafCount() == 152738, "manifiesto: 44848 de madera y 152738 hojas conectadas (" + m.woodCount() + "/" + m.leafCount() + ")");
        check(m.isWood(152, 80, -1288) && m.isWood(152, 150, -1288), "el tronco esta en el manifiesto");
        check(!m.isWood(0, 100, 0) && !m.isLeaf(-306, 80, -1159) && !m.isWood(152, 250, -1288), "fuera de la caja no hay nada");

        // Collect real manifest positions (scan the box once)
        java.util.List<P> woodHi = new java.util.ArrayList<>(), woodStump = new java.util.ArrayList<>(), leaves = new java.util.ArrayList<>();
        for (int x = MapTree.X0; x <= MapTree.X1; x++) for (int y = MapTree.Y0; y <= MapTree.Y1; y++) for (int z = MapTree.Z0; z <= MapTree.Z1; z++) {
            if (m.isWood(x, y, z)) (y > MapTree.STUMP_TOP_Y ? woodHi : woodStump).add(new P(x, y, z));
            if (m.isLeaf(x, y, z)) leaves.add(new P(x, y, z));
        }
        check(!woodStump.isEmpty() && !woodHi.isEmpty() && woodStump.size() + woodHi.size() == 44848 && leaves.size() == 152738, "recuento por escaneo coincide");

        W w = new W();
        for (P p : woodHi) w.b.put(p, "minecraft:oak_wood");
        for (P p : woodStump) w.b.put(p, "minecraft:oak_wood");
        for (P p : leaves) w.b.put(p, p.x() % 97 == 0 ? "minecraft:dark_oak_leaves" : "minecraft:oak_leaves");
        // Foreign blocks INSIDE the box: wood and leaves not in the manifest (a player's hut, a hedge), plus other materials in the tree's own positions, a path and a chest
        Map<P, String> foreign = new HashMap<>();
        int fx = 0;
        for (int x = MapTree.X0 + 1; x < MapTree.X0 + 12; x++) for (int z = MapTree.Z0 + 1; z < MapTree.Z0 + 12; z++) for (int y = 100; y < 104; y++) {
            P p = new P(x, y, z);
            if (w.b.containsKey(p) || m.isWood(x, y, z) || m.isLeaf(x, y, z)) continue;
            foreign.put(p, ((x + z + y) & 1) == 0 ? "minecraft:oak_wood" : "minecraft:oak_leaves"); fx++;
        }
        for (int x = 100; x < 110; x++) foreign.put(new P(x, 73, -1240), "minecraft:oak_wood");           // a hut base at ground level (in the stump height band, not in the manifest)
        foreign.put(new P(160, 150, -1260), "minecraft:oak_wood");                                         // lone wood high up
        foreign.put(new P(90, 205, -1340), "minecraft:dark_oak_leaves");
        foreign.put(new P(120, 90, -1300), "minecraft:chest"); foreign.put(new P(121, 72, -1300), "minecraft:dirt_path"); foreign.put(new P(122, 120, -1300), "minecraft:white_wool"); foreign.put(new P(123, 120, -1300), "minecraft:oak_log");
        // a foreign block of the WRONG kind sitting at a tree position (stone where a leaf was): the manifest position alone is not enough
        P wrongKind = leaves.get(leaves.size() / 2); foreign.put(wrongKind, "minecraft:stone"); w.b.remove(wrongKind); leaves.remove(wrongKind);
        P woodAsLeaf = woodHi.get(woodHi.size() / 2); foreign.put(woodAsLeaf, "minecraft:oak_leaves"); w.b.remove(woodAsLeaf);       // leaves where the tree had wood: not the same set -> kept
        w.b.putAll(foreign);
        check(fx > 100, "se colocaron " + fx + " bloques de roble ajenos dentro de la caja");

        // Fall, with a restart in the middle (layer progress file is lost: starts from the crown again, which must be idempotent)
        int removed = 0, restartAt = 150;
        for (int y = MapTree.Y1; y >= MapTree.Y0; y--) {
            removed += m.clearLayer(w, y);
            if (y == restartAt) { for (int yy = MapTree.Y1; yy >= MapTree.Y0; yy--) removed += m.clearLayer(w, yy); }      // "restart": clears again from the top
        }
        // 1) every foreign block survived
        int lost = 0; for (var e : foreign.entrySet()) if (!e.getValue().equals(w.b.get(e.getKey()))) lost++;
        check(lost == 0, "ningun bloque ajeno desaparecio (madera ajena, hojas ajenas, cofre, camino, lana, tronco, piedra): perdidos=" + lost);
        // 2) stump wood survived
        int stumpLeft = 0; for (P p : woodStump) if ("minecraft:oak_wood".equals(w.b.get(p))) stumpLeft++;
        check(stumpLeft == woodStump.size(), "el tocon (madera Y<=" + MapTree.STUMP_TOP_Y + ") sobrevive entero: " + stumpLeft + "/" + woodStump.size());
        // 3) every own block above the stump and every own leaf is gone
        int ownLeft = 0; for (P p : woodHi) if (!p.equals(woodAsLeaf) && w.b.containsKey(p)) ownLeft++; for (P p : leaves) if (w.b.containsKey(p)) ownLeft++;
        check(ownLeft == 0, "desaparecieron todos los bloques propios (madera sobre el tocon y hojas): restantes=" + ownLeft);
        // 4) nothing else changed: the world holds exactly stump + foreign
        check(w.b.size() == woodStump.size() + foreign.size(), "el mundo solo conserva tocon + ajenos (" + w.b.size() + " = " + (woodStump.size() + foreign.size()) + ")");
        check(removed >= woodHi.size() + leaves.size() - 1, "se borraron todos los propios (>= " + (woodHi.size() + leaves.size() - 1) + "): " + removed);
        // 5) idempotent: a second complete fall changes nothing
        int again = 0; for (int y = MapTree.Y1; y >= MapTree.Y0; y--) again += m.clearLayer(w, y);
        check(again == 0, "una segunda caida completa no borra nada");
        // 6) layers outside the box range do nothing
        check(m.clearLayer(w, MapTree.Y1 + 5) == 0 && m.clearLayer(w, MapTree.Y0 - 5) == 0, "capas fuera de la caja no tocan nada");
        // 7) null/unknown ids are ignored by the rule itself
        check(!m.removeInFall("minecraft:stone", 152, 100, -1288) && !m.removeInFall("minecraft:oak_log", 152, 100, -1288) && !m.removeInFall("minecraft:oak_wood", 152, MapTree.STUMP_TOP_Y, -1288), "regla: otros materiales y madera del tocon se conservan");

        // Manifest integrity: corrupted/truncated/foreign data is rejected (the fall would not start)
        try (InputStream in = TreeManifest.class.getResourceAsStream(TreeManifest.RESOURCE)) {
            byte[] raw = in.readAllBytes();
            check(rejects(java.util.Arrays.copyOf(raw, raw.length / 2)) && rejects(new byte[0]) && rejects("basura".getBytes()), "manifiesto truncado/vacio/basura se rechaza");
            byte[] flip = raw.clone(); flip[raw.length / 2] ^= 0x55;
            check(rejects(flip), "manifiesto con un byte alterado se rechaza (zlib/SHA-256)");
        } catch (Exception e) { check(false, "lectura del manifiesto: " + e); }
    }
    static boolean rejects(byte[] b) { try { TreeManifest.parse(b); return false; } catch (Exception e) { return true; } }
}
