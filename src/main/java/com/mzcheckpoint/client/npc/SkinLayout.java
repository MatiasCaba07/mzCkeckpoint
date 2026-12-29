package com.mzcheckpoint.client.npc;

/** Distribución estándar de una skin de Minecraft de 64x64 (brazos finos, de 3 px), con sus capas exteriores. */
final class SkinLayout {
    private SkinLayout() {}
    static final int TEX = 64;

    static final NpcLayouts.Part[] PARTS = {
        part("body", "", 0, 12),
        part("head", "body", 0, -12, cube(0, 0, -4, -8, -4, 8, 8, 8, 0F), cube(32, 0, -4, -8, -4, 8, 8, 8, 0.5F)),
        part("torso", "body", 0, -12, cube(16, 16, -4, 0, -2, 8, 12, 4, 0F), cube(16, 32, -4, 0, -2, 8, 12, 4, 0.25F)),
        part("right_arm", "body", -5, -10, cube(40, 16, -2, -2, -2, 3, 12, 4, 0F), cube(40, 32, -2, -2, -2, 3, 12, 4, 0.25F)),
        part("left_arm", "body", 5, -10, cube(32, 48, -1, -2, -2, 3, 12, 4, 0F), cube(48, 48, -1, -2, -2, 3, 12, 4, 0.25F)),
        part("right_leg", "body", -1.9F, 0, cube(0, 16, -2, 0, -2, 4, 12, 4, 0F), cube(0, 32, -2, 0, -2, 4, 12, 4, 0.25F)),
        part("left_leg", "body", 1.9F, 0, cube(16, 48, -2, 0, -2, 4, 12, 4, 0F), cube(0, 48, -2, 0, -2, 4, 12, 4, 0.25F))
    };

    private static NpcLayouts.Part part(String name, String parent, float px, float py, NpcLayouts.Cube... cubes) {
        return new NpcLayouts.Part(name, parent, px, py, 0F, 0F, 0F, 0F, cubes);
    }

    private static NpcLayouts.Cube cube(int u, int v, float x, float y, float z, float w, float h, float d, float g) {
        return new NpcLayouts.Cube(u, v, x, y, z, w, h, d, g, false);
    }
}
