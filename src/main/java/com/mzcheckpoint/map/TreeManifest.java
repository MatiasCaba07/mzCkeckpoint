package com.mzcheckpoint.map;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.zip.InflaterInputStream;

/**
 * Proof of ownership of the Great Tree's blocks (pure Java). The tree of the map is pre-built in the original map (no generator, no registry), so the only reliable
 * record is the original map itself: {@code data/mzcheckpoint/great_tree.bin}, produced by tools/generar_manifiesto_arbol.py from the pristine region files =
 * every oak_wood / oak_leaves / dark_oak_leaves block inside {@link MapTree}'s box that is CONNECTED (26 neighbours) to the trunk. Two bit sets (wood, leaves), SHA-256 checked.
 * A block is the tree's only if its position is in the manifest AND the block currently has the material of that set; anything else (a player's oak build,
 * leaves in a hedge, loose leaves of the original map that could not be proven connected) is kept. If the manifest is missing or invalid the fall does not start.
 */
public final class TreeManifest {
    public static final String RESOURCE = "/data/mzcheckpoint/great_tree.bin";
    private final byte[] wood, leaves;
    private final int woodCount, leafCount;
    private static final int DX = MapTree.X1 - MapTree.X0 + 1, DY = MapTree.Y1 - MapTree.Y0 + 1, DZ = MapTree.Z1 - MapTree.Z0 + 1;

    private TreeManifest(byte[] w, byte[] l, int wc, int lc) { wood = w; leaves = l; woodCount = wc; leafCount = lc; }
    public int woodCount() { return woodCount; }
    public int leafCount() { return leafCount; }

    private static int idx(int x, int y, int z) { return ((y - MapTree.Y0) * DZ + (z - MapTree.Z0)) * DX + (x - MapTree.X0); }
    private static boolean bit(byte[] b, int x, int y, int z) {
        if (!MapTree.inBox(x, y, z)) return false;
        int i = idx(x, y, z);
        return (b[i >> 3] >> (i & 7) & 1) != 0;
    }
    public boolean isWood(int x, int y, int z) { return bit(wood, x, y, z); }
    public boolean isLeaf(int x, int y, int z) { return bit(leaves, x, y, z); }

    /**
     * The only rule the fall uses: does the block with id {@code blockId} at (x,y,z) belong to the tree AND must it go now?
     * Wood is removed only above the stump (y &gt; {@link MapTree#STUMP_TOP_Y}); leaves at every height.
     */
    public boolean removeInFall(String blockId, int x, int y, int z) {
        if (blockId.equals("minecraft:oak_wood")) return y > MapTree.STUMP_TOP_Y && isWood(x, y, z);
        if (blockId.equals("minecraft:oak_leaves") || blockId.equals("minecraft:dark_oak_leaves")) return isLeaf(x, y, z);
        return false;
    }

    /** Minimal view of a world for the layer algorithm (the real one wraps ServerLevel; tests use a map). */
    public interface Grid { String blockAt(int x, int y, int z); void clear(int x, int y, int z); }
    /** One layer of the fall: removes exactly the blocks {@link #removeInFall} accepts, in the tree box only. @return blocks removed. */
    public int clearLayer(Grid g, int y) {
        if (y < MapTree.Y0 || y > MapTree.Y1) return 0;
        int n = 0;
        for (int x = MapTree.X0; x <= MapTree.X1; x++) for (int z = MapTree.Z0; z <= MapTree.Z1; z++) {
            String id = g.blockAt(x, y, z);
            if (id != null && removeInFall(id, x, y, z)) { g.clear(x, y, z); n++; }
        }
        return n;
    }

    // ------------------------------------------------------------------ loading
    private static TreeManifest cached; private static boolean tried;
    /** The packaged manifest, or null (error logged once) if missing/corrupt. */
    public static synchronized TreeManifest get() {
        if (!tried) {
            tried = true;
            try (InputStream in = TreeManifest.class.getResourceAsStream(RESOURCE)) {
                if (in == null) System.out.println("[mzcheckpoint] ERROR: falta " + RESOURCE + ": la caida del arbol queda desactivada (no se borra nada)");
                else cached = parse(in.readAllBytes());
            } catch (IOException | RuntimeException e) { System.out.println("[mzcheckpoint] ERROR: manifiesto del arbol invalido (" + e.getMessage() + "): la caida queda desactivada (no se borra nada)"); }
        }
        return cached;
    }
    public static synchronized void resetForTests() { cached = null; tried = false; }

    /** @throws IllegalArgumentException if the data is not exactly a manifest for this box. */
    public static TreeManifest parse(byte[] deflated) throws IOException {
        byte[] raw;
        try (InflaterInputStream z = new InflaterInputStream(new java.io.ByteArrayInputStream(deflated)); ByteArrayOutputStream o = new ByteArrayOutputStream()) { z.transferTo(o); raw = o.toByteArray(); }
        catch (IOException e) { throw new IllegalArgumentException("no es zlib valido"); }
        int head = 4 + 8 * 4 + 32;
        if (raw.length < head || raw[0] != 'Z' || raw[1] != 'C' || raw[2] != 'T' || raw[3] != '1') throw new IllegalArgumentException("cabecera");
        ByteBuffer b = ByteBuffer.wrap(raw, 4, raw.length - 4);
        int[] h = new int[8]; for (int i = 0; i < 8; i++) h[i] = b.getInt();
        if (h[0] != MapTree.ORG_X0 || h[1] != MapTree.ORG_Y0 || h[2] != MapTree.ORG_Z0 || h[3] != DX || h[4] != DY || h[5] != DZ) throw new IllegalArgumentException("caja distinta de MapTree");
        int n = (DX * DY * DZ + 7) / 8;
        if (raw.length != head + 2 * n) throw new IllegalArgumentException("tamano");
        byte[] sha = new byte[32]; b.get(sha);
        byte[] w = new byte[n], l = new byte[n];
        b.get(w); b.get(l);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(w); md.update(l);
            if (!MessageDigest.isEqual(md.digest(), sha)) throw new IllegalArgumentException("hash");
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalArgumentException("sha"); }
        int wc = pop(w), lc = pop(l);
        if (wc != h[6] || lc != h[7] || wc == 0 || lc == 0) throw new IllegalArgumentException("conteos");
        return new TreeManifest(w, l, wc, lc);
    }
    private static int pop(byte[] a) { int c = 0; for (byte x : a) c += Integer.bitCount(x & 0xFF); return c; }
}
