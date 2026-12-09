package com.mzcheckpoint.client.cinematic;

import java.util.*;

/**
 * Offline checks of the memory timeline (pure classes only: CinematicTiming, MemorySelector, ReviveFilter).
 *
 *   javac -d /tmp/tl -sourcepath src/main/java tools/com/mzcheckpoint/client/cinematic/TimelineCheck.java
 *   java -cp /tmp/tl com.mzcheckpoint.client.cinematic.TimelineCheck
 */
public final class TimelineCheck {
    static int failures;
    static void check(boolean ok, String what) { System.out.println((ok ? "  OK   " : "  FAIL ") + what); if (!ok) failures++; }

    public static void main(String[] a) {
        final long T = CinematicTiming.MEMORY_NS;
        check(T == 13_351_000_000L, "MEMORY_NS is still 13.351 s");

        int shotsMin = 999, shotsMax = 0; boolean contiguous = true, endsExact = true, noRepeat = true, leadOk = true, lastHolds = true;
        Set<List<Integer>> orders = new HashSet<>();
        for (long seed = 1; seed <= 300; seed++) {
            Random r = new Random(seed);
            List<MemorySelector.Shot> s = MemorySelector.plan(134, T, r);
            shotsMin = Math.min(shotsMin, s.size()); shotsMax = Math.max(shotsMax, s.size());
            for (int i = 1; i < s.size(); i++) if (s.get(i).startNs != s.get(i - 1).startNs + s.get(i - 1).durNs) contiguous = false;
            MemorySelector.Shot last = s.get(s.size() - 1);
            if (last.startNs + last.durNs != T) endsExact = false;
            if (Math.abs(s.get(0).startNs / 1e9 - 0.828) > 0.01) leadOk = false;
            if (last.durNs < 1_500_000_000L) lastHolds = false;
            Set<Integer> seen = new HashSet<>();
            for (var sh : s) if (!seen.add(sh.frame)) noRepeat = false;
            if (seed <= 50) { List<Integer> o = new ArrayList<>(); for (var sh : s) o.add(sh.frame); orders.add(o); }
        }
        check(contiguous, "300 plans: shots are back to back (no gaps, no overlaps)");
        check(endsExact, "300 plans: the last shot ends exactly at 13.351 s (duration untouched)");
        check(leadOk, "300 plans: black lead before the first shot = 0.83 s (0.25 s of the 4.04 s reference, stretched)");
        check(lastHolds, "300 plans: the last shot holds >= 1.5 s while the picture sinks to black");
        check(shotsMin >= 48 && shotsMax <= 72, "300 plans: " + shotsMin + ".." + shotsMax + " shots (reference has ~61; the cut lengths are random)");
        check(noRepeat, "300 plans with 134 captures: no capture repeats inside a sequence");
        check(orders.size() == 50, "50 different seeds give 50 different capture orders (selection is random)");

        // with few captures the deck may repeat, but never twice in a row
        boolean noTwice = true;
        for (long seed = 1; seed <= 100; seed++) {
            List<MemorySelector.Shot> s = MemorySelector.plan(5, T, new Random(seed));
            for (int i = 1; i < s.size(); i++) if (s.get(i).frame == s.get(i - 1).frame) noTwice = false;
        }
        check(noTwice, "5 captures only: repeats are allowed (deck reshuffles) but never back to back");

        check(CinematicTiming.envelope(0f) == 0f && CinematicTiming.envelope(13.351f) == 0f, "exposure is black at both ends");
        // the reference is at ~0.10 of its peak exposure when the first picture appears (0.25 s of 4.04 s)
        check(CinematicTiming.envelope(0.4f) < 0.04f && CinematicTiming.envelope(0.83f) < 0.12f, "exposure is ~black during the lead and ~0.1 when the first shot appears");
        float plateau = CinematicTiming.envelope(10.0f);
        check(plateau > 0.9f, "bright plateau around 10 s (" + plateau + ")");
        check(CinematicTiming.envelope(12.5f) < 0.45f && CinematicTiming.envelope(12.5f) < CinematicTiming.envelope(11.2f), "exposure sinks during the last ~1.8 s");
        boolean nan = false; for (float t = 0; t <= 13.4f; t += 0.01f) { float e = CinematicTiming.envelope(t); if (Float.isNaN(e) || e < 0 || e > 1) nan = true; }
        check(!nan, "exposure stays inside 0..1 for the whole sequence");

        // reference durations
        System.out.printf("  info: 1 reference frame = %.4f s here; mean cut (excluding the last shot) = ", CinematicTiming.REF_FRAME_S);
        List<MemorySelector.Shot> s = MemorySelector.plan(134, T, new Random(42));
        double sum = 0; for (int i = 0; i < s.size() - 1; i++) sum += s.get(i).durNs / 1e9;
        System.out.printf("%.3f s (reference 0.058 s x %.2f = %.3f s)%n", sum / (s.size() - 1), T / 1e9 / 4.04, 0.058 * T / 1e9 / 4.04);

        System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
