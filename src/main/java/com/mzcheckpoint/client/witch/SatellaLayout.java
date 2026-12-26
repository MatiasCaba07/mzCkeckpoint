package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x2 (el render escala 1/2). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 256;
    static final int K = 2;
    static final float FEET_Y = 62.0F;
    static final Part[] PARTS = {
        new Part("head", "", 0, 0, -13.00F, 0.00F, -7.00F, 26.00F, 30.00F, 14.00F, 0.00F, 0.00F, 0.00F),
        new Part("body", "", 80, 0, -12.00F, 0.00F, -6.00F, 24.00F, 16.00F, 12.00F, 0.00F, 30.00F, 0.00F),
        new Part("low", "", 152, 0, -9.00F, 0.00F, -5.00F, 18.00F, 10.00F, 10.00F, 0.00F, 46.00F, 0.00F),
        new Part("strand_0", "low", 40, 44, -1.50F, 0.00F, -0.50F, 3.00F, 8.00F, 1.00F, -6.30F, 10.00F, -2.00F),
        new Part("strand_1", "low", 224, 0, -1.50F, 0.00F, -0.50F, 3.00F, 10.00F, 1.00F, -3.60F, 10.00F, 1.60F),
        new Part("strand_2", "low", 208, 0, -1.50F, 0.00F, -0.50F, 3.00F, 12.00F, 1.00F, -0.90F, 10.00F, -0.80F),
        new Part("strand_3", "low", 48, 44, -1.50F, 0.00F, -0.50F, 3.00F, 8.00F, 1.00F, 1.80F, 10.00F, 1.20F),
        new Part("strand_4", "low", 232, 0, -1.50F, 0.00F, -0.50F, 3.00F, 10.00F, 1.00F, 4.50F, 10.00F, -1.60F),
        new Part("strand_5", "low", 216, 0, -1.50F, 0.00F, -0.50F, 3.00F, 12.00F, 1.00F, 6.30F, 10.00F, 1.00F),
        new Part("gem_r", "", 0, 44, -4.00F, -4.00F, -1.00F, 8.00F, 8.00F, 2.00F, -9.20F, 38.00F, -7.20F),
        new Part("gem_l", "", 20, 44, -4.00F, -4.00F, -1.00F, 8.00F, 8.00F, 2.00F, 9.20F, 38.00F, -7.20F),
    };
}
