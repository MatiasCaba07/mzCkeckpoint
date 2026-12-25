package com.mzcheckpoint.map;

import java.util.ArrayList;
import java.util.List;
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
    /** OFF: the tilting copy left a standing "small tree" in the centre after the fall (reported by the user, cause not found yet). Only the real layer-by-layer collapse runs until it is diagnosed. */
    static final boolean ENABLED = false;
    static final int SPAWN_PER_TICK = 250, TILT_DELAY = 24, TILT_LEN = 260, STEP = 12, CMD_PER_TICK = 900;

    private enum Phase { IDLE, SPAWN, TILT, REST }
    private static Phase phase = Phase.IDLE;
    private static final List<TreeGhostPlan.Cell> cells = new ArrayList<>();
    private static final List<UUID> ids = new ArrayList<>();
    private static int spawned, updated, tick, stepAt = -1, rest;
    private static double px, py, pz;
    private static double targetDeg, ux = 1, uz = 0;

    /** Ghost cubes left in the world by earlier versions (or by a crash) are removed as soon as their chunk loads. */
    public static void registerPurge() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> { if (e.getTags().contains(TAG) && phase == Phase.IDLE) e.discard(); });
    }

    public static boolean active() { return phase != Phase.IDLE; }
    /** The ghost exists and is still being spawned (the real tree stays until it is complete). */
    public static boolean tilting() { return phase == Phase.SPAWN || phase == Phase.TILT; }
    public static boolean spawning() { return phase == Phase.SPAWN; }
    /** 1 = upright, 0 = landed (drives the whale's health and the real collapse while the ghost tilts). */
    public static double uprightFraction() { return phase == Phase.SPAWN ? 1.0 : phase == Phase.TILT ? Math.max(0.0, 1.0 - Math.max(0, tick - TILT_DELAY) / (double) TILT_LEN) : 0.0; }

    private static void run(MinecraftServer s, String cmd) {
        try { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), cmd); } catch (Throwable t) { System.out.println("[mzcheckpoint] arbol visual: " + t); }
    }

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
        if (!ENABLED || m == null) return;
        px = MapTree.AXIS_X + 0.5; py = MapTree.STUMP_TOP_Y + 1; pz = MapTree.AXIS_Z + 0.5;
        cells.addAll(TreeGhostPlan.build(new TreeGhostPlan.Tree() {
            public boolean wood(int x, int y, int z) { return m.isWood(x, y, z); }
            public boolean leaf(int x, int y, int z) { return m.isLeaf(x, y, z); }
        }, MapTree.X0, MapTree.X1, MapTree.Y0, MapTree.Y1, MapTree.Z0, MapTree.Z1, MapTree.STUMP_TOP_Y, px, py, pz));
        if (cells.isEmpty()) return;
        phase = Phase.SPAWN; spawned = 0; tick = 0; stepAt = -1;
        System.out.println("[mzcheckpoint] arbol visual: " + cells.size() + " cubos");
    }

    public static void tick(MinecraftServer s) {
        if (phase == Phase.IDLE) return;
        ServerLevel lv = s.overworld();
        tick++;
        if (phase == Phase.SPAWN) {
            for (int k = 0; k < SPAWN_PER_TICK && spawned < cells.size(); k++, spawned++) {
                TreeGhostPlan.Cell c = cells.get(spawned);
                UUID id = UUID.randomUUID(); ids.add(id);
                run(s, TreeGhostPlan.summon(c, id, px, py, pz, TAG));
            }
            if (spawned >= cells.size()) { phase = Phase.TILT; tick = 0; }
            return;
        }
        if (phase == Phase.TILT) {
            int t = tick - TILT_DELAY;
            if (t >= 0 && t % STEP == 0 && stepAt != t && updated >= ids.size()) { stepAt = t; updated = 0; targetDeg = TreeGhostPlan.angle(Math.min(TILT_LEN, t + STEP), TILT_LEN); }
            if (stepAt >= 0 && updated < ids.size()) {
                for (int k = 0; k < CMD_PER_TICK && updated < ids.size(); k++, updated++)
                    run(s, TreeGhostPlan.merge(ids.get(updated), cells.get(updated), targetDeg, ux, uz, STEP));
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
