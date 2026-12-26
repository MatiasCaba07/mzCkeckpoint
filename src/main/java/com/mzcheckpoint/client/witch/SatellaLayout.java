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
        new Part("head", "", 0, 0, -8.00F, 0.00F, -6.40F, 16.00F, 24.00F, 12.00F, 0.00F, 0.00F, 0.00F),
        new Part("body_0", "", 56, 0, -12.00F, 0.00F, -6.00F, 24.00F, 4.00F, 12.00F, 0.00F, 13.00F, 0.00F),
        new Part("body_1", "", 128, 0, -12.50F, 0.00F, -6.00F, 25.00F, 4.00F, 12.00F, 0.00F, 17.00F, 0.00F),
        new Part("body_2", "", 0, 36, -12.50F, 0.00F, -6.00F, 25.00F, 4.00F, 12.00F, 0.00F, 21.00F, 0.00F),
        new Part("body_3", "", 74, 36, -12.00F, 0.00F, -6.00F, 24.00F, 4.00F, 12.00F, 0.00F, 25.00F, 0.00F),
        new Part("body_4", "", 146, 36, -12.50F, 0.00F, -6.00F, 25.00F, 4.00F, 12.00F, 0.00F, 29.00F, 0.00F),
        new Part("body_5", "", 0, 52, -12.00F, 0.00F, -6.00F, 24.00F, 4.00F, 12.00F, 0.00F, 33.00F, 0.00F),
        new Part("body_6", "", 72, 52, -11.50F, 0.00F, -6.00F, 23.00F, 4.00F, 12.00F, 0.00F, 37.00F, 0.00F),
        new Part("body_7", "", 142, 52, -12.00F, 0.00F, -6.00F, 24.00F, 4.00F, 12.00F, 0.00F, 41.00F, 0.00F),
        new Part("body_8", "", 0, 68, -11.00F, 0.00F, -6.00F, 22.00F, 4.00F, 12.00F, 0.00F, 45.00F, 0.00F),
        new Part("body_9", "", 68, 68, -11.50F, 0.00F, -6.00F, 23.00F, 4.00F, 12.00F, 0.00F, 49.00F, 0.00F),
        new Part("body_10", "", 138, 68, -10.50F, 0.00F, -6.00F, 21.00F, 4.00F, 12.00F, 0.00F, 53.00F, 0.00F),
        new Part("gem_r", "", 204, 68, -2.50F, -2.50F, -0.50F, 5.00F, 5.00F, 1.00F, -6.20F, 31.00F, -6.60F),
        new Part("gem_l", "", 216, 68, -2.50F, -2.50F, -0.50F, 5.00F, 5.00F, 1.00F, 6.20F, 31.00F, -6.60F),
    };
}
