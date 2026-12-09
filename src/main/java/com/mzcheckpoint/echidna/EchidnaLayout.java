package com.mzcheckpoint.echidna;

import java.util.ArrayList;
import java.util.List;

/**
 * Single source of truth for Echidna's 3D model (pure Java, no Minecraft imports; tested by EchidnaSim). The client model
 * ({@code client/echidna/EchidnaModel}) builds its ModelParts from {@link #PARTS}/{@link #CUBES}, and {@code tools/art/gen_echidna_texture.py}
 * paints {@code textures/entity/echidna.png} from the JSON this class dumps ({@link #toJson}), so geometry and UVs cannot drift apart.
 * Units: model units (1/16 block), y down, feet at y=24, pivots are ABSOLUTE (the builder subtracts the parent's pivot).
 * Texture: a 128x128 grid of units, 4 px per unit (PNG 512x512). Box UV is the vanilla layout (see {@link Cube#rects}).
 */
public final class EchidnaLayout {
    public static final int GRID = 128, PX = 4;
    public static final int FACES = 5;

    /** A part of the skeleton: absolute pivot, parent ("" = root). */
    public record Part(String name, String parent, float x, float y, float z) {}

    /** A box. {@code x,y,z} are relative to the part pivot; {@code inf} inflates the geometry only (not the UV). u,v are packed by {@link #layout}. */
    public record Cube(String part, String name, String mat, float x, float y, float z, float w, float h, float d, float inf, int u, int v) {
        public int ru() { return (int) Math.ceil(2 * d + 2 * w - 1e-4); }
        public int rv() { return (int) Math.ceil(d + h - 1e-4); }
        /** Face rectangles in texture pixels {x,y,w,h}: top, bottom, west, front(north), east, back(south). */
        public int[][] rects() {
            float k = u + d, l = u + d + w;
            return new int[][] {
                px(k, v, w, d), px(l, v, w, d), px(u, v + d, d, h), px(k, v + d, w, h), px(l, v + d, d, h), px(l + d, v + d, w, h)};
        }
        private static int[] px(float x, float y, float w, float h) { return new int[] {Math.round(x * PX), Math.round(y * PX), Math.max(1, Math.round(w * PX)), Math.max(1, Math.round(h * PX))}; }
    }

    public static final List<Part> PARTS = new ArrayList<>();
    public static final List<Cube> CUBES = new ArrayList<>();

    private static void part(String n, String parent, float x, float y, float z) { PARTS.add(new Part(n, parent, x, y, z)); }
    private static void cube(String part, String name, String mat, float x, float y, float z, float w, float h, float d, float inf) {
        CUBES.add(new Cube(part, name, mat, x, y, z, w, h, d, inf, 0, 0));
    }

    static {
        // skeleton (hips at y=12, neck at y=1): standing height 30 units (1.875 blocks)
        part("body", "", 0, 12, 0);
        part("skirt", "", 0, 12, 0);        // standing gown (hidden when seated)
        part("lap", "", 0, 12, 0);          // seated: thighs under the gown
        part("shins", "", 0, 12, -12);      // seated: gown hanging from the knees
        part("head", "body", 0, 1, 0);
        part("hair_back", "head", 0, -1, 2.5F);
        part("lock_r", "body", -3.2F, 0.5F, -2.0F);
        part("lock_l", "body", 3.2F, 0.5F, -2.0F);
        part("flap_r", "body", -4.8F, 1.0F, 0);
        part("flap_l", "body", 4.8F, 1.0F, 0);
        part("arm_r", "body", -5.0F, 1.8F, 0);
        part("arm_l", "body", 5.0F, 1.8F, 0);
        part("fore_r", "arm_r", -5.0F, 8.3F, 0);
        part("fore_l", "arm_l", 5.0F, 8.3F, 0);
        part("cup", "fore_r", -5.0F, 14.2F, 0);
        part("pot", "fore_r", -5.0F, 14.2F, 0);
        for (int i = 0; i < FACES; i++) part("face" + i, "head", 0, 1, 0);

        // head (pivot = neck). Skull 7x7x7; hair shell inflated, its FRONT is transparent except bangs so the face quads show through
        cube("head", "skull", "skin", -3.5F, -7, -3.5F, 7, 7, 7, 0);
        cube("head", "hair_shell", "hairshell", -3.5F, -7, -3.5F, 7, 7, 7, 0.5F);
        cube("head", "clip", "clip", 3.9F, -5.8F, -1.5F, 1, 3, 3, 0);
        for (int i = 0; i < FACES; i++) cube("face" + i, "face" + i, "face" + i, -3.5F, -7, -3.53F, 7, 7, 0.01F, 0);
        // long hair
        cube("hair_back", "hair_back", "hair", -4.5F, 0, 0, 9, 21, 1.5F, 0);
        cube("lock_r", "lock_r", "hair", -1, 0, -0.75F, 2, 14, 1.5F, 0);
        cube("lock_l", "lock_l", "hair", -1, 0, -0.75F, 2, 14, 1.5F, 0);
        // torso, collar, capelet, brooch
        cube("body", "torso", "bodice", -4, -11, -2, 8, 11, 4, 0);
        cube("body", "collar", "bodice", -2.5F, -12.25F, -1.5F, 5, 1.5F, 3, 0);
        cube("body", "cape_top", "cape", -5.25F, -11.25F, -2.75F, 10.5F, 2, 5.5F, 0);
        cube("body", "brooch", "brooch", -1.5F, -10, -2.04F, 3, 4, 0.01F, 0);
        cube("flap_r", "flap_r", "cape", -5, 0, -3.5F, 5, 0.75F, 7, 0);
        cube("flap_l", "flap_l", "cape", 0, 0, -3.5F, 5, 0.75F, 7, 0);
        // arms: sleeve, sheer forearm, frilled cuff, hand
        for (String s : new String[] {"r", "l"}) {
            cube("arm_" + s, "sleeve_" + s, "sleeve", -1.5F, -1, -1.5F, 3, 7, 3, 0);
            cube("fore_" + s, "sheer_" + s, "sheer", -1.25F, 0, -1.25F, 2.5F, 3.5F, 2.5F, 0);
            cube("fore_" + s, "cuff_" + s, "cuff", -2, 3, -2, 4, 2, 4, 0);
            cube("fore_" + s, "hand_" + s, "skin", -1.25F, 5, -1.25F, 2.5F, 2.5F, 2.5F, 0);
        }
        cube("cup", "cup", "porcelain", -1.1F, -1.1F, -1.1F, 2.25F, 2.25F, 2.25F, 0);
        cube("pot", "pot", "porcelain", -1.75F, -2.25F, -1.75F, 3.5F, 3, 3.5F, 0);
        // standing gown (pinstriped) + white scalloped hem
        cube("skirt", "skirt_a", "gown", -4.5F, 0, -2.75F, 9, 6, 5.5F, 0);
        cube("skirt", "skirt_b", "gown", -5.5F, 6, -3.75F, 11, 5.25F, 7.5F, 0);
        cube("skirt", "hem", "hem", -6.5F, 11, -4.75F, 13, 1, 9.5F, 0);
        // seated gown: lap and shins
        cube("lap", "lap", "gown", -4.75F, -1, -12.5F, 9.5F, 6, 13.25F, 0);
        cube("shins", "shins", "gown", -5.25F, 4, -2.25F, 10.5F, 7.25F, 4, 0);
        cube("shins", "shin_hem", "hem", -6.5F, 11, -3.25F, 13, 1, 6, 0);
        layout();
    }

    private EchidnaLayout() {}

    /** Shelf-pack the unwrapped boxes into the GRID x GRID unit texture (deterministic). */
    private static void layout() {
        int x = 0, y = 0, rowH = 0;
        List<Cube> out = new ArrayList<>();
        for (Cube c : CUBES) {
            int w = c.ru(), h = c.rv();
            if (x + w > GRID) { x = 0; y += rowH; rowH = 0; }
            out.add(new Cube(c.part, c.name, c.mat, c.x, c.y, c.z, c.w, c.h, c.d, c.inf, x, y));
            x += w; rowH = Math.max(rowH, h);
        }
        CUBES.clear(); CUBES.addAll(out);
    }

    public static Part part(String name) { for (Part p : PARTS) if (p.name.equals(name)) return p; return null; }

    /** JSON for the texture generator (no library: hand written). */
    public static String toJson() {
        StringBuilder sb = new StringBuilder("{\"grid\":").append(GRID).append(",\"px\":").append(PX).append(",\"cubes\":[");
        for (int i = 0; i < CUBES.size(); i++) {
            Cube c = CUBES.get(i);
            sb.append(i == 0 ? "" : ",").append("{\"name\":\"").append(c.name).append("\",\"mat\":\"").append(c.mat).append("\",\"w\":").append(c.w)
                .append(",\"h\":").append(c.h).append(",\"d\":").append(c.d).append(",\"u\":").append(c.u).append(",\"v\":").append(c.v).append(",\"rects\":[");
            int[][] r = c.rects();
            for (int j = 0; j < 6; j++) sb.append(j == 0 ? "" : ",").append("[").append(r[j][0]).append(",").append(r[j][1]).append(",").append(r[j][2]).append(",").append(r[j][3]).append("]");
            sb.append("]}");
        }
        return sb.append("]}").toString();
    }
}
