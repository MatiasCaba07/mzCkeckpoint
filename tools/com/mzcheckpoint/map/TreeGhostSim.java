package com.mzcheckpoint.map;

import java.util.List;

public final class TreeGhostSim {
    static int bad = 0, n = 0;
    static void ok(boolean c, String m) { n++; if (!c) { bad++; System.out.println("FALLA: " + m); } }

    public static void main(String[] a) {
        // synthetic tree: trunk 3x3 up to y=60, leaves ball radius 10 around y=55
        TreeGhostPlan.Tree t = new TreeGhostPlan.Tree() {
            public boolean wood(int x, int y, int z) { return Math.abs(x) <= 1 && Math.abs(z) <= 1 && y >= 0 && y <= 60; }
            public boolean leaf(int x, int y, int z) { return !wood(x, y, z) && x * x + (y - 55) * (y - 55) + z * z <= 100; }
        };
        List<TreeGhostPlan.Cell> cs = TreeGhostPlan.build(t, -12, 12, 0, 70, -12, 12, 5, 0, 5, 0);
        ok(!cs.isEmpty() && cs.size() < 400, "celdas del arbol sintetico: " + cs.size());
        boolean allAboveStump = true, hasWood = false, hasLeaf = false;
        for (var c : cs) { if (c.oy() < 0) allAboveStump = false; if (c.wood()) hasWood = true; else hasLeaf = true; }
        ok(allAboveStump && hasWood && hasLeaf, "solo por encima del tocon, con madera y hojas");
        // rotation: the top of the trunk (0,60,0) ends lying along +X at 90 degrees, length preserved
        double[] r0 = TreeGhostPlan.rotate(0, 60, 0, 0), r90 = TreeGhostPlan.rotate(0, 60, 0, 90), r45 = TreeGhostPlan.rotate(0, 60, 0, 45);
        ok(Math.abs(r0[1] - 60) < 1e-9 && Math.abs(r0[0]) < 1e-9, "0 grados: sin cambio");
        ok(Math.abs(r90[0] - 60) < 1e-9 && Math.abs(r90[1]) < 1e-9, "90 grados: la copa queda tumbada hacia +X");
        ok(Math.abs(Math.hypot(r45[0], r45[1]) - 60) < 1e-9, "rigido: conserva la distancia al pivote");
        ok(TreeGhostPlan.angle(0, 240) == 0 && Math.abs(TreeGhostPlan.angle(240, 240) - 90) < 1e-9 && TreeGhostPlan.angle(120, 240) < 45, "angulo: arranca lento, acelera, termina en 90");
        double prev = 0; boolean mono = true; for (int i = 0; i <= 240; i += 10) { double v = TreeGhostPlan.angle(i, 240); if (v < prev) mono = false; prev = v; }
        ok(mono, "angulo monotono");
        // quaternion rotates +Y into the same direction as rotate()
        double[] q = TreeGhostPlan.quat(90); double qz = q[2], qw = q[3];
        double vx = 2 * qw * (-qz) * 0 + (-2 * qw * qz), vy = 1 - 2 * qz * qz;   // q * (0,1,0) for a z-axis rotation: (-2wz, 1-2z^2)
        ok(Math.abs(vx - 1) < 1e-9 && Math.abs(vy) < 1e-9, "cuaternion: +Y gira hacia +X");
        // real tree, if the manifest loads
        TreeManifest m = TreeManifest.get();
        if (m != null) {
            List<TreeGhostPlan.Cell> real = TreeGhostPlan.build(new TreeGhostPlan.Tree() {
                public boolean wood(int x, int y, int z) { return m.isWood(x, y, z); } public boolean leaf(int x, int y, int z) { return m.isLeaf(x, y, z); } },
                MapTree.X0, MapTree.X1, MapTree.Y0, MapTree.Y1, MapTree.Z0, MapTree.Z1, MapTree.STUMP_TOP_Y, MapTree.AXIS_X + 0.5, MapTree.STUMP_TOP_Y + 1, MapTree.AXIS_Z + 0.5);
            ok(real.size() > 1000 && real.size() < 3500, "arbol real: " + real.size() + " cubos (esperado entre 1000 y 3500)");
        } else System.out.println("(manifiesto no disponible en esta prueba: se omite el arbol real)");
        System.out.println(bad == 0 ? "OK " + n + " comprobaciones, 0 fallos" : "FALLO " + n + " comprobaciones, " + bad + " fallos");
        if (bad != 0) System.exit(1);
    }
}
