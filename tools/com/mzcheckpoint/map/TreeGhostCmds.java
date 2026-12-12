package com.mzcheckpoint.map;

import java.util.UUID;

/** Prints the exact vanilla commands the visible tree fall uses (for 4 cubes: wood + leaves, rest pose and a 60-degree tilt towards a diagonal), one per line, for the smoke test to run on a real server. */
public final class TreeGhostCmds {
    public static void main(String[] a) {
        String px = a.length > 0 ? a[0] : "0.5", py = a.length > 1 ? a[1] : "70", pz = a.length > 2 ? a[2] : "0.5";
        double x = Double.parseDouble(px), y = Double.parseDouble(py), z = Double.parseDouble(pz);
        TreeGhostPlan.Cell[] cs = { new TreeGhostPlan.Cell(0, 0, 0, true), new TreeGhostPlan.Cell(0, 6, 0, true), new TreeGhostPlan.Cell(-6, 12, 6, false), new TreeGhostPlan.Cell(6, 18, -6, false) };
        double u = Math.sqrt(0.5);
        for (int i = 0; i < cs.length; i++) {
            UUID id = new UUID(0x1234567800000000L + i, 0xABCDEF0000000000L + i);
            System.out.println("S " + id + " " + TreeGhostPlan.summon(cs[i], id, x, y, z, "mz_treefall"));
            System.out.println("M " + id + " " + TreeGhostPlan.merge(id, cs[i], 60, u, u, 10));
        }
    }
}
