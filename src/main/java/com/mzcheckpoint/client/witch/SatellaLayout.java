package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de Satella (M2). Unidades x4 (el render escala 1/4). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 512;
    static final int K = 4;
    static final float FEET_Y = 140.0F;
    static final Part[] PARTS = {
        new Part("head", "", 96, 0, -20.00F, -18.00F, -22.00F, 40.00F, 18.00F, 36.00F, 0.00F, 34.00F, 0.00F),
        new Part("hood_2", "head", 288, 60, -15.00F, -26.00F, -22.00F, 30.00F, 8.00F, 34.00F, 0.00F, 0.00F, 0.00F),
        new Part("hood_1", "head", 144, 108, -12.00F, -34.00F, -18.00F, 24.00F, 8.00F, 24.00F, 0.00F, 0.00F, 0.00F),
        new Part("strand_r", "", 416, 60, -3.00F, 0.00F, -3.00F, 6.00F, 34.00F, 6.00F, -11.00F, 28.00F, -13.40F),
        new Part("strand_l", "", 440, 60, -3.00F, 0.00F, -3.00F, 6.00F, 34.00F, 6.00F, 9.00F, 28.00F, -13.40F),
        new Part("shelf", "", 0, 108, -22.00F, -4.00F, -14.00F, 44.00F, 8.00F, 28.00F, 0.00F, 38.00F, 0.00F),
        new Part("body", "", 0, 0, -14.00F, 0.00F, -10.00F, 28.00F, 40.00F, 20.00F, 0.00F, 42.00F, 0.00F),
        new Part("skirt_1", "", 160, 60, -20.00F, 0.00F, -12.00F, 40.00F, 22.00F, 24.00F, 0.00F, 82.00F, 0.00F),
        new Part("skirt_2", "", 248, 0, -22.00F, 0.00F, -15.00F, 44.00F, 20.00F, 28.00F, 0.00F, 104.00F, 0.00F),
        new Part("skirt_3", "", 0, 60, -24.00F, 0.00F, -18.00F, 48.00F, 16.00F, 32.00F, 0.00F, 124.00F, 0.00F),
        new Part("arm_r_0", "", 240, 108, -2.00F, 0.00F, -10.00F, 8.00F, 10.00F, 20.00F, -20.00F, 42.00F, 0.00F),
        new Part("arm_l_0", "", 296, 108, -6.00F, 0.00F, -10.00F, 8.00F, 10.00F, 20.00F, 20.00F, 42.00F, 0.00F),
        new Part("arm_r_1", "", 0, 144, 4.00F, 10.00F, -10.00F, 2.00F, 4.00F, 20.00F, -20.00F, 42.00F, 0.00F),
        new Part("arm_l_1", "", 44, 144, -6.00F, 10.00F, -10.00F, 2.00F, 4.00F, 20.00F, 20.00F, 42.00F, 0.00F),
        new Part("arm_r_2", "", 88, 144, 2.00F, 14.00F, -10.00F, 4.00F, 4.00F, 20.00F, -20.00F, 42.00F, 0.00F),
        new Part("arm_l_2", "", 136, 144, -6.00F, 14.00F, -10.00F, 4.00F, 4.00F, 20.00F, 20.00F, 42.00F, 0.00F),
        new Part("arm_r_3", "", 184, 144, 0.00F, 18.00F, -10.00F, 6.00F, 4.00F, 20.00F, -20.00F, 42.00F, 0.00F),
        new Part("arm_l_3", "", 236, 144, -6.00F, 18.00F, -10.00F, 6.00F, 4.00F, 20.00F, 20.00F, 42.00F, 0.00F),
        new Part("arm_r_4", "", 288, 144, -2.00F, 22.00F, -10.00F, 8.00F, 4.00F, 20.00F, -20.00F, 42.00F, 0.00F),
        new Part("arm_l_4", "", 344, 144, -6.00F, 22.00F, -10.00F, 8.00F, 4.00F, 20.00F, 20.00F, 42.00F, 0.00F),
        new Part("arm_r_5", "", 400, 144, -4.00F, 26.00F, -10.00F, 10.00F, 4.00F, 20.00F, -20.00F, 42.00F, 0.00F),
        new Part("arm_l_5", "", 0, 168, -6.00F, 26.00F, -10.00F, 10.00F, 4.00F, 20.00F, 20.00F, 42.00F, 0.00F),
        new Part("arm_r_6", "", 352, 108, -6.00F, 30.00F, -10.00F, 12.00F, 5.00F, 20.00F, -20.00F, 42.00F, 0.00F),
        new Part("arm_l_6", "", 416, 108, -6.00F, 30.00F, -10.00F, 12.00F, 5.00F, 20.00F, 20.00F, 42.00F, 0.00F),
        new Part("hand_r", "", 60, 168, -2.00F, 35.00F, -7.00F, 8.00F, 5.00F, 12.00F, -20.00F, 42.00F, 0.00F),
        new Part("hand_l", "", 100, 168, -6.00F, 35.00F, -7.00F, 8.00F, 5.00F, 12.00F, 20.00F, 42.00F, 0.00F),
    };
}
