package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x2 (el render escala 1/2). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 256;
    static final int K = 2;
    static final Part[] PARTS = {
        new Part("head", "", 0, 38, -8.00F, -16.00F, -8.00F, 16.00F, 16.00F, 16.00F, 0.00F, 4.00F, 0.00F),
        new Part("hood", "head", 0, 0, -10.00F, -18.00F, -10.00F, 20.00F, 18.00F, 20.00F, 0.00F, 0.00F, 0.00F),
        new Part("hair_b1", "head", 156, 70, -9.00F, 0.00F, 0.00F, 18.00F, 16.00F, 4.00F, 0.00F, -6.00F, 10.40F),
        new Part("hair_b2", "hair_b1", 200, 70, -8.50F, 0.00F, 0.00F, 17.00F, 14.00F, 3.00F, 0.00F, 16.00F, 0.20F),
        new Part("hair_b3", "hair_b2", 48, 95, -7.50F, 0.00F, 0.00F, 15.00F, 12.00F, 3.00F, 0.00F, 14.00F, 0.20F),
        new Part("hair_b4", "hair_b3", 84, 95, -5.50F, 0.00F, 0.00F, 11.00F, 10.00F, 3.00F, 0.00F, 12.00F, 0.20F),
        new Part("hair_lock_r", "head", 80, 0, -2.00F, 0.00F, -1.50F, 4.00F, 30.00F, 3.00F, -8.60F, -7.00F, -5.20F),
        new Part("hair_lock_l", "head", 94, 0, -2.00F, 0.00F, -1.50F, 4.00F, 30.00F, 3.00F, 8.60F, -7.00F, -5.20F),
        new Part("body", "", 64, 38, -6.00F, 0.00F, -4.00F, 12.00F, 22.00F, 8.00F, 0.00F, 4.00F, 0.00F),
        new Part("shawl", "", 0, 111, -6.50F, 6.40F, -4.50F, 13.00F, 2.00F, 9.00F, 0.00F, 4.00F, 0.00F),
        new Part("skirt_1", "", 0, 95, -7.00F, 0.00F, -5.00F, 14.00F, 6.00F, 10.00F, 0.00F, 25.00F, 0.00F),
        new Part("skirt_2", "skirt_1", 88, 70, -9.50F, 0.00F, -7.50F, 19.00F, 6.00F, 15.00F, 0.00F, 6.00F, 0.00F),
        new Part("skirt_3", "skirt_2", 0, 70, -12.00F, 0.00F, -10.00F, 24.00F, 5.00F, 20.00F, 0.00F, 6.00F, 0.00F),
        new Part("wisp_0", "skirt_3", 44, 111, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, 11.20F, 4.00F, 0.00F),
        new Part("wisp_1", "skirt_3", 54, 111, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, 7.92F, 4.00F, 6.51F),
        new Part("wisp_2", "skirt_3", 64, 111, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, 0.00F, 4.00F, 9.20F),
        new Part("wisp_3", "skirt_3", 74, 111, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, -7.92F, 4.00F, 6.51F),
        new Part("wisp_4", "skirt_3", 84, 111, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, -11.20F, 4.00F, 0.00F),
        new Part("wisp_5", "skirt_3", 94, 111, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, -7.92F, 4.00F, -6.51F),
        new Part("wisp_6", "skirt_3", 104, 111, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, -0.00F, 4.00F, -9.20F),
        new Part("wisp_7", "skirt_3", 114, 111, -2.00F, 0.00F, -0.50F, 4.00F, 9.00F, 1.00F, 7.92F, 4.00F, -6.51F),
        new Part("leg_r", "", 136, 38, -2.50F, 0.00F, -2.50F, 5.00F, 21.00F, 5.00F, -3.40F, 27.00F, 0.00F),
        new Part("leg_l", "", 156, 38, -2.50F, 0.00F, -2.50F, 5.00F, 21.00F, 5.00F, 3.40F, 27.00F, 0.00F),
        new Part("arm_r", "", 104, 38, -2.00F, -2.00F, -2.00F, 4.00F, 26.00F, 4.00F, -8.40F, 6.00F, 0.00F),
        new Part("arm_l", "", 120, 38, -2.00F, -2.00F, -2.00F, 4.00F, 26.00F, 4.00F, 8.40F, 6.00F, 0.00F),
        new Part("sleeve_r", "arm_r", 112, 95, -3.50F, 5.00F, -3.50F, 7.00F, 6.00F, 7.00F, 0.00F, 0.00F, 0.00F),
        new Part("sleeve_l", "arm_l", 140, 95, -3.50F, 5.00F, -3.50F, 7.00F, 6.00F, 7.00F, 0.00F, 0.00F, 0.00F),
        new Part("cuff_r", "arm_r", 108, 0, -6.50F, 11.00F, -6.50F, 13.00F, 20.00F, 13.00F, 0.00F, 0.00F, 0.00F),
        new Part("cuff_l", "arm_l", 160, 0, -6.50F, 11.00F, -6.50F, 13.00F, 20.00F, 13.00F, 0.00F, 0.00F, 0.00F),
        new Part("gem_r", "", 168, 95, -4.00F, -4.00F, -2.00F, 8.00F, 8.00F, 4.00F, -9.20F, 26.00F, -5.80F),
        new Part("gem_l", "", 192, 95, -4.00F, -4.00F, -2.00F, 8.00F, 8.00F, 4.00F, 9.20F, 26.00F, -5.80F),
    };
}
