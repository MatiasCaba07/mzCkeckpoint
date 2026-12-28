package com.mzcheckpoint.client.outfit;

/** GENERADO por tools/mod_amigo/generar_outfits.py (no editar a mano): modelos 3D de las armaduras tomadas del mod "Hah! Ueuh~" de NoiiLive (CREDITOS_MOD_AMIGO.md). Pivotes de las partes raiz = los de HumanoidModel; las cajas son las originales. */
final class OutfitLayouts {
    private OutfitLayouts() {}
    record Cube(int u, int v, float x, float y, float z, float w, float h, float d, float g, boolean mirror) {}
    record Part(String name, String parent, float px, float py, float pz, float rx, float ry, float rz, Cube[] cubes) {}
    static final int TEX = 128;

    static final Part[] MAID = {
        new Part("head", "", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(48, 32, -4.5000F, -8.5000F, -3.0000F, 9.0000F, 5.0000F, 2.0000F, 0.0100F, false), new Cube(48, 39, -5.5000F, -9.5000F, -2.0000F, 11.0000F, 6.0000F, 0.0000F, 0.0000F, false)}),
        new Part("body", "", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(32, 0, -4.0000F, 0.0000F, -2.0000F, 8.0000F, 12.0000F, 4.0000F, 0.2600F, false), new Cube(32, 16, -4.0000F, 0.0000F, -2.0000F, 8.0000F, 12.0000F, 4.0000F, 0.5000F, false), new Cube(76, 0, -5.0000F, 9.0000F, -3.0000F, 10.0000F, 9.0000F, 6.0000F, 0.0000F, false), new Cube(0, 61, -5.0000F, 9.0000F, -3.0000F, 10.0000F, 9.0000F, 6.0000F, 0.2500F, false)}),
        new Part("left_arm", "", 5.0000F, 2.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(28, 48, -1.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, false), new Cube(54, 59, -1.0000F, -2.0000F, -2.0000F, 4.0000F, 5.0000F, 4.0000F, 0.5000F, false), new Cube(56, 0, -1.0000F, 4.0000F, -2.0000F, 4.0000F, 6.0000F, 5.0000F, 0.5000F, false), new Cube(44, 48, -0.9000F, -3.0000F, -3.0000F, 2.0000F, 5.0000F, 6.0000F, 0.0000F, false)}),
        new Part("right_arm", "", -5.0000F, 2.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(28, 48, -3.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, true), new Cube(54, 59, -3.0000F, -2.0000F, -2.0000F, 4.0000F, 5.0000F, 4.0000F, 0.5000F, true), new Cube(56, 0, -3.0000F, 4.0000F, -2.0000F, 4.0000F, 6.0000F, 5.0000F, 0.5000F, true), new Cube(44, 48, -1.1000F, -3.0000F, -3.0000F, 2.0000F, 5.0000F, 6.0000F, 0.0000F, true)}),
        new Part("left_leg", "", 1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(32, 32, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, false)}),
        new Part("right_leg", "", -1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(32, 32, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, true)}),
        new Part("left_shoe", "", 1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(32, 64, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2610F, false), new Cube(48, 68, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.5000F, false)}),
        new Part("right_shoe", "", -1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(32, 64, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2610F, true), new Cube(48, 68, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.5000F, true)}),
    };
    static final Part[] EMILIA = {
        new Part("head", "", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(44, 64, -4.5000F, -5.0000F, -2.0000F, 0.0000F, 7.0000F, 3.0000F, 0.0000F, false), new Cube(56, 32, -6.0000F, -6.5000F, -1.5000F, 2.0000F, 2.0000F, 2.0000F, 0.0000F, false)}),
        new Part("head_r1", "head", -5.0000F, -5.5000F, -0.5000F, -0.7854F, 0.0000F, 0.0000F, new Cube[] {new Cube(34, 64, -0.5000F, -1.5000F, -1.5000F, 2.0000F, 3.0000F, 3.0000F, 0.0000F, false)}),
        new Part("body", "", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(32, 20, -4.0000F, 0.0000F, -2.0000F, 8.0000F, 12.0000F, 4.0000F, 0.2600F, false), new Cube(28, 36, -4.0000F, 0.0000F, -2.0000F, 8.0000F, 12.0000F, 4.0000F, 0.5000F, false), new Cube(0, 51, -4.5000F, 9.0000F, -2.5000F, 9.0000F, 6.0000F, 5.0000F, 0.0100F, false), new Cube(0, 32, -4.5000F, 8.5000F, -2.5000F, 9.0000F, 14.0000F, 5.0000F, 0.2500F, false)}),
        new Part("left_arm", "", 5.0000F, 2.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(56, 16, -1.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, false), new Cube(0, 62, -1.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.5000F, false), new Cube(52, 36, -1.0000F, 4.0000F, -2.0000F, 4.0000F, 14.0000F, 5.0000F, 0.7500F, false)}),
        new Part("right_arm", "", -5.0000F, 2.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(56, 16, -3.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, true), new Cube(0, 62, -3.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.5000F, true), new Cube(52, 36, -3.0000F, 4.0000F, -2.0000F, 4.0000F, 14.0000F, 5.0000F, 0.7500F, true)}),
        new Part("left_leg", "", 1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(52, 55, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, false), new Cube(56, 0, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.5000F, false)}),
        new Part("right_leg", "", -1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(52, 55, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, true), new Cube(56, 0, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.5000F, true)}),
    };
    static final Part[] REINHARD = {
        new Part("body", "", 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(16, 32, -4.0000F, 0.0000F, -2.0000F, 8.0000F, 12.0000F, 4.0000F, 0.2600F, false), new Cube(24, 48, -4.5000F, -3.0000F, -3.5000F, 9.0000F, 4.0000F, 8.0000F, 0.2500F, false), new Cube(0, 48, -4.0000F, 0.0000F, -2.0000F, 8.0000F, 12.0000F, 4.0000F, 0.3000F, false), new Cube(0, 64, -4.0000F, 0.0000F, -2.0000F, 8.0000F, 14.0000F, 4.0000F, 0.5000F, false)}),
        new Part("torso_r1", "body", -3.7500F, 15.5000F, 0.0000F, 0.0000F, 0.0000F, 0.3491F, new Cube[] {new Cube(24, 60, -2.0000F, -5.5000F, -2.0000F, 4.0000F, 11.0000F, 4.0000F, 0.4500F, true)}),
        new Part("torso_r2", "body", 3.7500F, 15.5000F, 0.0000F, 0.0000F, 0.0000F, -0.3491F, new Cube[] {new Cube(24, 60, -2.0000F, -5.5000F, -2.0000F, 4.0000F, 11.0000F, 4.0000F, 0.4500F, false)}),
        new Part("torso_r3", "body", 0.0000F, 16.2500F, 2.5000F, 0.2618F, 0.0000F, 0.0000F, new Cube[] {new Cube(24, 75, -4.0000F, -5.0000F, -1.0000F, 8.0000F, 10.0000F, 2.0000F, 0.5000F, false)}),
        new Part("left_arm", "", 5.0000F, 2.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(32, 0, -1.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, false), new Cube(40, 16, -1.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.4500F, false), new Cube(40, 30, 2.1000F, -1.0000F, -2.0000F, 1.0000F, 4.0000F, 4.0000F, 0.4500F, false)}),
        new Part("right_arm", "", -5.0000F, 2.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(32, 0, -3.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, true), new Cube(40, 16, -3.0000F, -2.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.4500F, true), new Cube(40, 30, -3.1000F, -1.0000F, -2.0000F, 1.0000F, 4.0000F, 4.0000F, 0.4500F, true)}),
        new Part("left_leg", "", 1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(56, 16, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.4000F, false)}),
        new Part("right_leg", "", -1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(56, 16, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.4000F, true)}),
        new Part("left_shoe", "", 1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(48, 0, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, false)}),
        new Part("right_shoe", "", -1.9000F, 12.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, new Cube[] {new Cube(48, 0, -2.0000F, 0.0000F, -2.0000F, 4.0000F, 12.0000F, 4.0000F, 0.2600F, true)}),
    };
}
