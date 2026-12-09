package com.mzcheckpoint.structure;

import java.util.HashSet;
import java.util.Set;

/** Where the Sanctuary floor is (world y of the first air layer) and which chunks are already built (pure, bounded). Text form {@code ZCS2} (plan version on line 2); the old {@code ZCS1} is read, keeps the floor and forgets the built chunks so the new plan is built over it. */
public final class StructureState {
    public static final int MAX_CHUNKS = 400;
    private Integer floorY;
    private final Set<Long> built = new HashSet<>();
    private boolean dirty;
    private boolean migrated;

    /** True when this state came from an older blueprint (its chunks were reset and will be rebuilt). */
    public boolean migrated() { return migrated; }

    public static long key(int cx, int cz) { return ((long) cx << 32) | (cz & 0xFFFFFFFFL); }
    public Integer floorY() { return floorY; }
    /** Set once; later calls are ignored so the Sanctuary can never shift between chunks. */
    public boolean setFloorY(int y) { if (floorY != null) return false; floorY = y; dirty = true; return true; }
    public boolean isBuilt(int cx, int cz) { return built.contains(key(cx, cz)); }
    public void markBuilt(int cx, int cz) { if (built.size() < MAX_CHUNKS && built.add(key(cx, cz))) dirty = true; }
    public int builtCount() { return built.size(); }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    public String write() {
        StringBuilder sb = new StringBuilder("ZCS2\nv\t").append(SanctuaryPlan.VERSION).append('\n');
        if (floorY != null) sb.append("y\t").append(floorY).append('\n');
        for (long k : built) sb.append("c\t").append((int) (k >> 32)).append('\t').append((int) k).append('\n');
        return sb.toString();
    }

    /** @return null when the text is not a ZCS1 file. */
    public static StructureState read(String text) {
        if (text == null) return null;
        String[] lines = text.split("\n");
        if (lines.length == 0) return null;
        String head = lines[0].trim();
        if (!head.equals("ZCS1") && !head.equals("ZCS2")) return null;
        StructureState s = new StructureState();
        int version = head.equals("ZCS1") ? 1 : 0;
        for (int i = 1; i < lines.length; i++) {
            try {
                String[] f = lines[i].split("\t", -1);
                if (f[0].equals("v")) version = Integer.parseInt(f[1].trim());
                else if (f[0].equals("y")) s.floorY = Integer.parseInt(f[1].trim());
                else if (f[0].equals("c") && s.built.size() < MAX_CHUNKS) s.built.add(key(Integer.parseInt(f[1].trim()), Integer.parseInt(f[2].trim())));
            } catch (RuntimeException ignored) { }
        }
        if (version != SanctuaryPlan.VERSION) { s.built.clear(); s.migrated = true; s.dirty = true; }   // older blueprint: rebuild every chunk over the old one
        return s;
    }
}
