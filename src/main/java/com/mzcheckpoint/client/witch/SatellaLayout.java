package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x2 (el render escala 1/2). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 256;
    static final int K = 2;
    static final float FEET_Y = 70.0F;
    static final Part[] PARTS = {
        new Part("head", "", 0, 52, -8.00F, 0.00F, -8.00F, 16.00F, 16.00F, 16.00F, 0.00F, 3.00F, 0.00F),
        new Part("hood", "head", 44, 0, -10.00F, 0.00F, -10.00F, 20.00F, 20.00F, 20.00F, 0.00F, -3.00F, 0.00F),
        new Part("hair_r", "", 124, 0, -2.50F, 0.00F, -1.50F, 5.00F, 34.00F, 3.00F, -9.40F, 17.00F, -7.20F),
        new Part("hair_l", "", 140, 0, -2.50F, 0.00F, -1.50F, 5.00F, 34.00F, 3.00F, 9.40F, 17.00F, -7.20F),
        new Part("body", "", 64, 52, -8.00F, 0.00F, -5.00F, 16.00F, 22.00F, 10.00F, 0.00F, 19.00F, 0.00F),
        new Part("collar", "", 196, 84, -8.50F, -3.00F, -5.50F, 17.00F, 4.00F, 11.00F, 0.00F, 20.00F, 0.00F),
        new Part("skirt_1", "", 56, 84, -9.00F, 0.00F, -6.00F, 18.00F, 14.00F, 12.00F, 0.00F, 40.00F, 0.00F),
        new Part("skirt_2", "skirt_1", 116, 52, -11.00F, 0.00F, -8.00F, 22.00F, 16.00F, 16.00F, 0.00F, 14.00F, 0.00F),
        new Part("cape", "", 0, 0, -9.00F, 0.00F, 0.00F, 18.00F, 48.00F, 4.00F, 0.00F, 20.00F, 6.00F),
        new Part("arm_r", "", 156, 0, -3.00F, 0.00F, -3.00F, 6.00F, 28.00F, 6.00F, -11.20F, 20.40F, 0.00F),
        new Part("arm_l", "", 180, 0, -3.00F, 0.00F, -3.00F, 6.00F, 28.00F, 6.00F, 11.20F, 20.40F, 0.00F),
        new Part("sleeve_r", "arm_r", 116, 84, -5.00F, -1.00F, -5.00F, 10.00F, 9.00F, 10.00F, 0.00F, 0.00F, 0.00F),
        new Part("sleeve_l", "arm_l", 156, 84, -5.00F, -1.00F, -5.00F, 10.00F, 9.00F, 10.00F, 0.00F, 0.00F, 0.00F),
        new Part("bell_r", "arm_r", 192, 52, -7.00F, 8.00F, -7.00F, 14.00F, 15.00F, 14.00F, 0.00F, 0.00F, 0.00F),
        new Part("bell_l", "arm_l", 0, 84, -7.00F, 8.00F, -7.00F, 14.00F, 15.00F, 14.00F, 0.00F, 0.00F, 0.00F),
    };
}
