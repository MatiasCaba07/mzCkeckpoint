package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x1 (el render escala 1/1). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 256;
    static final int K = 1;
    static final float FEET_Y = 57.0F;
    static final int BODY_SLICES = 11;
    static final Part[] PARTS = {
        new Part("head", "", 0, 0, -5.50F, 0.00F, -4.90F, 11.00F, 24.00F, 9.00F, 0.00F, 0.00F, 0.00F),
        new Part("mask", "", 40, 0, -5.50F, 10.00F, -5.50F, 11.00F, 13.00F, 1.00F, 0.00F, 0.00F, 0.00F),
        new Part("body_0", "", 64, 0, -8.00F, 0.00F, -4.50F, 16.00F, 4.00F, 9.00F, 0.00F, 13.00F, 0.00F),
        new Part("body_1", "", 114, 0, -8.50F, 0.00F, -4.50F, 17.00F, 4.00F, 9.00F, 0.00F, 17.00F, 0.00F),
        new Part("body_2", "", 166, 0, -8.50F, 0.00F, -4.50F, 17.00F, 4.00F, 9.00F, 0.00F, 21.00F, 0.00F),
        new Part("body_3", "", 0, 33, -8.00F, 0.00F, -4.50F, 16.00F, 4.00F, 9.00F, 0.00F, 25.00F, 0.00F),
        new Part("body_4", "", 50, 33, -8.50F, 0.00F, -4.50F, 17.00F, 4.00F, 9.00F, 0.00F, 29.00F, 0.00F),
        new Part("body_5", "", 102, 33, -8.00F, 0.00F, -4.50F, 16.00F, 4.00F, 9.00F, 0.00F, 33.00F, 0.00F),
        new Part("body_6", "", 152, 33, -7.50F, 0.00F, -4.50F, 15.00F, 4.00F, 9.00F, 0.00F, 37.00F, 0.00F),
        new Part("body_7", "", 200, 33, -8.00F, 0.00F, -4.50F, 16.00F, 4.00F, 9.00F, 0.00F, 41.00F, 0.00F),
        new Part("body_8", "", 0, 46, -7.00F, 0.00F, -4.50F, 14.00F, 4.00F, 9.00F, 0.00F, 45.00F, 0.00F),
        new Part("body_9", "", 46, 46, -7.50F, 0.00F, -4.50F, 15.00F, 4.00F, 9.00F, 0.00F, 49.00F, 0.00F),
        new Part("body_10", "", 94, 46, -6.50F, 0.00F, -4.50F, 13.00F, 4.00F, 9.00F, 0.00F, 53.00F, 0.00F),
        new Part("gem_r", "", 138, 46, -2.50F, -2.50F, -0.50F, 5.00F, 5.00F, 1.00F, -4.80F, 31.00F, -4.70F),
        new Part("gem_l", "", 150, 46, -2.50F, -2.50F, -0.50F, 5.00F, 5.00F, 1.00F, 4.80F, 31.00F, -4.70F),
    };
}
