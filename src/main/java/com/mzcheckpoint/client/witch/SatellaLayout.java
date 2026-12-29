package com.mzcheckpoint.client.witch;

/** GENERADO por tools/mod_amigo/generar_satella_layout.py (no editar a mano): modelo de Satella tomado del mod "Hah! Ueuh~" de NoiiLive (ver CREDITOS_MOD_AMIGO.md). Unidades de 1/16 de bloque. */
final class SatellaLayout {
    private SatellaLayout() {}
    record Cube(int u, int v, float x, float y, float z, float w, float h, float d, float g, boolean mirror) {}
    record Part(String name, String parent, float px, float py, float pz, float rx, float ry, float rz, Cube[] cubes) {}
    static final int TEX = 128;
    static final int K = 1;
    static final float FEET_Y = 24.0F;
    static final Part[] PARTS = {
        new Part("body", "", 0.0000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {}),
        new Part("head", "body", 0.0000F, -31.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(62, 25, -4.0000F, -8.0000F, -4.0000F, 8.0000F, 8.0000F, 8.0000F, 0.0000F, false), new Cube(0, 63, -4.0000F, -8.0000F, -4.0000F, 8.0000F, 8.0000F, 8.0000F, 0.5000F, false), new Cube(79, 57, -4.0000F, -8.0000F, -4.0000F, 8.0000F, 7.0000F, 8.0000F, 0.7500F, false), new Cube(0, 91, -5.0000F, -0.5000F, -3.5000F, 10.0000F, 5.0000F, 8.0000F, 0.7500F, false), new Cube(24, 46, -6.0000F, 6.0000F, -3.0000F, 12.0000F, 9.0000F, 8.0000F, 0.7500F, false), new Cube(0, 47, -4.0000F, 1.0000F, -4.0000F, 8.0000F, 6.0000F, 4.0000F, 0.5000F, false)}),
        new Part("torso", "body", 0.0000F, -31.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(0, 0, -4.0000F, 0.0000F, -2.0000F, 8.0000F, 43.0000F, 4.0000F, 0.0000F, false), new Cube(64, 41, -4.5000F, 7.0000F, -3.0000F, 9.0000F, 10.0000F, 6.0000F, 0.0000F, false), new Cube(24, 25, -5.5000F, 17.0000F, -3.0000F, 11.0000F, 13.0000F, 8.0000F, 0.0000F, false), new Cube(24, 0, -5.5000F, 30.0000F, -3.0000F, 11.0000F, 13.0000F, 12.0000F, 0.0000F, false)}),
        new Part("head_r1", "torso", -3.7500F, 9.5000F, -4.3500F, 0.0000F, -1.5708F, -0.7854F, new Cube[] {new Cube(0, 85, -0.7500F, -1.5000F, -1.5000F, 2.0000F, 3.0000F, 3.0000F, 0.0000F, false)}),
        new Part("head_r2", "torso", -3.7500F, 9.5000F, -4.3500F, 0.0000F, -1.5708F, 0.0000F, new Cube[] {new Cube(10, 85, -1.2500F, -1.0000F, -1.0000F, 2.0000F, 2.0000F, 2.0000F, 0.0000F, false)}),
        new Part("head_r3", "torso", 3.7500F, 9.5000F, -4.3500F, 0.0000F, 1.5708F, 0.7854F, new Cube[] {new Cube(0, 85, -1.2500F, -1.5000F, -1.5000F, 2.0000F, 3.0000F, 3.0000F, 0.0000F, true)}),
        new Part("head_r4", "torso", 3.7500F, 9.5000F, -4.3500F, 0.0000F, 1.5708F, 0.0000F, new Cube[] {new Cube(10, 85, -0.7500F, -1.0000F, -1.0000F, 2.0000F, 2.0000F, 2.0000F, 0.0000F, true)}),
        new Part("torso_r1", "torso", 0.0000F, 5.3848F, -2.0657F, -0.3927F, 0.0000F, 0.0000F, new Cube[] {new Cube(0, 79, -4.0000F, -5.0000F, -2.0000F, 8.0000F, 4.0000F, 2.0000F, 0.0100F, false)}),
        new Part("left_arm", "body", 5.0000F, -29.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(70, 0, -1.0000F, -2.0000F, -2.0000F, 3.0000F, 12.0000F, 4.0000F, 0.0000F, false), new Cube(32, 75, -1.0000F, -2.0000F, -2.0000F, 3.0000F, 12.0000F, 4.0000F, 0.2500F, false), new Cube(68, 69, -1.0000F, 4.0000F, -2.0000F, 3.0000F, 17.0000F, 5.0000F, 0.5000F, false)}),
        new Part("right_arm", "body", -5.0000F, -29.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(70, 0, -2.0000F, -2.0000F, -2.0000F, 3.0000F, 12.0000F, 4.0000F, 0.0000F, true), new Cube(32, 75, -2.0000F, -2.0000F, -2.0000F, 3.0000F, 12.0000F, 4.0000F, 0.2500F, true), new Cube(68, 69, -2.0000F, 4.0000F, -2.0000F, 3.0000F, 17.0000F, 5.0000F, 0.5000F, true)}),
    };
}
