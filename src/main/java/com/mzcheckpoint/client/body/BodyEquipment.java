package com.mzcheckpoint.client.body;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/**
 * Clears the item drawn in the hand of a lost arm (otherwise it floats where the arm was: the hand layer draws at the arm's transform even when the arm
 * cuboid is hidden). Done by reflection on the render state because the exact field names of the armed render state are UNVERIFIED here
 * (tried: rightHandItemState / leftHandItemState, then rightHandItem / leftHandItem); if none exists nothing happens.
 */
public final class BodyEquipment {
    private BodyEquipment() {}

    private static final Map<Class<?>, Field[]> CACHE = new HashMap<>();   // client thread only
    private static final String[][] NAMES = {{"rightHandItemState", "rightHandItem"}, {"leftHandItemState", "leftHandItem"}};

    public static void clearHandItem(Object state, boolean right) {
        try {
            Field[] fs = CACHE.computeIfAbsent(state.getClass(), c -> new Field[] {find(c, NAMES[0]), find(c, NAMES[1])});
            Field f = fs[right ? 0 : 1];
            if (f == null) return;
            Object v = f.get(state);
            if (v == null) return;
            try { v.getClass().getMethod("clear").invoke(v); } catch (NoSuchMethodException e) { /* not an ItemStackRenderState: leave it */ }
        } catch (Throwable t) { /* cosmetic: never break rendering */ }
    }

    // ---------------------------------------------------------------- second skin layer (sleeves, pants)
    private static final Map<Class<?>, Field[]> OUTER = new HashMap<>();        // leftSleeve, rightSleeve, leftPants, rightPants
    private static final String[] OUTER_NAMES = {"leftSleeve", "rightSleeve", "leftPants", "rightPants"};
    private static final java.util.WeakHashMap<Object, Boolean> CUT_PANTS = new java.util.WeakHashMap<>();

    /**
     * PlayerModel keeps sleeves and pants as parts of their own on some versions and re-shows them from the render state AFTER HumanoidModel#setupAnim, so hiding the arm
     * or leg alone would leave a floating sleeve / trouser leg. Called from the PlayerModel mixin (which runs last). By reflection: if the fields do not exist (the layers are
     * children of the arm / leg in that version) they already disappear with their parent and nothing is done. Only ever hides, and shortens the pants of a lost foot.
     */
    public static void outerLayers(Object model, int mask) {
        if (mask == 0 && !CUT_PANTS.containsKey(model)) return;
        try {
            Field[] fs = OUTER.computeIfAbsent(model.getClass(), c -> { Field[] r = new Field[4]; for (int i = 0; i < 4; i++) r[i] = find(c, new String[] {OUTER_NAMES[i]}); return r; });
            boolean[] lost = {has(mask, com.mzcheckpoint.body.BodyPart.ARM_L), has(mask, com.mzcheckpoint.body.BodyPart.ARM_R), has(mask, com.mzcheckpoint.body.BodyPart.LEG_L), has(mask, com.mzcheckpoint.body.BodyPart.LEG_R)};
            boolean[] foot = {false, false, has(mask, com.mzcheckpoint.body.BodyPart.FOOT_L), has(mask, com.mzcheckpoint.body.BodyPart.FOOT_R)};
            boolean cut = false;
            for (int i = 0; i < 4; i++) {
                if (fs[i] == null) continue;
                Object part = fs[i].get(model);
                if (part == null) continue;
                if (lost[i]) setVisible(part, false);
                if (i >= 2) { boolean stump = foot[i] && !lost[i]; setScaleY(part, stump ? 0.67f : 1.0f); cut |= stump; }
            }
            if (cut) CUT_PANTS.put(model, Boolean.TRUE); else CUT_PANTS.remove(model);
        } catch (Throwable t) { /* cosmetic */ }
    }

    private static boolean has(int mask, com.mzcheckpoint.body.BodyPart p) { return com.mzcheckpoint.body.BodyMask.has(mask, p); }
    private static void setVisible(Object part, boolean v) throws Exception { part.getClass().getField("visible").setBoolean(part, v); }
    private static void setScaleY(Object part, float v) throws Exception { part.getClass().getField("yScale").setFloat(part, v); }

    private static Field find(Class<?> c, String[] names) {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            for (String n : names) {
                try { Field f = k.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException e) { /* next */ }
            }
        return null;
    }
}
