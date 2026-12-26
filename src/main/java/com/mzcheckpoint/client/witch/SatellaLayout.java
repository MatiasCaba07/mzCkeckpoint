package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de Satella (M2). Unidades x4 (el render escala 1/4). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 512;
    static final int K = 4;
    static final float FEET_Y = 140.0F;
    static final Part[] PARTS = {
        new Part("head", "", 0, 0, -17.00F, -34.00F, -22.00F, 34.00F, 34.00F, 36.00F, 0.00F, 34.00F, 0.00F),
        new Part("strand_r", "", 216, 70, -3.00F, 0.00F, -3.00F, 6.00F, 34.00F, 6.00F, -11.00F, 28.00F, -13.40F),
        new Part("strand_l", "", 240, 70, -3.00F, 0.00F, -3.00F, 6.00F, 34.00F, 6.00F, 9.00F, 28.00F, -13.40F),
        new Part("shelf", "", 264, 70, -22.00F, -4.00F, -14.00F, 44.00F, 8.00F, 28.00F, 0.00F, 38.00F, 0.00F),
        new Part("body", "", 120, 70, -14.00F, 0.00F, -10.00F, 28.00F, 26.00F, 20.00F, 0.00F, 42.00F, 0.00F),
        new Part("skirt_1", "", 0, 70, -18.00F, 0.00F, -12.00F, 36.00F, 36.00F, 24.00F, 0.00F, 68.00F, 0.00F),
        new Part("skirt_2", "skirt_1", 140, 0, -24.00F, 0.00F, -16.00F, 48.00F, 36.00F, 32.00F, 0.00F, 36.00F, 0.00F),
        new Part("arm_r", "", 300, 0, -6.00F, 0.00F, -14.00F, 12.00F, 44.00F, 24.00F, -20.00F, 42.00F, 0.00F),
        new Part("arm_l", "", 372, 0, -6.00F, 0.00F, -14.00F, 12.00F, 44.00F, 24.00F, 20.00F, 42.00F, 0.00F),
    };
}
