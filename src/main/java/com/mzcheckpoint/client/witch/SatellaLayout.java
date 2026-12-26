package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x2 (el render escala 1/2). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 256;
    static final int K = 2;
    static final float FEET_Y = 48.0F;
    static final Part[] PARTS = {
        new Part("head", "", 28, 0, -8.00F, -16.00F, -8.00F, 16.00F, 16.00F, 16.00F, 0.00F, 4.00F, 0.00F),
        new Part("hair_cap", "head", 0, 33, -9.00F, -17.00F, -9.00F, 18.00F, 7.00F, 18.00F, 0.00F, 0.00F, 0.00F),
        new Part("ear_r", "head", 144, 77, -3.00F, -1.50F, -1.50F, 3.00F, 3.00F, 3.00F, -7.60F, -6.40F, 0.40F),
        new Part("ear_l", "head", 156, 77, 0.00F, -1.50F, -1.50F, 3.00F, 3.00F, 3.00F, 7.60F, -6.40F, 0.40F),
        new Part("hair_b1", "head", 140, 33, -9.00F, 0.00F, 0.00F, 18.00F, 16.00F, 4.00F, 0.00F, -13.00F, 8.00F),
        new Part("hair_b2", "hair_b1", 0, 58, -8.50F, 0.00F, 0.00F, 17.00F, 16.00F, 3.00F, 0.00F, 16.00F, 0.20F),
        new Part("hair_b3", "hair_b2", 40, 58, -7.50F, 0.00F, 0.00F, 15.00F, 16.00F, 3.00F, 0.00F, 16.00F, 0.20F),
        new Part("hair_b4", "hair_b3", 212, 58, -5.50F, 0.00F, 0.00F, 11.00F, 14.00F, 3.00F, 0.00F, 16.00F, 0.20F),
        new Part("hair_lock_r", "head", 0, 0, -2.00F, 0.00F, -1.50F, 4.00F, 30.00F, 3.00F, -9.20F, -7.00F, -5.20F),
        new Part("hair_lock_l", "head", 14, 0, -2.00F, 0.00F, -1.50F, 4.00F, 30.00F, 3.00F, 9.20F, -7.00F, -5.20F),
        new Part("body", "", 92, 0, -6.00F, 0.00F, -4.00F, 12.00F, 22.00F, 8.00F, 0.00F, 4.00F, 0.00F),
        new Part("shawl", "", 56, 77, -9.00F, -1.00F, -5.00F, 18.00F, 5.00F, 10.00F, 0.00F, 4.00F, 0.00F),
        new Part("skirt_1", "", 184, 33, -7.00F, 0.00F, -5.00F, 14.00F, 10.00F, 10.00F, 0.00F, 25.00F, 0.00F),
        new Part("skirt_2", "skirt_1", 72, 33, -9.50F, 0.00F, -7.50F, 19.00F, 10.00F, 15.00F, 0.00F, 10.00F, 0.00F),
        new Part("skirt_3", "skirt_2", 164, 0, -12.00F, 0.00F, -10.00F, 24.00F, 6.00F, 20.00F, 0.00F, 10.00F, 0.00F),
        new Part("wisp_0", "skirt_3", 76, 58, -2.00F, 0.00F, -0.50F, 4.00F, 18.00F, 1.00F, 11.20F, 5.20F, 0.00F),
        new Part("wisp_1", "skirt_3", 86, 58, -2.00F, 0.00F, -0.50F, 4.00F, 18.00F, 1.00F, 7.92F, 5.20F, 6.51F),
        new Part("wisp_2", "skirt_3", 96, 58, -2.00F, 0.00F, -0.50F, 4.00F, 18.00F, 1.00F, 0.00F, 5.20F, 9.20F),
        new Part("wisp_3", "skirt_3", 106, 58, -2.00F, 0.00F, -0.50F, 4.00F, 18.00F, 1.00F, -7.92F, 5.20F, 6.51F),
        new Part("wisp_4", "skirt_3", 116, 58, -2.00F, 0.00F, -0.50F, 4.00F, 18.00F, 1.00F, -11.20F, 5.20F, 0.00F),
        new Part("wisp_5", "skirt_3", 126, 58, -2.00F, 0.00F, -0.50F, 4.00F, 18.00F, 1.00F, -7.92F, 5.20F, -6.51F),
        new Part("wisp_6", "skirt_3", 136, 58, -2.00F, 0.00F, -0.50F, 4.00F, 18.00F, 1.00F, -0.00F, 5.20F, -9.20F),
        new Part("wisp_7", "skirt_3", 146, 58, -2.00F, 0.00F, -0.50F, 4.00F, 18.00F, 1.00F, 7.92F, 5.20F, -6.51F),
        new Part("arm_r", "", 132, 0, -2.00F, -2.00F, -2.00F, 4.00F, 26.00F, 4.00F, -8.40F, 6.00F, 0.00F),
        new Part("arm_l", "", 148, 0, -2.00F, -2.00F, -2.00F, 4.00F, 26.00F, 4.00F, 8.40F, 6.00F, 0.00F),
        new Part("sleeve_r", "arm_r", 156, 58, -3.50F, -3.00F, -3.50F, 7.00F, 11.00F, 7.00F, 0.00F, 0.00F, 0.00F),
        new Part("sleeve_l", "arm_l", 184, 58, -3.50F, -3.00F, -3.50F, 7.00F, 11.00F, 7.00F, 0.00F, 0.00F, 0.00F),
        new Part("cuff_r", "arm_r", 0, 77, -3.50F, 11.00F, -3.50F, 7.00F, 9.00F, 7.00F, 0.00F, 0.00F, 0.00F),
        new Part("gem_r", "", 112, 77, -3.00F, -3.00F, -1.00F, 6.00F, 6.00F, 2.00F, -9.20F, 15.00F, -6.80F),
        new Part("gem_l", "", 128, 77, -3.00F, -3.00F, -1.00F, 6.00F, 6.00F, 2.00F, 9.20F, 15.00F, -6.80F),
        new Part("cuff_l", "arm_l", 28, 77, -3.50F, 11.00F, -3.50F, 7.00F, 9.00F, 7.00F, 0.00F, 0.00F, 0.00F),
    };
}
