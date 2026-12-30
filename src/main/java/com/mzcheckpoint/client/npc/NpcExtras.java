package com.mzcheckpoint.client.npc;

import java.util.Map;

/** GENERADO por tools/npc/chicas_3d.py (no editar a mano): piezas en 3D que se suman al modelo de Emilia. */
final class NpcExtras {
    private NpcExtras() {}
    static final int TEX = 256;

    private static final NpcLayouts.Part[] EMILIA = {
        new NpcLayouts.Part("x_head", "head", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new NpcLayouts.Cube[] {new NpcLayouts.Cube(128, 0, -4.5000F, -9.5000F, -4.5000F, 9.0000F, 1.0000F, 9.0000F, 0.0000F, false), new NpcLayouts.Cube(164, 0, -3.5000F, -10.5000F, -3.5000F, 7.0000F, 1.0000F, 7.0000F, 0.0000F, false), new NpcLayouts.Cube(192, 0, -4.5000F, -9.0000F, -5.5000F, 2.0000F, 3.0000F, 1.0000F, 0.0000F, false), new NpcLayouts.Cube(198, 0, -2.5000F, -9.0000F, -5.5000F, 2.0000F, 2.0000F, 1.0000F, 0.0000F, false), new NpcLayouts.Cube(204, 0, -0.5000F, -9.0000F, -5.5000F, 1.0000F, 4.0000F, 1.0000F, 0.0000F, false), new NpcLayouts.Cube(208, 0, 0.5000F, -9.0000F, -5.5000F, 2.0000F, 2.0000F, 1.0000F, 0.0000F, false), new NpcLayouts.Cube(214, 0, 2.5000F, -9.0000F, -5.5000F, 2.0000F, 3.0000F, 1.0000F, 0.0000F, false), new NpcLayouts.Cube(220, 0, -5.5000F, -7.0000F, -4.0000F, 1.0000F, 14.0000F, 2.0000F, 0.0000F, false), new NpcLayouts.Cube(226, 0, 4.5000F, -7.0000F, -4.0000F, 1.0000F, 14.0000F, 2.0000F, 0.0000F, false), new NpcLayouts.Cube(232, 0, -6.5000F, -7.0000F, -2.0000F, 1.0000F, 2.0000F, 2.0000F, 0.0000F, false), new NpcLayouts.Cube(238, 0, -6.5000F, -9.0000F, -1.5000F, 1.0000F, 2.0000F, 1.0000F, 0.0000F, false), new NpcLayouts.Cube(242, 0, -6.5000F, -5.0000F, -1.5000F, 1.0000F, 2.0000F, 1.0000F, 0.0000F, false), new NpcLayouts.Cube(246, 0, -6.5000F, -6.5000F, -4.0000F, 1.0000F, 1.0000F, 2.0000F, 0.0000F, false), new NpcLayouts.Cube(128, 16, -6.5000F, -6.5000F, 0.0000F, 1.0000F, 1.0000F, 2.0000F, 0.0000F, false), new NpcLayouts.Cube(134, 16, -7.0000F, -6.5000F, -1.5000F, 1.0000F, 1.0000F, 1.0000F, 0.0000F, false)}),
        new NpcLayouts.Part("x_hair_tips", "head", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new NpcLayouts.Cube[] {new NpcLayouts.Cube(138, 16, -3.5000F, 17.0000F, 0.5000F, 2.0000F, 3.0000F, 3.0000F, 0.0000F, false), new NpcLayouts.Cube(148, 16, -0.5000F, 17.0000F, 0.5000F, 2.0000F, 5.0000F, 3.0000F, 0.0000F, false), new NpcLayouts.Cube(158, 16, 2.0000F, 17.0000F, 0.5000F, 2.0000F, 2.0000F, 3.0000F, 0.0000F, false)}),
        new NpcLayouts.Part("x_brooch", "torso", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new NpcLayouts.Cube[] {new NpcLayouts.Cube(168, 16, -0.5000F, 0.5000F, -5.0000F, 1.0000F, 1.0000F, 1.0000F, 0.0000F, false)}),
        new NpcLayouts.Part("x_sleeve_right", "right_arm", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new NpcLayouts.Cube[] {new NpcLayouts.Cube(172, 16, -3.0000F, -3.0000F, -3.0000F, 5.0000F, 4.0000F, 6.0000F, 0.0000F, false), new NpcLayouts.Cube(194, 16, -2.5000F, 7.0000F, -2.5000F, 4.0000F, 2.0000F, 5.0000F, 0.4000F, false)}),
        new NpcLayouts.Part("x_sleeve_left", "left_arm", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new NpcLayouts.Cube[] {new NpcLayouts.Cube(212, 16, -2.0000F, -3.0000F, -3.0000F, 5.0000F, 4.0000F, 6.0000F, 0.0000F, false), new NpcLayouts.Cube(234, 16, -1.5000F, 7.0000F, -2.5000F, 4.0000F, 2.0000F, 5.0000F, 0.4000F, false)}),
        new NpcLayouts.Part("x_boot_right", "right_leg", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new NpcLayouts.Cube[] {new NpcLayouts.Cube(128, 26, -2.0000F, 9.0000F, -2.0000F, 4.0000F, 3.0000F, 4.0000F, 0.4500F, false)}),
        new NpcLayouts.Part("x_boot_left", "left_leg", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new NpcLayouts.Cube[] {new NpcLayouts.Cube(144, 26, -2.0000F, 9.0000F, -2.0000F, 4.0000F, 3.0000F, 4.0000F, 0.4500F, false)}),
    };
    static final Map<String, NpcLayouts.Part[]> ALL = Map.of("emilia", EMILIA);
}
