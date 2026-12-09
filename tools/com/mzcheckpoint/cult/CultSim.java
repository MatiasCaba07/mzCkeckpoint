package com.mzcheckpoint.cult;

import java.util.*;

import com.mzcheckpoint.cult.CultPlan.*;
import com.mzcheckpoint.cult.CultRules.*;

/** Pure checks of the Witch Cult (no Minecraft): rules, brain transitions, groups, site determinism, state codec, plan geometry + reachability. */
public final class CultSim {
    static int ok, bad;
    static void check(boolean c, String msg) { if (c) ok++; else { bad++; System.out.println("FAIL: " + msg); } }

    public static void main(String[] a) {
        rules(); brain(); groups(); sites(); codec(); plans(); text();
        System.out.println("CultSim: " + ok + " OK, " + bad + " FAIL");
        if (bad > 0) System.exit(1);
    }

    static void rules() {
        for (Rank r : Rank.values()) for (int s = 0; s <= 4; s++) for (int k = 0; k < 4; k++) {
            int d = CultRules.detectRange(r, s, (k & 1) != 0, (k & 2) != 0);
            check(d >= CultRules.MIN_DETECT && d <= CultRules.MAX_DETECT, "detect bounds " + r + s);
        }
        check(CultRules.detectRange(Rank.LEADER, 4, false, true) <= 30, "cap 30");
        check(CultRules.detectRange(Rank.COMMON, 0, true, false) < CultRules.detectRange(Rank.COMMON, 0, false, false), "sneak halves");
        check(CultRules.detectRange(Rank.COMMON, 4, false, false) > CultRules.detectRange(Rank.COMMON, 0, false, false), "scent increases");
        check(CultRules.detectRange(Rank.LEADER, 0, false, false) >= CultRules.detectRange(Rank.COMMON, 0, false, false), "rank increases");
        check(CultRules.instantRange(3) > CultRules.instantRange(2), "instant range");
        check(!CultRules.knowsTheSmell(2) && CultRules.knowsTheSmell(3), "smell threshold");
        check(CultRules.encounterChance(4, true) < 0.5, "chance sane");
        // variants: weapons, champion rarity
        int fd = 0, fs = 0; java.util.Random wr = new java.util.Random(3);
        for (int i = 0; i < 20000; i++) {
            long b = wr.nextLong();
            for (Rank r : new Rank[] {Rank.COMMON, Rank.ADEPT, Rank.LEADER}) check(CultRules.weaponOf(r, false, b) == CultRules.Weapon.DAGGER, "men (any rank) carry only daggers");
            for (Rank r : new Rank[] {Rank.COMMON, Rank.ADEPT, Rank.LEADER}) { CultRules.Weapon w = CultRules.weaponOf(r, true, b); check(w != CultRules.Weapon.GREATSWORD, "women never carry greatswords"); if (r == Rank.COMMON) { if (w == CultRules.Weapon.SWORD) fs++; else fd++; } }
            check(CultRules.weaponOf(Rank.CHAMPION, false, b) == CultRules.Weapon.GREATSWORD, "champion: greatsword");
        }
        check(fd > fs * 2 && fs > 2000, "women: hilted sword is the rare case, daggers the usual: " + fd + "/" + fs);
        check(CultRules.weaponOf(Rank.ADEPT, false, -5L) == CultRules.weaponOf(Rank.ADEPT, false, -5L), "weapon deterministic (server == client)");
        int champSites = 0, tot = 0; for (SiteType t : SiteType.values()) for (int i = 0; i < 100; i++) { tot++; if (CultRules.population(t, i / 100.0)[3] > 0) champSites++; }
        check(champSites > 0 && champSites < tot / 8, "champion is rare: " + champSites + "/" + tot);
        check(CultRules.population(SiteType.CAMP, 0.5)[3] == 0 && CultRules.population(SiteType.CELLAR, 0.5)[3] == 0, "no champions in camps/cellars");
        check(CultRules.championChance(0) < 0.05 && CultRules.championChance(4) < 0.12, "champion patrol chance low");
        check(Rank.CHAMPION.ordinal() > Rank.LEADER.ordinal() && CultRules.detectRange(Rank.CHAMPION, 4, false, true) <= CultRules.MAX_DETECT, "champion rank order + detect cap");
        check(CultRules.leaderIndex(new Rank[] {Rank.LEADER, Rank.CHAMPION, Rank.ADEPT}, new UUID[] {new UUID(0, 1), new UUID(0, 9), new UUID(0, 2)}) == 1, "champion leads the group");
        check(CultRules.pickEncounter(0, 0.1) == CultRules.Encounter.TRANSPORT && CultRules.pickEncounter(0, 0.9) == CultRules.Encounter.PATROL, "pick");
        check(CultRules.patrolSize(4, 1) <= 5 && CultRules.patrolSize(0, 0) >= 3, "patrol size");
        for (SiteType t : SiteType.values()) for (int i = 0; i < 10; i++) { int[] p = CultRules.population(t, i / 10.0); check(p.length == 4 && p[0] + p[1] + p[2] + p[3] <= CultRules.CAP_PER_SITE, "pop cap " + t); }
        check(CultRules.direction(0, -10).equals("norte") && CultRules.direction(10, 0).equals("este") && CultRules.direction(0, 10).equals("sur") && CultRules.direction(-10, 0).equals("oeste") && CultRules.direction(10, -10).equals("nordeste"), "compass");
        check(CultRules.roundTo(437, 50) == 450 && CultRules.clueStep(1) > CultRules.clueStep(3), "rounding");
        check(!CultRules.biomeAllowed(SiteType.CAMP, false, false, true, false) && CultRules.biomeAllowed(SiteType.CELLAR, false, false, true, false), "biomes");
    }

    static Senses sn(boolean seen, double dist, boolean hurt, boolean ga, int scent, boolean tgt, int tis, int unseen, Rank r, Activity act) {
        return new Senses(seen, dist, hurt, ga, scent, tgt, false, false, tis, unseen, r, act, false, false);
    }
    static void brain() {
        Rank c = Rank.COMMON;
        check(CultRules.next(State.IDLE, sn(false, 99, false, false, 0, false, 0, 0, c, Activity.GUARD)) == State.IDLE, "idle stays");
        check(CultRules.next(State.IDLE, sn(true, 12, false, false, 0, false, 0, 0, c, Activity.GUARD)) == State.INVESTIGATE, "see -> investigate");
        check(CultRules.next(State.IDLE, sn(true, 12, false, false, 3, false, 0, 0, c, Activity.GUARD)) == State.ALERT, "smell skips investigate");
        check(CultRules.next(State.IDLE, sn(true, 4, false, false, 0, false, 0, 0, c, Activity.GUARD)) == State.ALERT, "close -> alert");
        check(CultRules.next(State.IDLE, sn(true, 40, false, false, 0, false, 0, 0, c, Activity.GUARD)) == State.IDLE, "too far ignored");
        check(CultRules.next(State.PATROL, sn(false, 99, true, false, 0, false, 0, 0, c, Activity.WANDER)) == State.HOSTILE, "hurt -> hostile");
        check(CultRules.next(State.PATROL, sn(false, 99, false, true, 0, false, 0, 0, c, Activity.WANDER)) == State.ALERT, "group alert");
        check(CultRules.next(State.INVESTIGATE, sn(false, 99, false, false, 0, false, 200, 200, c, Activity.GUARD)) == State.RETURN, "investigate gives up");
        check(CultRules.next(State.INVESTIGATE, sn(true, 6, false, false, 0, false, 10, 0, c, Activity.GUARD)) == State.ALERT, "investigate escalates");
        check(CultRules.next(State.ALERT, sn(true, 10, false, false, 0, false, 5, 0, c, Activity.GUARD)) == State.ALERT, "alert waits");
        check(CultRules.next(State.ALERT, sn(true, 10, false, false, 0, false, 25, 0, c, Activity.GUARD)) == State.HOSTILE, "alert -> hostile");
        check(CultRules.next(State.ALERT, sn(false, 99, false, false, 0, false, 25, 0, c, Activity.GUARD)) == State.RETURN, "alert fizzles");
        check(CultRules.next(State.HOSTILE, sn(true, 10, false, false, 0, true, 100, 0, c, Activity.GUARD)) == State.HOSTILE, "hostile keeps");
        check(CultRules.next(State.HOSTILE, sn(false, 40, false, false, 0, true, 300, 200, c, Activity.GUARD)) == State.RETURN, "hostile loses");
        check(CultRules.next(State.HOSTILE, sn(false, 99, false, false, 0, false, 300, 0, c, Activity.GUARD)) == State.RETURN, "no target -> return");
        Senses home = new Senses(false, 99, false, false, 0, false, false, true, 5, 0, c, Activity.WANDER, false, false);
        check(CultRules.next(State.RETURN, home) == State.PATROL, "return home -> patrol");
        Senses home2 = new Senses(false, 99, false, false, 0, false, false, true, 5, 0, c, Activity.GUARD, false, false);
        check(CultRules.next(State.RETURN, home2) == State.IDLE, "return home -> idle");
        // every state reachable and no state can loop on itself forever without input: run a random walk
        Random rnd = new Random(7); State st = State.IDLE; int tis = 0; EnumSet<State> seen = EnumSet.noneOf(State.class);
        for (int i = 0; i < 200_000; i++) {
            boolean s = rnd.nextInt(4) == 0; Senses x = new Senses(s, rnd.nextInt(45), rnd.nextInt(200) == 0, rnd.nextInt(120) == 0, rnd.nextInt(5), rnd.nextBoolean(), rnd.nextInt(10) == 0, rnd.nextInt(30) == 0, tis, rnd.nextInt(300), Rank.values()[rnd.nextInt(3)], Activity.values()[rnd.nextInt(5)], rnd.nextBoolean(), rnd.nextBoolean());
            State n = CultRules.next(st, x); tis = n == st ? tis + 10 : 0; st = n; seen.add(n);
        }
        check(seen.size() == State.values().length, "all states reachable: " + seen);
    }

    static void groups() {
        UUID u1 = new UUID(0, 1), u2 = new UUID(0, 2), u3 = new UUID(0, 3);
        check(CultRules.leaderIndex(new Rank[] {Rank.COMMON, Rank.LEADER, Rank.ADEPT}, new UUID[] {u1, u3, u2}) == 1, "leader wins");
        check(CultRules.leaderIndex(new Rank[] {Rank.COMMON, Rank.ADEPT, Rank.ADEPT}, new UUID[] {u1, u3, u2}) == 2, "tie -> lowest uuid");
        check(CultRules.leaderIndex(new Rank[] {Rank.COMMON}, new UUID[] {u1}) == 0, "single");
        check(CultRules.leaderIndex(new Rank[] {Rank.COMMON, Rank.COMMON}, new UUID[] {u2, u1}) == 1, "commons: lowest uuid (acting leader after the leader dies)");
        check(CultRules.leaderIndex(new Rank[0], new UUID[0]) == -1, "empty group");
    }

    static void sites() {
        long seed = 123456789L; int found = 0; EnumMap<SiteType, Integer> by = new EnumMap<>(SiteType.class);
        for (int cx = -40; cx < 40; cx++) for (int cz = -40; cz < 40; cz++) {
            CultRules.Candidate c1 = CultRules.candidate(seed, cx, cz), c2 = CultRules.candidate(seed, cx, cz);
            check(Objects.equals(c1, c2), "deterministic");
            if (c1 != null) {
                found++; by.merge(c1.type(), 1, Integer::sum);
                check(CultRules.cellOf(c1.x()) == cx && CultRules.cellOf(c1.z()) == cz, "inside its cell");
            }
        }
        double frac = found / 6400.0;
        check(frac > 0.3 && frac < 0.55, "site density " + frac);
        for (SiteType t : SiteType.values()) check(by.getOrDefault(t, 0) > 50, "type present " + t + " " + by.get(t));
        check(by.get(SiteType.CAMP) > by.get(SiteType.ARCHIVE), "hideouts rarer than camps");
        check(CultRules.candidate(1L, 0, 0) == null || CultRules.candidate(2L, 0, 0) == null || !CultRules.candidate(1L, 0, 0).equals(CultRules.candidate(2L, 0, 0)), "seed matters");
    }

    static void codec() {
        CultState st = new CultState();
        CultState.Site s = st.add(CultState.cellKey(-3, 5), SiteType.CELLAR, -400, 70, 700); s.repopAt = 12345;
        st.add(CultState.cellKey(1, 1), SiteType.CAMP, 200, 64, 210);
        st.decide(CultState.cellKey(9, 9));
        CultState b = CultState.read(st.write());
        check(b.count() == 2 && b.isDecided(CultState.cellKey(9, 9)) && b.isDecided(CultState.cellKey(-3, 5)), "round trip");
        check(b.get(CultState.cellKey(-3, 5)).repopAt == 12345 && b.get(CultState.cellKey(-3, 5)).type == SiteType.CELLAR, "fields");
        check(CultState.read("garbage").count() == 0 && CultState.read("").count() == 0, "garbage ignored");
        check(CultState.read("ZCC1\nS bad line\nS 1 CAMP 1 2 3 4\nD x\nD 5\n").count() == 1, "damaged lines skipped");
        check(st.nearest(-400, 700, 10) == s && st.nearest(0, 0, 10) == null, "nearest");
    }

    // ---- plans ---------------------------------------------------------------------------------------
    static final Set<Mat> PASS = EnumSet.of(Mat.AIR, Mat.FERN, Mat.LADDER, Mat.TRAPDOOR_TOP, Mat.RED_CARPET, Mat.GRAY_CARPET, Mat.RED_CANDLE, Mat.LANTERN, Mat.SOUL_LANTERN);
    static Map<Long, Mat> grid(Plan p) {
        Map<Long, Mat> g = new HashMap<>();
        for (Put u : p.puts) g.put(k(u.x(), u.y(), u.z()), u.m());
        return g;
    }
    static long k(int x, int y, int z) { return ((long) (x + 64) << 40) | ((long) (y + 64) << 20) | (z + 64); }
    static boolean solid(Map<Long, Mat> g, int x, int y, int z) { Mat m = g.get(k(x, y, z)); return m == null ? y <= -1 : !PASS.contains(m); }
    static boolean ladder(Map<Long, Mat> g, int x, int y, int z) { return g.get(k(x, y, z)) == Mat.LADDER; }
    static boolean free3(Map<Long, Mat> g, int x, int y, int z) { return !solid(g, x, y, z) && !solid(g, x, y + 1, z) && !solid(g, x, y + 2, z); }
    static boolean stand(Map<Long, Mat> g, int x, int y, int z) { return free3(g, x, y, z) && (solid(g, x, y - 1, z) || ladder(g, x, y, z)); }

    static Set<Long> reach(Plan p, Map<Long, Mat> g) {
        Set<Long> seen = new HashSet<>(); ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[] {p.entrance[0], p.entrance[1], p.entrance[2]}); seen.add(k(p.entrance[0], p.entrance[1], p.entrance[2]));
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            List<int[]> next = new ArrayList<>();
            for (int[] dd : d) for (int dy = 1; dy >= -3; dy--) {
                int nx = c[0] + dd[0], ny = c[1] + dy, nz = c[2] + dd[1];
                if (!stand(g, nx, ny, nz)) continue;
                if (dy > 0 && solid(g, c[0], c[1] + 3, c[2])) continue;
                if (dy < 0 && (solid(g, nx, c[1], nz) || solid(g, nx, c[1] + 1, nz))) continue;
                next.add(new int[] {nx, ny, nz}); break;
            }
            for (int dy = -1; dy <= 1; dy += 2) { int ny = c[1] + dy; if ((ladder(g, c[0], c[1], c[2]) || ladder(g, c[0], ny, c[2])) && !solid(g, c[0], ny, c[2]) && !solid(g, c[0], ny + 1, c[2])) next.add(new int[] {c[0], ny, c[2]}); }
            if (g.get(k(c[0], c[1] - 1, c[2])) == Mat.TRAPDOOR_TOP) next.add(new int[] {c[0], c[1] - 1, c[2]});
            for (int[] n : next) if (Math.abs(n[0]) < 40 && Math.abs(n[2]) < 40 && n[1] > -20 && n[1] < 30 && seen.add(k(n[0], n[1], n[2]))) q.add(n);
        }
        return seen;
    }

    static void plans() {
        Set<String> shapes = new HashSet<>();
        for (SiteType t : SiteType.values()) for (int v = 0; v < 4; v++) {
            Plan p = CultPlan.build(t, v);
            String tag = t + "/" + v;
            Map<Long, Mat> g = grid(p);
            check(p.solidCount() > 60, "has blocks " + tag);
            check(!p.posts.isEmpty() && !p.chests.isEmpty(), "posts+chests " + tag);
            check(p.maxX - p.minX < 40 && p.maxZ - p.minZ < 40 && p.maxY - p.minY < 24, "bounded " + tag);
            if (CultRules.isHideout(t)) check(p.maxY <= 4 && p.minY >= -10, "hideout vertical range " + tag); else check(p.minY >= -1 && p.maxY <= 6, "surface range " + tag);
            for (Chest c : p.chests) check(g.get(k(c.x(), c.y(), c.z())) == Mat.CHEST, "chest block present " + tag);
            Set<Long> r = reach(p, g);
            for (Post s : p.posts) {
                check(stand(g, s.x(), s.y(), s.z()), "post is a standing cell " + tag + " " + s);
                check(r.contains(k(s.x(), s.y(), s.z())), "post reachable from entrance " + tag + " " + s);
                check(Math.abs(s.lx()) < 40, "look target sane");
            }
            for (Chest c : p.chests) {   // a chest must have a reachable neighbour cell
                boolean acc = false;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) acc |= r.contains(k(c.x() + d[0], c.y(), c.z() + d[1]));
                check(acc, "chest accessible " + tag + " " + c);
            }
            check(r.contains(k(p.entrance[0], p.entrance[1], p.entrance[2])), "entrance cell");
            if (CultRules.isHideout(t)) { boolean deep = false; for (long c : r) if (((c >> 20) & 0xFFFFF) - 64 <= -7) deep = true; check(deep, "hideout reaches depth " + tag); }
            // shapes differ by variant (rotation)
            StringBuilder sb = new StringBuilder(); for (Post s : p.posts) sb.append(s.x()).append(',').append(s.z()).append(';');
            shapes.add(tag + sb);
            if (v > 0) check(!shapes.contains(t + "/0" + sb) || t == SiteType.MEETING, "variant differs " + tag);
        }
        int hall = 0; for (Put u : CultPlan.build(SiteType.CELLAR, 0).puts) if (u.m() == Mat.BOOKSHELF) hall++;
        check(hall > 10, "cellar has bookshelves");
        Plan a = CultPlan.build(SiteType.ARCHIVE, 0), c = CultPlan.build(SiteType.CELLAR, 0);
        check(a.puts.size() != c.puts.size() && a.maxZ != c.maxZ, "hideout layouts differ");
    }

    static void text() {
        for (int v = 1; v <= 3; v++) {
            List<String> pages = GospelText.pages(GospelText.Kind.values()[v - 1], 2, "Una pista de prueba con texto suficiente para contar como pagina");
            check(pages.size() >= 4, "gospel pages " + v);
            for (String s : pages) check(s.length() > 20 && s.length() < 900, "page length");
        }
        for (GospelText.Kind k : GospelText.Kind.values()) for (int s = 0; s <= 4; s++) check(!GospelText.pages(k, s, "x").isEmpty() && GospelText.title(k).length() > 3, "text " + k);
        check(!GospelText.clue(GospelText.Kind.GOSPEL_I, SiteType.CAMP, 400, -300).isEmpty(), "clue");
        String c1 = GospelText.clue(GospelText.Kind.GOSPEL_I, SiteType.CELLAR, 433, 12), c3 = GospelText.clue(GospelText.Kind.GOSPEL_III, SiteType.CELLAR, 433, 12);
        check(!c1.contains("433") && c3.contains("440") || c3.contains("420") || c3.contains("433"), "clue precision grows with volume");
        for (GospelText.Kind k : GospelText.Kind.values()) for (String s : GospelText.pages(k, 4, "x")) check(!s.toLowerCase().contains("subaru"), "no copied names");
    }
}
