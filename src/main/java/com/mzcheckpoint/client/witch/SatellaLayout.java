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
        new Part("body_0", "", 40, 0, -8.00F, 0.00F, -4.50F, 16.00F, 4.00F, 9.00F, 0.00F, 13.00F, 0.00F),
        new Part("body_1", "", 90, 0, -8.50F, 0.00F, -4.50F, 17.00F, 4.00F, 9.00F, 0.00F, 17.00F, 0.00F),
        new Part("body_2", "", 142, 0, -8.50F, 0.00F, -4.50F, 17.00F, 4.00F, 9.00F, 0.00F, 21.00F, 0.00F),
        new Part("body_3", "", 194, 0, -8.00F, 0.00F, -4.50F, 16.00F, 4.00F, 9.00F, 0.00F, 25.00F, 0.00F),
        new Part("body_4", "", 0, 33, -8.50F, 0.00F, -4.50F, 17.00F, 4.00F, 9.00F, 0.00F, 29.00F, 0.00F),
        new Part("body_5", "", 52, 33, -8.00F, 0.00F, -4.50F, 16.00F, 4.00F, 9.00F, 0.00F, 33.00F, 0.00F),
        new Part("body_6", "", 102, 33, -7.50F, 0.00F, -4.50F, 15.00F, 4.00F, 9.00F, 0.00F, 37.00F, 0.00F),
        new Part("body_7", "", 150, 33, -8.00F, 0.00F, -4.50F, 16.00F, 4.00F, 9.00F, 0.00F, 41.00F, 0.00F),
        new Part("body_8", "", 200, 33, -7.00F, 0.00F, -4.50F, 14.00F, 4.00F, 9.00F, 0.00F, 45.00F, 0.00F),
        new Part("body_9", "", 0, 46, -7.50F, 0.00F, -4.50F, 15.00F, 4.00F, 9.00F, 0.00F, 49.00F, 0.00F),
        new Part("body_10", "", 48, 46, -6.50F, 0.00F, -4.50F, 13.00F, 4.00F, 9.00F, 0.00F, 53.00F, 0.00F),
        new Part("gem_r", "", 12, 59, -2.50F, -2.50F, -0.50F, 5.00F, 5.00F, 1.00F, -4.80F, 31.00F, -4.70F),
        new Part("gem_l", "", 24, 59, -2.50F, -2.50F, -0.50F, 5.00F, 5.00F, 1.00F, 4.80F, 31.00F, -4.70F),
        new Part("tent_r0", "", 140, 46, -1.50F, 0.00F, -1.50F, 3.00F, 9.00F, 3.00F, -9.00F, 20.00F, -0.50F),
        new Part("tent_r1", "tent_r0", 152, 46, -1.50F, 0.00F, -1.50F, 3.00F, 9.00F, 3.00F, 0.00F, 9.00F, 0.00F),
        new Part("tent_r2", "tent_r1", 204, 46, -1.00F, 0.00F, -1.00F, 2.00F, 8.00F, 2.00F, 0.00F, 9.00F, 0.00F),
        new Part("hand_r", "tent_r2", 220, 46, -2.00F, 0.00F, -1.00F, 4.00F, 5.00F, 2.00F, 0.00F, 8.00F, 0.00F),
        new Part("tent_l0", "", 164, 46, -1.50F, 0.00F, -1.50F, 3.00F, 9.00F, 3.00F, 9.00F, 20.00F, -0.50F),
        new Part("tent_l1", "tent_l0", 176, 46, -1.50F, 0.00F, -1.50F, 3.00F, 9.00F, 3.00F, 0.00F, 9.00F, 0.00F),
        new Part("tent_l2", "tent_l1", 212, 46, -1.00F, 0.00F, -1.00F, 2.00F, 8.00F, 2.00F, 0.00F, 9.00F, 0.00F),
        new Part("hand_l", "tent_l2", 232, 46, -2.00F, 0.00F, -1.00F, 4.00F, 5.00F, 2.00F, 0.00F, 8.00F, 0.00F),
        new Part("tent_br0", "", 92, 46, -1.50F, 0.00F, -1.50F, 3.00F, 10.00F, 3.00F, -4.60F, 36.00F, 4.70F),
        new Part("tent_br1", "tent_br0", 104, 46, -1.50F, 0.00F, -1.50F, 3.00F, 10.00F, 3.00F, 0.00F, 10.00F, 0.00F),
        new Part("tent_br2", "tent_br1", 188, 46, -1.00F, 0.00F, -1.00F, 2.00F, 9.00F, 2.00F, 0.00F, 10.00F, 0.00F),
        new Part("hand_br", "tent_br2", 244, 46, -2.00F, 0.00F, -1.00F, 4.00F, 5.00F, 2.00F, 0.00F, 9.00F, 0.00F),
        new Part("tent_bl0", "", 116, 46, -1.50F, 0.00F, -1.50F, 3.00F, 10.00F, 3.00F, 4.60F, 36.00F, 4.70F),
        new Part("tent_bl1", "tent_bl0", 128, 46, -1.50F, 0.00F, -1.50F, 3.00F, 10.00F, 3.00F, 0.00F, 10.00F, 0.00F),
        new Part("tent_bl2", "tent_bl1", 196, 46, -1.00F, 0.00F, -1.00F, 2.00F, 9.00F, 2.00F, 0.00F, 10.00F, 0.00F),
        new Part("hand_bl", "tent_bl2", 0, 59, -2.00F, 0.00F, -1.00F, 4.00F, 5.00F, 2.00F, 0.00F, 9.00F, 0.00F),
    };
}
