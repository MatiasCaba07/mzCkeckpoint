package com.mzcheckpoint.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The visible fall of the Great Tree. While {@link MapTreeFall} removes the real blocks layer by layer, a coarse copy of the tree (cubes of {@link TreeGhostPlan#CELL} blocks, one block display each,
 * tagged {@value #TAG}) is spawned over it and tilts rigidly about the stump towards the whale (or +X when it is right above the tree), accelerating like a real fall, then rests until the felled tree is built and is removed.
 * Everything is done with vanilla commands (summon / data merge / kill), so no block or item is ever created. Display entities are temporary: they are killed at the end, at the start of any new fall,
 * on a restart in the middle of a fall and on server start. Nothing here is persisted: after a restart the real collapse simply continues without the ghost.
 */
public final class TreeFallVisual {
    private TreeFallVisual() {}
    static final String TAG = "mz_treefall";
    static final int SPAWN_PER_TICK = 250, TILT_DELAY = 24, TILT_LEN = 240, STEP = 10, CMD_PER_TICK = 500;

    private enum Phase { IDLE, SPAWN, TILT, REST }
    private static Phase phase = Phase.IDLE;
    private static final List<TreeGhostPlan.Cell> cells = new ArrayList<>();
    private static final List<UUID> ids = new ArrayList<>();
    private static int spawned, updated, tick, stepAt = -1, rest;
    private static double px, py, pz;
    private static double targetDeg, ux = 1, uz = 0;

    public static boolean active() { return phase != Phase.IDLE; }

    private static void run(MinecraftServer s, String cmd) {
        try { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), cmd); } catch (Throwable t) { System.out.println("[mzcheckpoint] arbol visual: " + t); }
    }
    private static String d(double v) { return String.format(Locale.ROOT, "%.4f", v); }
    private static String f(double v) { return String.format(Locale.ROOT, "%.4ff", v); }

    /** Removes every leftover ghost (safe to call at any time). */
    public static void clear(MinecraftServer s) {
        run(s, "kill @e[tag=" + TAG + "]");
        phase = Phase.IDLE; cells.clear(); ids.clear(); spawned = updated = tick = rest = 0; stepAt = -1;
    }

    /** Starts the visible fall (called with the real collapse). Silently does nothing without a manifest. */
    /** @param dirX,dirZ horizontal direction (any length) the tree falls towards; too short or zero = +X. */
    public static void begin(MinecraftServer s, double dirX, double dirZ) {
        clear(s);
        double l = Math.hypot(dirX, dirZ);
        if (l > 1.0E-6) { ux = dirX / l; uz = dirZ / l; } else { ux = 1; uz = 0; }
        TreeManifest m = TreeManifest.get();
        if (m == null) return;
        px = MapTree.AXIS_X + 0.5; py = MapTree.STUMP_TOP_Y + 1; pz = MapTree.AXIS_Z + 0.5;
        cells.addAll(TreeGhostPlan.build(new TreeGhostPlan.Tree() {
            public boolean wood(int x, int y, int z) { return m.isWood(x, y, z); }
            public boolean leaf(int x, int y, int z) { return m.isLeaf(x, y, z); }
        }, MapTree.X0, MapTree.X1, MapTree.Y0, MapTree.Y1, MapTree.Z0, MapTree.Z1, MapTree.STUMP_TOP_Y, px, py, pz));
        if (cells.isEmpty()) return;
        phase = Phase.SPAWN; spawned = 0; tick = 0; stepAt = -1;
        System.out.println("[mzcheckpoint] arbol visual: " + cells.size() + " cubos");
    }

    private static String transform(TreeGhostPlan.Cell c, double deg) {
        double[] p = TreeGhostPlan.rotate(c.ox(), c.oy(), c.oz(), deg, ux, uz), q = TreeGhostPlan.quat(deg, ux, uz);
        double sc = TreeGhostPlan.CELL + 0.04;
        return "{left_rotation:[" + f(q[0]) + "," + f(q[1]) + "," + f(q[2]) + "," + f(q[3]) + "],scale:[" + f(sc) + "," + f(sc) + "," + f(sc) + "],translation:[" + f(p[0] - 0.02) + "," + f(p[1] - 0.02) + "," + f(p[2] - 0.02) + "],right_rotation:[0f,0f,0f,1f]}";
    }

    public static void tick(MinecraftServer s) {
        if (phase == Phase.IDLE) return;
        ServerLevel lv = s.overworld();
        tick++;
        if (phase == Phase.SPAWN) {
            for (int k = 0; k < SPAWN_PER_TICK && spawned < cells.size(); k++, spawned++) {
                TreeGhostPlan.Cell c = cells.get(spawned);
                UUID id = UUID.randomUUID(); ids.add(id);
                long m = id.getMostSignificantBits(), l = id.getLeastSignificantBits();
                String uuid = "[I;" + (int) (m >> 32) + "," + (int) m + "," + (int) (l >> 32) + "," + (int) l + "]";
                String block = c.wood() ? "{Name:\"minecraft:oak_wood\",Properties:{axis:\"y\"}}" : "{Name:\"minecraft:oak_leaves\",Properties:{persistent:\"true\"}}";
                run(s, "summon minecraft:block_display " + d(px) + " " + d(py) + " " + d(pz) + " {UUID:" + uuid + ",Tags:[\"" + TAG + "\"],block_state:" + block + ",view_range:4f,width:300f,height:300f,transformation:" + transform(c, 0) + "}");
            }
            if (spawned >= cells.size()) { phase = Phase.TILT; tick = 0; }
            return;
        }
        if (phase == Phase.TILT) {
            int t = tick - TILT_DELAY;
            if (t >= 0 && t % STEP == 0 && stepAt != t && updated >= ids.size()) { stepAt = t; updated = 0; targetDeg = TreeGhostPlan.angle(Math.min(TILT_LEN, t + STEP), TILT_LEN); }
            if (stepAt >= 0 && updated < ids.size()) {
                for (int k = 0; k < CMD_PER_TICK && updated < ids.size(); k++, updated++)
                    run(s, "data merge entity " + ids.get(updated) + " {start_interpolation:0,interpolation_duration:" + STEP + ",transformation:" + transform(cells.get(updated), targetDeg) + "}");
            }
            if (stepAt % 30 == 0 && stepAt >= 0 && tick % 30 == 0) lv.playSound(null, px, py, pz, SoundEvents.WOOD_BREAK, SoundSource.AMBIENT, 10.0F, 0.4F);
            if (stepAt >= TILT_LEN - STEP && updated >= ids.size()) {                // landed
                phase = Phase.REST;
                lv.playSound(null, px + ux * 60, py, pz + uz * 60, com.mzcheckpoint.leviathan.WhaleSounds.IMPACT_FINAL, SoundSource.AMBIENT, 16.0F, 0.5F);
            }
            return;
        }
        // REST: the ghost lies until the real collapse is over and the felled replica has finished building, then it is removed
        if (++rest > 3600 || (!MapTreeFall.isFalling() && !FinaleReplica.busy() && FinaleReplica.exists(s))) clear(s);     // 3 min at most: a ghost can never stay
    }
}
