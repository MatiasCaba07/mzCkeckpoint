package com.mzcheckpoint.map;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.leviathan.LeviathanHitboxes;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * PERMANENT RESULT OF THE BATTLE, built from the REAL data:
 *  - the felled Great Tree = the tree manifest (the exact blocks the fall removes: trunk, roots, branches, crown) ROTATED 90 degrees so it lies along +X beside the stump (same shape, thickness,
 *    roots, branch layout, crown and proportions; wood = oak_wood, leaves = persistent oak_leaves, exactly what the restore uses);
 *  - the whale corpse = a block replica voxelised from the cubes of the real model (head, jaw, teeth, horn, torso, fins, tail), flattened to ~60 % height, with blood patches, lying across the trunk.
 * Built in slices (a few layers per tick, no lag spike), ONLY into air / replaceable cells, every placed position recorded in finale_replica.bin (resumable after a restart; written every 20 ticks).
 * remove() deletes exactly the recorded positions that still hold one of the palette blocks (reset). Nothing else is ever touched. The combat model/entity is not involved.
 */
public final class FinaleReplica {
    private FinaleReplica() {}
    static final int SHIFT_X = 12, OFF_Z = 22, LIFT = 8, LAYERS_PER_TICK = 3;
    static final double SQUASH = 0.6;

    private static long[] placed = new long[1 << 16]; private static int n;
    private static int nextLayer = Integer.MIN_VALUE;       // source y of the next tree layer; MIN = idle
    private static boolean whaleDone, running, loaded;
    private static int saveCd;

    private static Path file(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("lifaus").resolve("finale_replica.bin"); }

    private static final Block[] PALETTE = {Blocks.OAK_WOOD, Blocks.OAK_LEAVES, Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.LIGHT_GRAY_WOOL, Blocks.BONE_BLOCK, Blocks.RED_CONCRETE, Blocks.RED_TERRACOTTA};
    private static boolean ours(BlockState s) { for (Block b : PALETTE) if (s.is(b)) return true; return false; }

    // ------------------------------------------------------------------ public API
    public static boolean exists(MinecraftServer s) { return Files.isRegularFile(file(s)); }
    public static boolean busy() { return running; }

    /** Starts the build (idempotent: nothing happens when a record already exists). Called when the tree's collapse ends. */
    public static void start(MinecraftServer s) {
        if (exists(s) || running) return;
        n = 0; nextLayer = MapTree.Y0; whaleDone = false; running = true; loaded = true; save(s);
    }

    /** Reset: removes exactly the recorded blocks. */
    public static int remove(MinecraftServer s) {
        running = false; nextLayer = Integer.MIN_VALUE; loaded = false;
        Path f = file(s); if (!Files.isRegularFile(f)) return 0;
        ServerLevel lv = s.overworld(); int c = 0;
        try (DataInputStream in = new DataInputStream(new java.util.zip.GZIPInputStream(Files.newInputStream(f)))) {
            in.readInt(); in.readInt(); in.readBoolean(); int cnt = in.readInt(); long[] a = new long[cnt]; for (int i = 0; i < cnt; i++) a[i] = in.readLong();
            int[] cc = {0};
            BlockJournal.unrecorded(() -> { for (long l : a) { BlockPos p = BlockPos.of(l); lv.getChunk(p.getX() >> 4, p.getZ() >> 4); if (ours(lv.getBlockState(p))) { lv.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); cc[0]++; } } });
            c = cc[0];
        } catch (IOException e) { System.out.println("[mzcheckpoint] replica final: registro ilegible (" + e + "), no se borra nada"); return 0; }
        try { Files.deleteIfExists(f); } catch (IOException e) { System.out.println("[mzcheckpoint] replica final: " + e); }
        n = 0;
        return c;
    }

    // ------------------------------------------------------------------ tick (registered from MapTreeFall)
    public static void tick(MinecraftServer s) {
        if (!running) {
            if (loaded || !RezeroMap.active() || s.getTickCount() % 100 != 0) return;
            loaded = true; resume(s);                                              // restart in the middle of a build: continue from the record
            if (!running) return;
        }
        ServerLevel lv = s.overworld(); TreeManifest man = TreeManifest.get();
        if (man == null) { running = false; return; }
        if (nextLayer <= MapTree.Y1) {
            for (int k = 0; k < LAYERS_PER_TICK && nextLayer <= MapTree.Y1; k++, nextLayer++) treeLayer(lv, man, nextLayer);
            if (nextLayer % 24 == 0) lv.playSound(null, MapTree.AXIS_X + SHIFT_X + (nextLayer - MapTree.Y0), MapTree.BASE_Y + 4, MapTree.AXIS_Z + OFF_Z, net.minecraft.sounds.SoundEvents.WOOD_BREAK, net.minecraft.sounds.SoundSource.AMBIENT, 6.0F, 0.4F);
        } else if (!whaleDone) { buildWhale(lv); whaleDone = true; }
        else { running = false; save(s); System.out.println("[mzcheckpoint] replica final: arbol caido + cadaver, " + n + " bloques"); return; }
        if (++saveCd >= 20) { saveCd = 0; save(s); }
    }

    private static void resume(MinecraftServer s) {
        Path f = file(s); if (!Files.isRegularFile(f)) return;
        try (DataInputStream in = new DataInputStream(new java.util.zip.GZIPInputStream(Files.newInputStream(f)))) {
            int ver = in.readInt(); int layer = in.readInt(); boolean wd = in.readBoolean(); int cnt = in.readInt();
            placed = new long[Math.max(1 << 16, cnt * 2)]; for (int i = 0; i < cnt; i++) placed[i] = in.readLong(); n = cnt;
            if (layer <= MapTree.Y1 || !wd) { nextLayer = layer; whaleDone = wd; running = true; }
        } catch (IOException e) { System.out.println("[mzcheckpoint] replica final: no se pudo reanudar (" + e + ")"); }
    }

    private static void put(ServerLevel lv, int x, int y, int z, BlockState st) {
        BlockPos p = new BlockPos(x, y, z);
        BlockState cur = lv.getBlockState(p);
        if (!(cur.isAir() || cur.canBeReplaced())) return;                          // never overwrite anything solid
        lv.setBlock(p, st, Block.UPDATE_CLIENTS);
        if (n == placed.length) placed = Arrays.copyOf(placed, n * 2);
        placed[n++] = p.asLong();
    }

    // ------------------------------------------------------------------ the tree: manifest rotated about the Z axis (source y -> +X, source x -> up)
    private static void treeLayer(ServerLevel lv, TreeManifest man, int sy) {
        BlockState wood = Blocks.OAK_WOOD.defaultBlockState(), leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int nx = MapTree.AXIS_X + SHIFT_X + (sy - MapTree.Y0);
        lv.getChunk(nx >> 4, (MapTree.AXIS_Z + OFF_Z) >> 4);
        BlockJournal.unrecorded(() -> {
            for (int sx = MapTree.X0; sx <= MapTree.X1; sx++) {
                int dxs = sx - MapTree.AXIS_X;                                       // the side of the crown that falls onto the ground is crushed flat (its spread is folded into the LIFT blocks above the earth); the upper side keeps 60 % of its height
                int ny = MapTree.BASE_Y + LIFT + (dxs >= 0 ? (int) Math.floor(dxs * 0.6) : (int) Math.floor(dxs * (double) LIFT / (MapTree.AXIS_X - MapTree.X0)));
                for (int sz = MapTree.Z0; sz <= MapTree.Z1; sz++) {
                    boolean w = man.isWood(sx, sy, sz), l = !w && man.isLeaf(sx, sy, sz);
                    if (!w && !l) continue;
                    int nz = MapTree.AXIS_Z + OFF_Z + (sz - MapTree.AXIS_Z);
                    if (nz >> 4 != (MapTree.AXIS_Z + OFF_Z) >> 4) lv.getChunk(nx >> 4, nz >> 4);
                    put(lv, nx, ny, nz, w ? wood : leaf);
                }
            }
        });
    }

    // ------------------------------------------------------------------ the whale: block replica voxelised from the real model cubes
    private static BlockState paletteFor(String part, int h) {
        String q = part.toLowerCase();
        Block b;
        if (q.contains("tooth") || q.contains("horn")) b = Blocks.BONE_BLOCK;
        else if (q.contains("fin") || q.contains("flipper") || q.contains("wing") || q.contains("sail")) b = Blocks.LIGHT_GRAY_WOOL;
        else if (q.contains("jaw") || q.contains("tail")) b = Blocks.LIGHT_GRAY_CONCRETE;
        else b = Blocks.WHITE_CONCRETE;
        int m = Math.floorMod(h, 100);                                               // blood and wounds
        if (!q.contains("tooth") && m < 7) b = Blocks.RED_CONCRETE; else if (!q.contains("tooth") && m < 12) b = Blocks.RED_TERRACOTTA;
        return b.defaultBlockState();
    }

    private static void buildWhale(ServerLevel lv) {
        int cx = MapTree.AXIS_X + SHIFT_X + (MapTree.Y1 - MapTree.Y0) / 2, cz = MapTree.AXIS_Z + OFF_Z;     // under the middle of the lying trunk, body along Z
        Map<Long, BlockState> cells = new HashMap<>();
        for (Object[] c : LeviathanHitboxes.replicaCubes()) {
            String part = (String) c[0]; double[][] k = (double[][]) c[1];
            double[] o = k[0]; double[][] e = new double[3][]; double[] len = new double[3];
            Integer[] idx = {1, 2, 3, 4, 5, 6, 7};
            Arrays.sort(idx, (a, b) -> Double.compare(dist(k[a], o), dist(k[b], o)));
            for (int i = 0; i < 3; i++) { e[i] = new double[] {k[idx[i]][0] - o[0], k[idx[i]][1] - o[1], k[idx[i]][2] - o[2]}; len[i] = Math.sqrt(e[i][0] * e[i][0] + e[i][1] * e[i][1] + e[i][2] * e[i][2]); if (len[i] < 1.0E-6) len[i] = 1.0E-6; }
            double mnx = 1e9, mny = 1e9, mnz = 1e9, mxx = -1e9, mxy = -1e9, mxz = -1e9;
            for (double[] p : k) { mnx = Math.min(mnx, p[0]); mxx = Math.max(mxx, p[0]); mny = Math.min(mny, p[1]); mxy = Math.max(mxy, p[1]); mnz = Math.min(mnz, p[2]); mxz = Math.max(mxz, p[2]); }
            for (int fx = (int) Math.floor(mnx); fx <= Math.ceil(mxx); fx++) for (int fy = (int) Math.floor(mny); fy <= Math.ceil(mxy); fy++) for (int fz = (int) Math.floor(mnz); fz <= Math.ceil(mxz); fz++) {
                double px = fx + 0.5 - o[0], py = fy + 0.5 - o[1], pz = fz + 0.5 - o[2]; boolean in = true;
                for (int i = 0; i < 3 && in; i++) { double d = (px * e[i][0] + py * e[i][1] + pz * e[i][2]) / len[i]; in = d >= -0.25 && d <= len[i] + 0.25; }
                if (!in) continue;
                int wy = MapTree.BASE_Y + (int) Math.floor(Math.max(0, fy) * SQUASH);
                long key = BlockPos.asLong(cx - fx, wy, cz + fz);
                cells.putIfAbsent(key, paletteFor(part, fx * 73856093 ^ fy * 19349663 ^ fz * 83492791));
            }
        }
        BlockJournal.unrecorded(() -> { for (var en : cells.entrySet()) { BlockPos p = BlockPos.of(en.getKey()); lv.getChunk(p.getX() >> 4, p.getZ() >> 4); put(lv, p.getX(), p.getY(), p.getZ(), en.getValue()); } });
    }

    private static double dist(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }

    private static void save(MinecraftServer s) {
        Path f = file(s);
        try {
            Files.createDirectories(f.getParent()); Path tmp = f.resolveSibling("finale_replica.tmp");
            try (DataOutputStream out = new DataOutputStream(new java.util.zip.GZIPOutputStream(Files.newOutputStream(tmp)))) {
                out.writeInt(1); out.writeInt(nextLayer == Integer.MIN_VALUE ? MapTree.Y1 + 1 : nextLayer); out.writeBoolean(whaleDone); out.writeInt(n); for (int i = 0; i < n; i++) out.writeLong(placed[i]);
            }
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) { System.out.println("[mzcheckpoint] replica final: no se pudo guardar (" + e + ")"); }
    }
}
