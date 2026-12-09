package com.mzcheckpoint;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Offline model of the checkpoint SELECTION logic (no Minecraft needed): DeathLog + CheckpointPolicy, the real
 * classes of the mod, against a faithful copy of the logic the mod had before. It does not touch the block
 * journal, the player state or the network: those can only be exercised inside the game.
 *
 *   javac -d /tmp/sim src/main/java/com/mzcheckpoint/DeathLog.java src/main/java/com/mzcheckpoint/CheckpointPolicy.java tools/com/mzcheckpoint/CheckpointSim.java
 *   java -cp /tmp/sim com.mzcheckpoint.CheckpointSim
 */
public final class CheckpointSim {
    static int failures = 0;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "  OK   " : "  FAIL ") + what);
        if (!ok) failures++;
    }

    // ------------------------------------------------------------------ the logic as it was before (ZeroCheckpoint 2.0.0 as received)
    static final class OldModel {
        static final long WINDOW = 180000L;
        final ArrayDeque<Integer> h = new ArrayDeque<>();
        final ArrayDeque<Long> times = new ArrayDeque<>();
        Integer loopCheckpoint;
        boolean loopPending;

        void save(int id) { h.addLast(id); while (h.size() > 10) h.pollFirst(); }

        void die(long now) {
            while (!times.isEmpty() && now - times.peekFirst() > WINDOW) times.pollFirst();
            boolean started = times.isEmpty();
            times.addLast(now);
            boolean loop = times.size() >= 10;
            if (loop) times.clear();
            if (started && !h.isEmpty()) loopCheckpoint = h.peekLast();
            if (loop) loopPending = true;
        }

        int restore() {
            boolean loop = loopPending; loopPending = false;
            Integer cp = null;
            if (loop) {
                cp = loopCheckpoint; loopCheckpoint = null;
                if (cp == null && !h.isEmpty()) cp = h.peekLast();
                if (cp != null) { h.clear(); h.addLast(cp); }
            } else if (!h.isEmpty()) cp = h.peekLast();
            return cp;
        }
    }

    // ------------------------------------------------------------------ the logic as it is now
    static final class NewModel {
        final ArrayDeque<Integer> h = new ArrayDeque<>();
        final DeathLog log = new DeathLog();
        boolean loopPending;

        void save(int id) { CheckpointPolicy.push(h, id, 10); }

        void die(long now) { if (log.record(now).loop()) loopPending = true; }

        int restore() {
            boolean loop = loopPending; loopPending = false;
            CheckpointPolicy.Pick<Integer> p = CheckpointPolicy.select(h, loop);
            return p == null ? -1 : p.cp();
        }
    }

    public static void main(String[] args) {
        System.out.println("== Scenario 1: 10 checkpoints (one per minute), then 35 deaths 2 s apart ==");
        OldModel o = new OldModel();
        NewModel n = new NewModel();
        for (int i = 1; i <= 10; i++) { o.save(i); n.save(i); }
        List<Integer> oldSel = new ArrayList<>(), newSel = new ArrayList<>();
        long t = 1_000_000L;
        for (int d = 1; d <= 35; d++) {
            t += 2000;
            o.die(t); n.die(t);
            oldSel.add(o.restore());
            newSel.add(n.restore());
        }
        System.out.println("  death :  " + range(1, 35));
        System.out.println("  old   :  " + oldSel);
        System.out.println("  new   :  " + newSel);
        System.out.println("  history now (old): " + o.h + "   (new): " + n.h);

        long oldDistinct = oldSel.stream().distinct().count();
        check(oldDistinct == 1, "OLD logic reproduces the report: the loop never goes back further (" + oldDistinct + " distinct target)");
        check(newSel.subList(0, 9).stream().allMatch(x -> x == 10), "NEW: deaths 1-9 restore the newest checkpoint (10)");
        check(newSel.get(9) == 9 && newSel.subList(10, 19).stream().allMatch(x -> x == 9), "NEW: loop at death 10 steps back to 9 and deaths 11-19 keep using it");
        check(newSel.get(19) == 8 && newSel.subList(20, 29).stream().allMatch(x -> x == 8), "NEW: loop at death 20 steps back to 8");
        check(newSel.get(29) == 7 && newSel.subList(30, 35).stream().allMatch(x -> x == 7), "NEW: loop at death 30 steps back to 7");
        check(n.h.size() == 7 && n.h.peekFirst() == 1, "NEW: the history was trimmed one step per loop, never cleared (1..7 kept)");

        System.out.println("== Scenario 2: 200 consecutive deaths, only 3 checkpoints ==");
        NewModel m = new NewModel();
        for (int i = 1; i <= 3; i++) m.save(i);
        boolean ok = true; int min = 99;
        t = 5_000_000L;
        for (int d = 1; d <= 200; d++) {
            t += 1000;
            m.die(t);
            int sel = m.restore();
            if (sel < 1) ok = false;
            min = Math.min(min, sel);
        }
        check(ok && min == 1 && m.h.size() == 1, "NEW: 200 deaths never run out of checkpoints; the oldest one is the floor (never dropped)");

        System.out.println("== Scenario 3: autosaves keep arriving while it loops ==");
        NewModel a = new NewModel();
        for (int i = 1; i <= 10; i++) a.save(i);
        t = 9_000_000L; int nextId = 11; boolean fine = true;
        for (int d = 1; d <= 60; d++) {
            t += 20_000;                    // a death every 20 s: 10 deaths do not fit in 3 minutes -> never a loop
            a.die(t);
            if (a.restore() != a.h.peekLast()) fine = false;
            if (d % 3 == 0) a.save(nextId++);
        }
        check(fine && a.h.size() == 10, "NEW: slow deaths (no loop) always restore the newest checkpoint and the history stays at its cap (10)");

        System.out.println("== Scenario 4: 12 checkpoints pushed, cap of 10 ==");
        ArrayDeque<Integer> cap = new ArrayDeque<>();
        for (int i = 1; i <= 12; i++) CheckpointPolicy.push(cap, i, 10);
        check(cap.size() == 10 && cap.peekFirst() == 3 && cap.peekLast() == 12, "push keeps the 10 newest");

        System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    static String range(int a, int b) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = a; i <= b; i++) sb.append(i).append(i < b ? ", " : "");
        return sb.append("]").toString();
    }
}
