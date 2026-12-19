package com.mzcheckpoint.leviathan;

import net.minecraft.server.level.ServerLevel;

/**
 * The stomach acid as a smooth, animated liquid surface: a grid of 6x6 translucent display entities (tag mz_acid) whose height is
 * interpolated every few ticks, so it rises and falls continuously instead of in block steps. No blocks are placed and nothing is solid.
 * The damage stays in WhaleFinale (StomachCycle.submerged); this only draws the liquid. Cells poke into the walls, which are opaque, so the edge is hidden.
 */
final class AcidSurface {
    static final String TAG = "mz_acid";
    private static final int N = 8, CELL = 6;
    private static boolean spawned = false;
    private static double shown = -1;

    private static void run(ServerLevel sl, String cmd) {
        try { sl.getServer().getCommands().performPrefixedCommand(sl.getServer().createCommandSourceStack().withSuppressedOutput(), cmd); }
        catch (Throwable t) { System.out.println("[mzcheckpoint] acido visual: " + t); }
    }

    /** Call every tick of the stomach with the current acid height (blocks above the floor surface). */
    static void update(ServerLevel sl, FinaleGeometry g, double acid, long age) {
        if (acid <= 0.02) { if (spawned) clear(sl); return; }
        double y = g.floorTop() + 1.0;
        if (!spawned) {
            run(sl, "kill @e[tag=" + TAG + "]");
            double x0 = g.cx + 0.5 - N * CELL / 2.0, z0 = g.cz + 0.5 - N * CELL / 2.0;
            for (int i = 0; i < N; i++) for (int j = 0; j < N; j++)
                run(sl, "summon minecraft:block_display " + (x0 + i * CELL) + " " + y + " " + (z0 + j * CELL)
                    + " {Tags:[\"" + TAG + "\"],block_state:{Name:\"mzcheckpoint:whale_acid\"},brightness:{sky:15,block:15},view_range:2.0f,"
                    + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[" + CELL + "f,0.05f," + CELL + "f]}}");
            spawned = true; shown = -1;
        }
        if (age % 2 == 0 && Math.abs(acid - shown) > 0.01) {
            shown = acid;
            float h = (float) Math.max(0.05, acid);
            run(sl, "execute as @e[tag=" + TAG + "] run data merge entity @s {start_interpolation:0,interpolation_duration:4,transformation:{scale:[" + CELL + "f," + h + "f," + CELL + "f]}}");
        }
    }

    static void clear(ServerLevel sl) { run(sl, "kill @e[tag=" + TAG + "]"); spawned = false; shown = -1; }
}
