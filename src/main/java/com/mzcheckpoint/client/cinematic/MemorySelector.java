package com.mzcheckpoint.client.cinematic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.mzcheckpoint.client.ReviveFilter;

/**
 * Decides, once and before the first frame, which captures are shown, in which order and for how long.
 * Pure logic: the whole plan is built here so nothing random happens per frame.
 *
 * Rhythm measured on the reference clip (4.04 s, 23.976 fps, ~60 shots): after ~0.25 s of black the shots follow
 * each other every 1 to 3 reference frames (1 frame in 7 of 10 cuts), never settling on a "slide". The last shot
 * holds while the picture sinks into black. The whole clip is stretched over the 13.351 s of the sequence, so
 * a reference frame lasts {@link CinematicTiming#REF_FRAME_S} s here and every cut is a multiple of it.
 * The sequence length itself is an input ({@code totalNs}) and is never changed here.
 */
public final class MemorySelector {
    private MemorySelector() {}

    public static final class Shot {
        public int frame;          // index into the snapshot (main image)
        public int ghost;          // index into the snapshot (double exposure)
        public long startNs, durNs;
        public long fadeInNs;      // dissolve from the previous shot, ends exactly at startNs
        public boolean burst;
        public boolean pushIn;     // slow push-in (true) or pull-back (false)
        public float zoomAmt;      // size of the slow move
        public float punch;        // extra zoom at the first instants of the shot
        public float flicker;      // how far the exposure sinks by the end of the shot
        public float kick;         // 0..1 pale flash at the cut
        public ReviveFilter.Look look;
    }

    /** Random order without repeats; reshuffles only when every capture has been used. */
    private static final class Deck {
        private final int[] order;
        private int pos;
        private final Random r;
        Deck(int n, Random r) {
            this.r = r;
            order = new int[n];
            for (int i = 0; i < n; i++) order[i] = i;
            shuffle();
        }
        private void shuffle() {
            for (int i = order.length - 1; i > 0; i--) {
                int j = r.nextInt(i + 1);
                int t = order[i]; order[i] = order[j]; order[j] = t;
            }
            pos = 0;
        }
        int next(int avoid) {
            if (pos >= order.length) {
                shuffle();
                if (order.length > 1 && order[0] == avoid) { int t = order[0]; order[0] = order[1]; order[1] = t; }
            }
            return order[pos++];
        }
    }

    /** @param p progress (0..1) of the sequence at the middle of the shot */
    private static Shot newShot(Random r, long startNs, long durNs, float p, boolean burst, boolean first) {
        Shot s = new Shot();
        s.burst = burst;
        s.startNs = startNs;
        s.durNs = durNs;
        // the reference cuts are hard: only a few render frames of dissolve, none for the very first shot
        s.fadeInNs = first ? 0L : Math.min((long) (durNs * 0.22), 45_000_000L);
        s.pushIn = r.nextFloat() < 0.70f;
        s.zoomAmt = 0.06f + r.nextFloat() * 0.08f;
        s.punch = burst ? 0.08f + r.nextFloat() * 0.05f : 0.10f + r.nextFloat() * 0.10f;
        s.flicker = 0.25f + r.nextFloat() * 0.30f;
        s.kick = r.nextFloat() < 0.25f ? 0.5f + r.nextFloat() * 0.5f : 0f;
        s.look = ReviveFilter.Look.forShot(r, p);
        if (burst) s.look.second = Math.max(s.look.second, 0.3f);
        return s;
    }

    public static List<Shot> plan(int frameCount, long totalNs, Random r) {
        List<Shot> list = new ArrayList<>();
        if (frameCount <= 0) return list;

        final long unit = (long) (CinematicTiming.REF_FRAME_S * 1e9f);                  // one reference frame
        long t = (long) (CinematicTiming.LEAD_FRAC * totalNs);                          // black lead of the clip
        final long lastStart = (long) (CinematicTiming.LAST_SHOT_FRAC * totalNs);       // the sinking shot starts here
        while (t < lastStart) {
            float p = (float) t / (float) totalNs;
            // cuts of the reference: 1 frame (flash) most of the time, 2 often, 3 rarely; a bit calmer while it ramps up
            boolean ramp = p < 0.31f;
            double roll = r.nextDouble();
            int frames = roll < (ramp ? 0.80 : 0.66) ? 1 : (roll < (ramp ? 0.98 : 0.96) ? 2 : 3);
            long dur = frames * unit;
            long left = lastStart - t;
            if (left - dur < unit * 3 / 4) dur = left;           // never leave a sliver before the last shot
            list.add(newShot(r, t, dur, (t + dur / 2f) / (float) totalNs, frames == 1, list.isEmpty()));
            t += dur;
        }
        // the last shot of the reference: one picture that holds while the exposure sinks to black
        Shot last = newShot(r, lastStart, totalNs - lastStart, (lastStart + totalNs) / 2f / (float) totalNs, false, list.isEmpty());
        last.pushIn = true;
        last.zoomAmt = 0.08f;
        last.punch = 0f;
        last.flicker = 0f;
        last.kick = 0f;
        last.fadeInNs = Math.min(last.fadeInNs, unit);
        list.add(last);

        // which capture goes where: a deck, so nothing repeats until all of them were used
        Deck deck = new Deck(frameCount, r);
        int prev = -1;
        for (Shot s : list) {
            s.frame = deck.next(prev);
            if (frameCount > 1) {
                int g;
                int tries = 0;
                do { g = r.nextInt(frameCount); tries++; }
                while (tries < 8 && (g == s.frame || (frameCount > 2 && g == prev)));
                s.ghost = g;
            } else {
                s.ghost = s.frame;
                s.look.second = 0f;
            }
            prev = s.frame;
        }
        return list;
    }
}
