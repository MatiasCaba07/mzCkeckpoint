package com.mzcheckpoint.cult;

import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.cult.CultRules.Activity;
import com.mzcheckpoint.cult.CultRules.SiteType;

/**
 * Pure geometry of the cult places (no Minecraft imports; tested by CultSim, including a walk-through of every post from the entrance).
 * Local coordinates: (0,0,0) = the surface cell above the ground at the site anchor, ground top = y -1, x east, z south.
 * Facing: 0 north(-z) 1 east(+x) 2 south(+z) 3 west(-x). Each plan is rotated by the variant (0..3 quarter turns) so no two sites look alike.
 */
public final class CultPlan {
    private CultPlan() {}

    public enum Mat {
        AIR, PODZOL, COARSE_DIRT, COBBLE, MOSSY_COBBLE, STONE_BRICKS, MOSSY_BRICKS, DEEPSLATE_BRICKS, COBBLED_DEEPSLATE, DEEPSLATE_TILES,
        SPRUCE_PLANKS, DARK_OAK_PLANKS, DARK_OAK_LOG, SPRUCE_LOG, SPRUCE_FENCE, SPRUCE_STAIRS, BLACK_WOOL, GRAY_WOOL, RED_WOOL,
        RED_CARPET, GRAY_CARPET, CAMPFIRE, BARREL, CHEST, LECTERN, BOOKSHELF, CRAFTING, CAULDRON, BREWING, RED_CANDLE, LANTERN, SOUL_LANTERN,
        LADDER, TRAPDOOR_TOP, COBWEB, SIGIL, POLISHED_BLACKSTONE, BLACKSTONE, STAIRS_DEEPSLATE, FERN
    }

    public record Put(int x, int y, int z, Mat m, int facing) {}
    /** Where a follower stands and what it looks at while IDLE (look target relative to the site anchor). */
    public record Post(int x, int y, int z, Activity act, int lx, int ly, int lz) {}
    public record Chest(int x, int y, int z, int tier) {}

    public static final class Plan {
        public final SiteType type;
        public final List<Put> puts = new ArrayList<>();
        public final List<Post> posts = new ArrayList<>();
        public final List<Chest> chests = new ArrayList<>();
        public int clearRadius, minX, maxX, minY, maxY, minZ, maxZ;
        public int[] entrance = {0, 0, 0};
        Plan(SiteType t) { type = t; }
        void bounds() {
            minX = minY = minZ = Integer.MAX_VALUE; maxX = maxY = maxZ = Integer.MIN_VALUE;
            for (Put p : puts) { minX = Math.min(minX, p.x); maxX = Math.max(maxX, p.x); minY = Math.min(minY, p.y); maxY = Math.max(maxY, p.y); minZ = Math.min(minZ, p.z); maxZ = Math.max(maxZ, p.z); }
            int r = clearRadius;
            minX = Math.min(minX, -r); maxX = Math.max(maxX, r); minZ = Math.min(minZ, -r); maxZ = Math.max(maxZ, r);
        }
        public int solidCount() { int n = 0; for (Put p : puts) if (p.m != Mat.AIR) n++; return n; }
    }

    // ---- builder helpers ---------------------------------------------------------------------------------
    private static final class B {
        final Plan p;
        B(SiteType t) { p = new Plan(t); }
        void set(int x, int y, int z, Mat m) { p.puts.add(new Put(x, y, z, m, -1)); }
        void set(int x, int y, int z, Mat m, int f) { p.puts.add(new Put(x, y, z, m, f)); }
        void fill(int x0, int y0, int z0, int x1, int y1, int z1, Mat m) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, m);
        }
        void post(int x, int y, int z, Activity a, int lx, int ly, int lz) { p.posts.add(new Post(x, y, z, a, lx, ly, lz)); }
        void chest(int x, int y, int z, int f, int tier) { set(x, y, z, Mat.CHEST, f); p.chests.add(new Chest(x, y, z, tier)); }
    }

    public static Plan build(SiteType t, int variant) {
        Plan p = switch (t) {
            case CAMP -> camp();
            case MEETING -> meeting();
            case CELLAR -> cellar();
            case ARCHIVE -> archive();
        };
        Plan r = rotate(p, variant & 3);
        r.bounds();
        return r;
    }

    // ---- CAMP: clearing, fire, two tents, table, flag, crates --------------------------------------------
    private static Plan camp() {
        B b = new B(SiteType.CAMP);
        b.p.clearRadius = 7;
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) if (x * x + z * z <= 36) b.set(x, -1, z, Math.floorMod(x * 7 + z * 13, 5) == 0 ? Mat.COARSE_DIRT : Mat.PODZOL);
        b.set(0, 0, 0, Mat.CAMPFIRE, 0);
        b.set(0, -1, 2, Mat.SIGIL);
        b.set(3, 0, 0, Mat.SPRUCE_STAIRS, 1); b.set(-3, 0, 0, Mat.SPRUCE_STAIRS, 3); b.set(0, 0, 3, Mat.SPRUCE_STAIRS, 2);
        // west tent: open to the south
        b.fill(-6, 0, -3, -6, 2, 0, Mat.BLACK_WOOL); b.fill(-4, 0, -3, -4, 2, 0, Mat.BLACK_WOOL); b.fill(-5, 0, -3, -5, 2, -3, Mat.BLACK_WOOL);
        b.fill(-6, 3, -3, -4, 3, 0, Mat.BLACK_WOOL);
        b.set(-5, 0, -2, Mat.GRAY_CARPET); b.set(-5, 0, -1, Mat.GRAY_CARPET); b.set(-5, 0, 0, Mat.LANTERN);
        // east tent
        b.fill(4, 0, -3, 4, 2, 0, Mat.GRAY_WOOL); b.fill(6, 0, -3, 6, 2, 0, Mat.GRAY_WOOL); b.fill(5, 0, -3, 5, 2, -3, Mat.GRAY_WOOL);
        b.fill(4, 3, -3, 6, 3, 0, Mat.GRAY_WOOL);
        b.chest(5, 0, -2, 2, 1); b.set(7, 0, -1, Mat.BARREL); b.set(5, 0, 0, Mat.LANTERN);
        // reading table
        b.set(0, 0, -4, Mat.LECTERN, 2); b.set(1, 0, -4, Mat.RED_CANDLE); b.set(-1, 0, -4, Mat.RED_CANDLE); b.set(2, 0, -4, Mat.CRAFTING);
        // flag
        b.fill(0, 0, 5, 0, 4, 5, Mat.SPRUCE_FENCE);
        b.fill(1, 3, 5, 2, 4, 5, Mat.BLACK_WOOL); b.set(1, 3, 5, Mat.SIGIL);
        // crates
        b.set(3, 0, 3, Mat.BARREL); b.set(3, 0, 4, Mat.BARREL); b.set(-3, 0, 4, Mat.BARREL);
        b.post(0, 0, -3, Activity.READ, 0, 0, -4);
        b.post(5, 0, 1, Activity.GUARD, 5, 0, -2);
        b.post(-2, 0, 5, Activity.GUARD, -2, 0, 12);
        b.post(2, 0, 2, Activity.WARM, 0, 0, 0); b.post(-2, 0, 2, Activity.WARM, 0, 0, 0);
        b.post(2, 0, -2, Activity.WANDER, 0, 0, 0); b.post(-2, 0, -2, Activity.WANDER, 0, 0, 0);
        b.p.entrance = new int[] {0, 0, 2};
        return b.p;
    }

    // ---- MEETING: ritual ring, lectern, lanterns, vault chest ----------------------------------------------
    private static Plan meeting() {
        B b = new B(SiteType.MEETING);
        b.p.clearRadius = 9;
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d <= 4.4) b.set(x, -1, z, Math.floorMod(x * 5 + z * 3, 4) == 0 ? Mat.COBBLED_DEEPSLATE : Mat.DEEPSLATE_TILES);
            else if (d <= 5.9) b.set(x, -1, z, Mat.POLISHED_BLACKSTONE);
            else if (d <= 7.2) b.set(x, -1, z, Math.floorMod(x * 7 + z * 13, 5) == 0 ? Mat.COARSE_DIRT : Mat.PODZOL);
        }
        b.set(0, -1, 0, Mat.SIGIL);
        for (int i = 0; i < 8; i++) { double a = Math.PI / 4 * i; b.set((int) Math.round(3 * Math.cos(a)), 0, (int) Math.round(3 * Math.sin(a)), Mat.RED_CANDLE); }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) { b.fill(5 * sx, 0, 5 * sz, 5 * sx, 2, 5 * sz, Mat.STONE_BRICKS); b.set(5 * sx, 3, 5 * sz, Mat.SOUL_LANTERN); }
        b.set(0, 0, -6, Mat.LECTERN, 2); b.chest(0, 0, -7, 2, 3);
        b.fill(-8, 0, 0, -8, 4, 0, Mat.SPRUCE_FENCE); b.fill(-8, 3, 1, -8, 4, 2, Mat.BLACK_WOOL); b.set(-8, 3, 1, Mat.SIGIL);
        b.fill(8, 0, 0, 8, 4, 0, Mat.SPRUCE_FENCE); b.fill(8, 3, 1, 8, 4, 2, Mat.BLACK_WOOL); b.set(8, 3, 1, Mat.SIGIL);
        b.post(0, 0, -5, Activity.READ, 0, 0, -6);
        for (int i = 0; i < 6; i++) { double a = Math.toRadians(30 + 60 * i); b.post((int) Math.round(4 * Math.cos(a)), 0, (int) Math.round(4 * Math.sin(a)), Activity.MEET, 0, 0, 0); }
        b.p.entrance = new int[] {0, 0, 6};
        return b.p;
    }

    private static void surfaceHatch(B b, int patch) {
        b.p.clearRadius = patch;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (x != 0 || z != 0) b.set(x, -1, z, Mat.PODZOL);
        b.set(0, -1, 0, Mat.TRAPDOOR_TOP, 0);
        b.fill(2, 0, 0, 3, 0, 0, Mat.DARK_OAK_LOG); b.set(2, 0, 0, Mat.DARK_OAK_LOG, 1); b.set(3, 0, 0, Mat.DARK_OAK_LOG, 1);
        b.set(1, 0, 1, Mat.FERN); b.set(-1, 0, 1, Mat.FERN); b.set(-2, 0, -1, Mat.FERN);
    }

    // ---- CELLAR ("bodega"): vertical ladder, vestibule, hall, storage, study -----------------------------
    private static Plan cellar() {
        B b = new B(SiteType.CELLAR);
        surfaceHatch(b, 3);
        b.fill(-9, -9, -13, 9, -4, 1, Mat.COBBLED_DEEPSLATE);                       // solid mass, rooms are carved out of it
        b.fill(-1, -3, -1, 1, -2, 1, Mat.SPRUCE_PLANKS);                              // timbered shaft
        b.fill(0, -8, 0, 0, -2, 0, Mat.AIR);
        b.fill(-2, -8, -4, 2, -5, 0, Mat.AIR);                                         // vestibule
        b.fill(-1, -8, -5, 1, -6, -5, Mat.AIR);                                        // doorway to the hall
        b.fill(-6, -8, -12, 6, -5, -6, Mat.AIR);                                       // hall
        b.fill(3, -8, -3, 3, -6, -2, Mat.AIR); b.fill(4, -8, -4, 8, -5, 0, Mat.AIR);   // storage
        b.fill(-3, -8, -3, -3, -6, -2, Mat.AIR); b.fill(-8, -8, -4, -4, -5, 0, Mat.AIR); // study
        b.fill(-2, -9, -4, 2, -9, 0, Mat.DEEPSLATE_TILES); b.fill(-6, -9, -12, 6, -9, -6, Mat.DEEPSLATE_TILES);
        b.fill(0, -8, 0, 0, -2, 0, Mat.AIR);
        for (int y = -8; y <= -2; y++) b.set(0, y, 0, Mat.LADDER, 0);
        for (int z = -11; z <= -7; z += 2) for (int sx = -1; sx <= 1; sx += 2) { b.fill(3 * sx, -8, z, 3 * sx, -5, z, Mat.DEEPSLATE_BRICKS); }
        b.fill(0, -8, -12, 0, -8, -6, Mat.RED_CARPET); b.set(0, -9, -9, Mat.SIGIL);
        for (int z = -11; z <= -7; z++) for (int sx = -1; sx <= 1; sx += 2) { b.set(6 * sx, -8, z, Mat.BOOKSHELF); b.set(6 * sx, -7, z, Mat.BOOKSHELF); }
        b.set(0, -8, -12, Mat.LECTERN, 2);
        b.set(2, -8, -12, Mat.RED_CANDLE); b.set(-2, -8, -12, Mat.RED_CANDLE); b.set(5, -8, -6, Mat.RED_CANDLE); b.set(-5, -8, -6, Mat.RED_CANDLE);
        b.set(2, -8, -1, Mat.SOUL_LANTERN); b.set(-2, -8, -1, Mat.SOUL_LANTERN);
        b.chest(6, -8, -4, 2, 2); b.chest(8, -8, -2, 3, 1);
        b.set(8, -8, -3, Mat.BARREL); b.set(8, -8, -1, Mat.BARREL); b.set(7, -8, 0, Mat.BARREL); b.set(5, -8, 0, Mat.BARREL); b.set(4, -8, -4, Mat.SOUL_LANTERN);
        b.set(-8, -8, -1, Mat.CRAFTING); b.set(-8, -8, -2, Mat.CAULDRON); b.set(-8, -8, -3, Mat.BREWING);
        b.chest(-7, -8, 0, 0, 2);
        for (int z = -4; z <= 0; z++) b.set(-4, -8, z, Mat.BOOKSHELF);
        b.set(-4, -8, -2, Mat.AIR); b.set(-4, -7, -2, Mat.AIR); b.set(-4, -6, -2, Mat.AIR);
        b.set(-5, -8, -1, Mat.RED_CANDLE); b.set(-6, -8, 0, Mat.COBWEB);
        b.post(0, -8, -11, Activity.READ, 0, -8, -12);
        b.post(-1, -8, -2, Activity.GUARD, 0, -8, 0); b.post(1, -8, -2, Activity.GUARD, 0, -8, 0);
        b.post(6, -8, -2, Activity.GUARD, 6, -8, -4);
        b.post(-6, -8, -2, Activity.READ, -8, -8, -2);
        b.p.entrance = new int[] {0, 0, 0};
        return b.p;
    }

    // ---- ARCHIVE: ladder + diagonal stair, rotunda library, two chambers ---------------------------------------
    private static Plan archive() {
        B b = new B(SiteType.ARCHIVE);
        b.fill(-12, -9, -1, 12, -4, 19, Mat.COBBLED_DEEPSLATE);
        b.fill(-1, -3, -1, 1, -2, 1, Mat.SPRUCE_PLANKS);
        b.fill(0, -5, 0, 0, -2, 0, Mat.AIR);                                           // ladder column
        for (int y = -5; y <= -2; y++) b.set(0, y, 0, Mat.LADDER, 0);
        for (int i = 1; i <= 3; i++) { b.fill(0, -5 - i, i, 0, -2 - i, i, Mat.AIR); b.set(0, -6 - i, i, Mat.STAIRS_DEEPSLATE, 0); }
        b.fill(0, -8, 4, 0, -6, 6, Mat.AIR);                                           // tunnel to the rotunda
        for (int y = -9; y <= -5; y++) for (int x = -6; x <= 6; x++) for (int z = 6; z <= 18; z++) {
            double d = Math.sqrt(x * x + (z - 12) * (z - 12));
            if (y == -9 && d <= 5.5) b.set(x, y, z, d >= 4.0 ? Mat.DEEPSLATE_BRICKS : Mat.DEEPSLATE_TILES);
            else if (y >= -8 && d <= 5.5) b.set(x, y, z, d > 4.5 && y <= -6 ? Mat.BOOKSHELF : Mat.AIR);
        }
        b.fill(0, -8, 6, 0, -6, 7, Mat.AIR); b.fill(-1, -8, 7, 1, -6, 8, Mat.AIR);
        b.fill(5, -8, 11, 6, -6, 13, Mat.AIR); b.fill(-6, -8, 11, -5, -6, 13, Mat.AIR);       // doorways
        b.fill(7, -8, 10, 11, -5, 14, Mat.AIR); b.fill(-11, -8, 10, -7, -5, 14, Mat.AIR);     // chambers
        b.fill(7, -9, 10, 11, -9, 14, Mat.DEEPSLATE_TILES); b.fill(-11, -9, 10, -7, -9, 14, Mat.DEEPSLATE_TILES);
        b.set(0, -8, 12, Mat.LECTERN, 0); b.set(0, -9, 12, Mat.SIGIL);
        b.set(2, -8, 10, Mat.RED_CANDLE); b.set(-2, -8, 10, Mat.RED_CANDLE); b.set(2, -8, 14, Mat.RED_CANDLE); b.set(-2, -8, 14, Mat.RED_CANDLE);
        b.set(1, -8, 8, Mat.SOUL_LANTERN);
        b.chest(11, -8, 12, 3, 3); b.chest(11, -8, 10, 3, 2);
        b.set(9, -8, 14, Mat.BARREL); b.set(10, -8, 14, Mat.BARREL); b.set(8, -8, 10, Mat.BARREL); b.set(8, -8, 12, Mat.SOUL_LANTERN);
        b.set(-11, -8, 12, Mat.CRAFTING); b.set(-11, -8, 11, Mat.BREWING); b.set(-11, -8, 13, Mat.CAULDRON); b.set(-9, -8, 14, Mat.RED_CANDLE);
        b.chest(-10, -8, 14, 0, 2);
        surfaceHatch(b, 3);
        b.post(0, -8, 10, Activity.READ, 0, -8, 12);
        b.post(10, -8, 12, Activity.GUARD, 11, -8, 12);
        b.post(3, -8, 12, Activity.MEET, 0, -8, 12); b.post(-3, -8, 12, Activity.MEET, 0, -8, 12);
        b.post(-1, -8, 9, Activity.GUARD, 0, -8, 6); b.post(-9, -8, 12, Activity.READ, -11, -8, 12);
        b.p.entrance = new int[] {0, 0, 0};
        return b.p;
    }

    // ---- rotation ------------------------------------------------------------------------------------------
    private static int[] rot(int x, int z, int q) { for (int i = 0; i < q; i++) { int nx = -z, nz = x; x = nx; z = nz; } return new int[] {x, z}; }
    private static int rotF(int f, int q) { return f < 0 ? f : (f + q) & 3; }
    private static Plan rotate(Plan p, int q) {
        if (q == 0) return p;
        Plan r = new Plan(p.type);
        r.clearRadius = p.clearRadius;
        for (Put u : p.puts) { int[] c = rot(u.x, u.z, q); r.puts.add(new Put(c[0], u.y, c[1], u.m, rotF(u.facing, q))); }
        for (Post s : p.posts) { int[] c = rot(s.x, s.z, q), l = rot(s.lx, s.lz, q); r.posts.add(new Post(c[0], s.y, c[1], s.act, l[0], s.ly, l[1])); }
        for (Chest s : p.chests) { int[] c = rot(s.x, s.z, q); r.chests.add(new Chest(c[0], s.y, c[1], s.tier)); }
        int[] e = rot(p.entrance[0], p.entrance[2], q); r.entrance = new int[] {e[0], p.entrance[1], e[1]};
        return r;
    }
}
