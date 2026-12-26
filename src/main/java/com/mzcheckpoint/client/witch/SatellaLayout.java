package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x2 (el render escala 1/2). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 256;
    static final int K = 2;
    static final float FEET_Y = 61.0F;
    static final Part[] PARTS = {
        new Part("head", "", 80, 39, -8.00F, -16.00F, -8.00F, 16.00F, 16.00F, 16.00F, 0.00F, 4.00F, 0.00F),
        new Part("hood", "head", 28, 0, -10.00F, -18.00F, -10.00F, 20.00F, 18.00F, 20.00F, 0.00F, 0.00F, 0.00F),
        new Part("hair_b1", "head", 68, 75, -9.00F, 0.00F, 0.00F, 18.00F, 16.00F, 4.00F, 0.00F, -6.00F, 10.40F),
        new Part("hair_b2", "hair_b1", 112, 75, -8.50F, 0.00F, 0.00F, 17.00F, 16.00F, 3.00F, 0.00F, 16.00F, 0.20F),
        new Part("hair_b3", "hair_b2", 152, 75, -7.50F, 0.00F, 0.00F, 15.00F, 14.00F, 3.00F, 0.00F, 16.00F, 0.20F),
        new Part("hair_b4", "hair_b3", 0, 96, -5.50F, 0.00F, 0.00F, 11.00F, 12.00F, 3.00F, 0.00F, 14.00F, 0.20F),
        new Part("hair_lock_r", "head", 0, 0, -2.00F, 0.00F, -1.50F, 4.00F, 36.00F, 3.00F, -8.60F, -7.00F, -5.20F),
        new Part("hair_lock_l", "head", 14, 0, -2.00F, 0.00F, -1.50F, 4.00F, 36.00F, 3.00F, 8.60F, -7.00F, -5.20F),
        new Part("body", "", 0, 39, -6.00F, 0.00F, -4.00F, 12.00F, 28.00F, 8.00F, 0.00F, 4.00F, 0.00F),
        new Part("shawl", "", 132, 96, -6.50F, 6.40F, -4.50F, 13.00F, 2.00F, 9.00F, 0.00F, 4.00F, 0.00F),
        new Part("skirt_1", "", 188, 75, -7.00F, 0.00F, -5.00F, 14.00F, 6.00F, 10.00F, 0.00F, 31.00F, 0.00F),
        new Part("skirt_2", "skirt_1", 0, 75, -9.50F, 0.00F, -7.50F, 19.00F, 6.00F, 15.00F, 0.00F, 6.00F, 0.00F),
        new Part("skirt_3", "skirt_2", 144, 39, -12.00F, 0.00F, -10.00F, 24.00F, 5.00F, 20.00F, 0.00F, 6.00F, 0.00F),
        new Part("wisp_0", "skirt_3", 176, 96, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, 11.20F, 4.00F, 0.00F),
        new Part("wisp_1", "skirt_3", 186, 96, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, 7.92F, 4.00F, 6.51F),
        new Part("wisp_2", "skirt_3", 196, 96, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, 0.00F, 4.00F, 9.20F),
        new Part("wisp_3", "skirt_3", 206, 96, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, -7.92F, 4.00F, 6.51F),
        new Part("wisp_4", "skirt_3", 216, 96, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, -11.20F, 4.00F, 0.00F),
        new Part("wisp_5", "skirt_3", 226, 96, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, -7.92F, 4.00F, -6.51F),
        new Part("wisp_6", "skirt_3", 236, 96, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, -0.00F, 4.00F, -9.20F),
        new Part("wisp_7", "skirt_3", 246, 96, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, 7.92F, 4.00F, -6.51F),
        new Part("leg_r", "", 40, 39, -2.50F, 0.00F, -2.50F, 5.00F, 28.00F, 5.00F, -3.40F, 33.00F, 0.00F),
        new Part("leg_l", "", 60, 39, -2.50F, 0.00F, -2.50F, 5.00F, 28.00F, 5.00F, 3.40F, 33.00F, 0.00F),
        new Part("arm_r", "", 108, 0, -2.00F, -2.00F, -2.00F, 4.00F, 34.00F, 4.00F, -8.40F, 6.00F, 0.00F),
        new Part("arm_l", "", 124, 0, -2.00F, -2.00F, -2.00F, 4.00F, 34.00F, 4.00F, 8.40F, 6.00F, 0.00F),
        new Part("sleeve_r", "arm_r", 28, 96, -3.50F, 6.00F, -3.50F, 7.00F, 6.00F, 7.00F, 0.00F, 0.00F, 0.00F),
        new Part("sleeve_l", "arm_l", 56, 96, -3.50F, 6.00F, -3.50F, 7.00F, 6.00F, 7.00F, 0.00F, 0.00F, 0.00F),
        new Part("cuff_r", "arm_r", 140, 0, -6.50F, 14.00F, -6.50F, 13.00F, 24.00F, 13.00F, 0.00F, 0.00F, 0.00F),
        new Part("cuff_l", "arm_l", 192, 0, -6.50F, 14.00F, -6.50F, 13.00F, 24.00F, 13.00F, 0.00F, 0.00F, 0.00F),
        new Part("gem_r", "", 84, 96, -4.00F, -4.00F, -2.00F, 8.00F, 8.00F, 4.00F, -9.20F, 34.00F, -5.80F),
        new Part("gem_l", "", 108, 96, -4.00F, -4.00F, -2.00F, 8.00F, 8.00F, 4.00F, 9.20F, 34.00F, -5.80F),
    };
}
