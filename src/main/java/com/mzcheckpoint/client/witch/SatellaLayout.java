package com.mzcheckpoint.client.witch;

/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). */
final class SatellaLayout {
    private SatellaLayout() {}
    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}
    static final int TEX = 128;
    static final Part[] PARTS = {
        new Part("head", "", 34, 0, -3.50F, -8.00F, -3.50F, 7.00F, 8.00F, 7.00F, 0.00F, 2.00F, 0.00F),
        new Part("hair_cap", "head", 43, 17, -4.00F, -8.50F, -4.00F, 8.00F, 3.00F, 8.00F, 0.00F, 0.00F, 0.00F),
        new Part("hair_b1", "head", 0, 30, -4.00F, 0.00F, 0.00F, 8.00F, 8.00F, 2.00F, 0.00F, -6.50F, 3.50F),
        new Part("hair_b2", "hair_b1", 75, 17, -3.70F, 0.00F, 0.00F, 7.40F, 9.00F, 1.80F, 0.00F, 8.00F, 0.10F),
        new Part("hair_b3", "hair_b2", 94, 17, -3.20F, 0.00F, 0.00F, 6.40F, 9.00F, 1.60F, 0.00F, 9.00F, 0.10F),
        new Part("hair_b4", "hair_b3", 20, 30, -2.30F, 0.00F, 0.00F, 4.60F, 8.00F, 1.40F, 0.00F, 9.00F, 0.10F),
        new Part("hair_lock_r", "head", 0, 0, -1.00F, 0.00F, -0.80F, 2.00F, 15.00F, 1.60F, -4.40F, -3.50F, -2.20F),
        new Part("hair_lock_l", "head", 8, 0, -1.00F, 0.00F, -0.80F, 2.00F, 15.00F, 1.60F, 4.40F, -3.50F, -2.20F),
        new Part("body", "", 62, 0, -3.00F, 0.00F, -1.80F, 6.00F, 11.00F, 3.60F, 0.00F, 2.00F, 0.00F),
        new Part("skirt_1", "", 32, 30, -3.50F, 0.00F, -2.50F, 7.00F, 5.00F, 5.00F, 0.00F, 12.50F, 0.00F),
        new Part("skirt_2", "skirt_1", 82, 0, -4.70F, 0.00F, -3.70F, 9.40F, 5.00F, 7.40F, 0.00F, 5.00F, 0.00F),
        new Part("skirt_3", "skirt_2", 0, 17, -5.80F, 0.00F, -4.80F, 11.60F, 3.00F, 9.60F, 0.00F, 5.00F, 0.00F),
        new Part("wisp_0", "skirt_3", 56, 30, -0.90F, 0.00F, -0.25F, 1.80F, 9.00F, 0.50F, 5.40F, 2.60F, 0.00F),
        new Part("wisp_1", "skirt_3", 61, 30, -0.90F, 0.00F, -0.25F, 1.80F, 9.00F, 0.50F, 3.82F, 2.60F, 3.18F),
        new Part("wisp_2", "skirt_3", 66, 30, -0.90F, 0.00F, -0.25F, 1.80F, 9.00F, 0.50F, 0.00F, 2.60F, 4.50F),
        new Part("wisp_3", "skirt_3", 71, 30, -0.90F, 0.00F, -0.25F, 1.80F, 9.00F, 0.50F, -3.82F, 2.60F, 3.18F),
        new Part("wisp_4", "skirt_3", 76, 30, -0.90F, 0.00F, -0.25F, 1.80F, 9.00F, 0.50F, -5.40F, 2.60F, 0.00F),
        new Part("wisp_5", "skirt_3", 81, 30, -0.90F, 0.00F, -0.25F, 1.80F, 9.00F, 0.50F, -3.82F, 2.60F, -3.18F),
        new Part("wisp_6", "skirt_3", 86, 30, -0.90F, 0.00F, -0.25F, 1.80F, 9.00F, 0.50F, -0.00F, 2.60F, -4.50F),
        new Part("wisp_7", "skirt_3", 91, 30, -0.90F, 0.00F, -0.25F, 1.80F, 9.00F, 0.50F, 3.82F, 2.60F, -3.18F),
        new Part("arm_r", "", 16, 0, -1.10F, -1.00F, -1.10F, 2.20F, 13.00F, 2.20F, -4.20F, 3.00F, 0.00F),
        new Part("arm_l", "", 25, 0, -1.10F, -1.00F, -1.10F, 2.20F, 13.00F, 2.20F, 4.20F, 3.00F, 0.00F),
        new Part("sleeve_r", "arm_r", 96, 30, -1.80F, -1.20F, -1.80F, 3.60F, 6.00F, 3.60F, 0.00F, 0.00F, 0.00F),
        new Part("sleeve_l", "arm_l", 111, 30, -1.80F, -1.20F, -1.80F, 3.60F, 6.00F, 3.60F, 0.00F, 0.00F, 0.00F),
    };
}
