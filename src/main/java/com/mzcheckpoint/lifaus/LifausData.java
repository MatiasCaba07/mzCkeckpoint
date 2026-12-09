package com.mzcheckpoint.lifaus;

import java.util.HashSet;
import java.util.Set;

/**
 * Everything the world remembers about the Plains of Lifaus (pure, bounded, no Minecraft classes): where the Great Tree is,
 * whether that place was terrain-checked, the ground level it was built on, its fall direction, its state
 * (INTACT / FALLING / FALLEN) and which work units were already built (so a reload never builds twice).
 *
 * Text form {@code ZLF1}; lenient reading; a bad file gives {@code null} and the service falls back to the .bak copy.
 * State only moves forward: INTACT -> FALLING -> FALLEN. FALLEN is final: {@link #wantsBuild()} is false forever and no method
 * brings the tree back (the service also keeps a separate {@code fallen.flag} so even a lost data file cannot rebuild it).
 */
public final class LifausData {
    public enum State { INTACT, FALLING, FALLEN }

    public static final int MAX_UNITS = 6000;

    public final int cx, cz;
    private boolean validated;
    private int attempt, penalty, baseY = Integer.MIN_VALUE, fallQuarter;
    private State state = State.INTACT;
    private final Set<Long> tree = new HashSet<>(), meadow = new HashSet<>(), arena = new HashSet<>(), terrain = new HashSet<>(), biome = new HashSet<>();
    private int skip;               // candidates already rejected by the pre-flight check (next site starts after them)
    private int rules;               // selection rules version the site was validated under (0 = saved before v2)
    private boolean preflight;      // the ground around the site was inspected once (nothing foreign found)
    private boolean dirty;

    public LifausData(int cx, int cz) { this.cx = cx; this.cz = cz; }

    // ------------------------------------------------------------------ keys

    public static long unitKey(int chx, int chz, int band) { return (((long) (chx & 0x3FFFFFF)) << 38) | (((long) (chz & 0x3FFFFFF)) << 12) | (band & 0xFFF); }
    public static long chunkKey(int chx, int chz) { return ((long) chx << 32) | (chz & 0xFFFFFFFFL); }

    // ------------------------------------------------------------------ site

    public boolean isValidated() { return validated; }
    public int attempt() { return attempt; }
    public int penalty() { return penalty; }
    public int baseY() { return baseY; }
    public int fallQuarter() { return fallQuarter; }
    public boolean hasBaseY() { return baseY != Integer.MIN_VALUE; }

    public void markValidated(int attempt, int penalty, int baseY, int fallQuarter) {
        this.validated = true; this.rules = LifausSite.RULES; this.attempt = attempt; this.penalty = penalty; this.baseY = baseY;
        this.fallQuarter = Math.floorMod(fallQuarter, 4); dirty = true;
    }

    // ------------------------------------------------------------------ state

    public State state() { return state; }
    public boolean isIntact() { return state == State.INTACT; }
    public boolean isFallen() { return state == State.FALLEN; }

    /** The tree may only be (re)built while it is standing. A falling or fallen tree is never built by this stage. */
    public boolean wantsBuild() { return validated && hasBaseY() && state == State.INTACT; }

    public boolean beginFall() { if (state != State.INTACT || !validated) return false; state = State.FALLING; dirty = true; return true; }
    public boolean completeFall() { if (state == State.FALLEN || !validated) return false; state = State.FALLEN; dirty = true; return true; }
    /** Only from FALLING (e.g. the server stopped mid-animation and stage 8 decides to cancel). Never from FALLEN. */
    public boolean abortFall() { if (state != State.FALLING) return false; state = State.INTACT; dirty = true; return true; }
    /** Admin reset (/zerowhale reset) only: the tree stands again. */
    public void restoreIntact() { if (state != State.INTACT) { state = State.INTACT; dirty = true; } }
    /** Used when the separate fallen.flag says the tree fell but this file does not know it. */
    public void forceFallen() { if (state != State.FALLEN) { state = State.FALLEN; dirty = true; } }

    // ------------------------------------------------------------------ progress



    public boolean hasTree(int chx, int chz, int band) { return tree.contains(unitKey(chx, chz, band)); }
    public void markTree(int chx, int chz, int band) { if (tree.size() < MAX_UNITS && tree.add(unitKey(chx, chz, band))) dirty = true; }
    public boolean hasMeadow(int chx, int chz) { return meadow.contains(chunkKey(chx, chz)); }
    public void markMeadow(int chx, int chz) { if (meadow.size() < MAX_UNITS && meadow.add(chunkKey(chx, chz))) dirty = true; }
    public int treeDone() { return tree.size(); }
    public int meadowDone() { return meadow.size(); }
    public boolean hasArena(int chx, int chz) { return arena.contains(chunkKey(chx, chz)); }
    public void markArena(int chx, int chz) { if (arena.size() < MAX_UNITS && arena.add(chunkKey(chx, chz))) dirty = true; }
    public int arenaDone() { return arena.size(); }
    /** Terrain levelling and biome assignment progress (rules v3). Sites validated under older rules never level (their tree may already stand). */
    public boolean levels() { return validated && rules >= 3; }
    public boolean hasTerrain(int chx, int chz) { return terrain.contains(chunkKey(chx, chz)); }
    public void markTerrain(int chx, int chz) { if (terrain.size() < MAX_UNITS && terrain.add(chunkKey(chx, chz))) dirty = true; }
    public int terrainDone() { return terrain.size(); }
    public boolean hasBiome(int chx, int chz) { return biome.contains(chunkKey(chx, chz)); }
    public void markBiome(int chx, int chz) { if (biome.size() < MAX_UNITS && biome.add(chunkKey(chx, chz))) dirty = true; }
    public int biomeDone() { return biome.size(); }
    public int skip() { return skip; }
    public void setSkip(int s) { skip = Math.max(0, s); dirty = true; }
    public boolean preflightDone() { return preflight; }
    public void markPreflight() { preflight = true; dirty = true; }
    /** The site may still be moved only while nothing at all was built, it is INTACT and no pre-flight passed. */
    public int rules() { return rules; }
    /** Nothing was ever built and the tree stands: the site may still be chosen again (used once for sites saved under older rules). */
    public boolean canRevalidate() { return state == State.INTACT && tree.isEmpty() && meadow.isEmpty() && arena.isEmpty() && terrain.isEmpty() && biome.isEmpty(); }
    /** Validated under older rules and still unbuilt: chosen again under the current rules. */
    public boolean needsRevalidation() { return validated && rules < LifausSite.RULES && canRevalidate(); }
    /** Validated under older rules but already built (or fallen): kept where it is, never moved. */
    public boolean legacyKept() { return validated && rules < LifausSite.RULES && !canRevalidate(); }
    public boolean canRelocate() { return state == State.INTACT && !preflight && tree.isEmpty() && meadow.isEmpty() && arena.isEmpty() && terrain.isEmpty() && biome.isEmpty(); }

    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    // ------------------------------------------------------------------ text

    public String write() {
        StringBuilder sb = new StringBuilder("ZLF1\n");
        sb.append("c\t").append(cx).append('\t').append(cz).append('\n');
        if (validated) sb.append("v\t").append(attempt).append('\t').append(penalty).append('\n');
        if (hasBaseY()) sb.append("y\t").append(baseY).append('\n');
        sb.append("f\t").append(fallQuarter).append('\n');
        sb.append("s\t").append(state.ordinal()).append('\n');
        if (rules > 0) sb.append("g\t").append(rules).append('\n');
        if (skip > 0) sb.append("r\t").append(skip).append('\n');
        if (preflight) sb.append("p\t1\n");
        for (long k : arena) sb.append("a\t").append((int) (k >> 32)).append('\t').append((int) k).append('\n');
        for (long k : meadow) sb.append("m\t").append((int) (k >> 32)).append('\t').append((int) k).append('\n');
        for (long k : tree) {
            int chx = (int) (k >> 38), chz = (int) (k >> 12) & 0x3FFFFFF, band = (int) (k & 0xFFF);
            if ((chx & 0x2000000) != 0) chx |= ~0x3FFFFFF;
            if ((chz & 0x2000000) != 0) chz |= ~0x3FFFFFF;
            sb.append("t\t").append(chx).append('\t').append(chz).append('\t').append(band).append('\n');
        }
        for (long k : terrain) sb.append("e\t").append((int) (k >> 32)).append('\t').append((int) k).append('\n');
        for (long k : biome) sb.append("b\t").append((int) (k >> 32)).append('\t').append((int) k).append('\n');
        return sb.toString();
    }

    /** @return null when the text is not a valid ZLF1 file. */
    public static LifausData read(String text) {
        if (text == null) return null;
        String[] lines = text.split("\n");
        if (lines.length == 0 || !lines[0].trim().equals("ZLF1")) return null;
        LifausData d = null;
        for (int i = 1; i < lines.length; i++) {
            try {
                String[] f = lines[i].split("\t", -1);
                if (f[0].equals("c")) { d = new LifausData(Integer.parseInt(f[1].trim()), Integer.parseInt(f[2].trim())); break; }
            } catch (RuntimeException ignored) { }
        }
        if (d == null) return null;
        for (int i = 1; i < lines.length; i++) {
            try {
                String[] f = lines[i].split("\t", -1);
                switch (f[0]) {
                    case "v" -> { d.validated = true; d.attempt = Math.max(0, Integer.parseInt(f[1].trim())); d.penalty = Math.max(0, Integer.parseInt(f[2].trim())); }
                    case "r" -> d.skip = Math.max(0, Integer.parseInt(f[1].trim()));
                    case "p" -> d.preflight = true;
                    case "g" -> d.rules = Math.max(0, Integer.parseInt(f[1].trim()));
                    case "a" -> { if (d.arena.size() < MAX_UNITS) d.arena.add(chunkKey(Integer.parseInt(f[1].trim()), Integer.parseInt(f[2].trim()))); }
                    case "m" -> { if (d.meadow.size() < MAX_UNITS) d.meadow.add(chunkKey(Integer.parseInt(f[1].trim()), Integer.parseInt(f[2].trim()))); }
                    case "t" -> {
                        int band = Integer.parseInt(f[3].trim());
                        if (d.tree.size() < MAX_UNITS && band >= 0 && band < GreatTreeModel.BANDS)
                            d.tree.add(unitKey(Integer.parseInt(f[1].trim()), Integer.parseInt(f[2].trim()), band));
                    }
                    case "e" -> { if (d.terrain.size() < MAX_UNITS) d.terrain.add(chunkKey(Integer.parseInt(f[1].trim()), Integer.parseInt(f[2].trim()))); }
                    case "b" -> { if (d.biome.size() < MAX_UNITS) d.biome.add(chunkKey(Integer.parseInt(f[1].trim()), Integer.parseInt(f[2].trim()))); }
                    case "y" -> d.baseY = Integer.parseInt(f[1].trim());
                    case "f" -> d.fallQuarter = Math.floorMod(Integer.parseInt(f[1].trim()), 4);
                    case "s" -> { int o = Integer.parseInt(f[1].trim()); if (o >= 0 && o < State.values().length) d.state = State.values()[o]; }
                    default -> { }
                }
            } catch (RuntimeException ignored) { }
        }
        if (d.validated && !d.hasBaseY()) d.validated = false;     // a validated site without ground level is incomplete: validate again
        return d;
    }
}
