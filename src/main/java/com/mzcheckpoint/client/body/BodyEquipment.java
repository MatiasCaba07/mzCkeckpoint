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

    private static Field find(Class<?> c, String[] names) {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            for (String n : names) {
                try { Field f = k.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException e) { /* next */ }
            }
        return null;
    }
}
