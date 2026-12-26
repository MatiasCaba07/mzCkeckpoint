package com.mzcheckpoint.direct;

import java.util.ArrayList;
import java.util.List;

/**
 * A scene: shots one after another joined by transitions, plus a letterbox-bars track. Transitions are CENTRED on the boundary between two shots (like IC):
 * MORPH blends both cameras while both keep moving; FLASH and DIP cut at the boundary under a colour overlay; CUT is a plain cut.
 */
public final class Sequence {
    public enum Kind { CUT, MORPH, FLASH, DIP }

    public record Transition(Kind kind, float duration, Ease ease, int rgb, float peak) {
        public static final Transition CUT = new Transition(Kind.CUT, 0f, Ease.LINEAR, 0, 0f);
    }

    /** What to draw for one instant. */
    public static final class Frame {
        public final Pose pose = new Pose();
        public float overlayAlpha;
        public int overlayRgb;
        public float bars;          // fraction of the screen height covered by EACH bar
        public int shot;
        public boolean done;        // time is past the end
    }

    private final List<Shot> shots; private final List<Transition> trans; private final Track bars; private final float[] start; private final float total;
    private final Pose a = new Pose(), b = new Pose();

    private Sequence(List<Shot> shots, List<Transition> trans, Track bars) {
        this.shots = shots; this.trans = trans; this.bars = bars;
        start = new float[shots.size()];
        float t = 0;
        for (int i = 0; i < shots.size(); i++) { start[i] = t; t += shots.get(i).duration; }
        total = t;
    }

    public float total() { return total; }
    public int shotCount() { return shots.size(); }
    public void reset() { for (Shot s : shots) s.reset(); }

    public void sample(float t, Frame out) {
        out.overlayAlpha = 0f; out.overlayRgb = 0; out.done = t >= total;
        out.bars = bars.at(Math.min(t, total));
        float tt = Math.min(t, total);
        int i = 0;
        while (i < shots.size() - 1 && tt >= start[i + 1]) i++;
        for (int k = Math.max(0, i - 1); k <= Math.min(i, shots.size() - 2); k++) {          // transitions around this instant
            Transition tr = trans.get(k);
            if (tr.kind() == Kind.CUT) continue;
            float bound = start[k + 1], half = tr.duration() / 2f, x = (tt - bound) / half;
            if (Math.abs(x) >= 1f) continue;
            if (tr.kind() == Kind.MORPH) {
                shots.get(k).pose(tt - start[k], a);
                shots.get(k + 1).pose(tt - start[k + 1], b);
                Pose.blend(a, b, tr.ease().at((tt - (bound - half)) / tr.duration()), out.pose);
                out.shot = x < 0 ? k : k + 1;
                return;
            }
            int shot = tt < bound ? k : k + 1;                                            // FLASH / DIP: cut under the overlay
            shots.get(shot).pose(tt - start[shot], out.pose);
            out.shot = shot;
            float f = 1f - Math.abs(x);
            out.overlayAlpha = tr.kind() == Kind.FLASH ? tr.peak() * f * f : f;
            out.overlayRgb = tr.rgb();
            return;
        }
        shots.get(i).pose(tt - start[i], out.pose);
        out.shot = i;
    }

    public static Builder begin() { return new Builder(); }

    public static final class Builder {
        private final List<Shot> shots = new ArrayList<>(); private final List<Transition> trans = new ArrayList<>(); private Track bars = Track.constant(0f);

        public Builder shot(Shot s) {
            if (shots.size() > trans.size() + 1) throw new IllegalStateException("missing transition before this shot");
            if (shots.size() == trans.size() + 1) trans.add(Transition.CUT);           // no transition given: plain cut
            shots.add(s);
            return this;
        }
        private Builder tr(Transition t) {
            if (shots.isEmpty() || trans.size() >= shots.size()) throw new IllegalStateException("a transition goes between two shots");
            trans.add(t);
            return this;
        }
        public Builder cut() { return tr(Transition.CUT); }
        public Builder morph(float seconds, Ease ease) { return tr(new Transition(Kind.MORPH, seconds, ease, 0, 0f)); }
        public Builder flash(float seconds, int rgb, float peak) { return tr(new Transition(Kind.FLASH, seconds, Ease.LINEAR, rgb, peak)); }
        public Builder dip(float seconds, int rgb) { return tr(new Transition(Kind.DIP, seconds, Ease.LINEAR, rgb, 1f)); }
        public Builder bars(Track t) { bars = t; return this; }

        public Sequence build() {
            if (shots.isEmpty()) throw new IllegalStateException("a sequence needs at least one shot");
            if (trans.size() != shots.size() - 1) throw new IllegalStateException("transitions: " + trans.size() + ", shots: " + shots.size());
            for (int i = 0; i < trans.size(); i++) {
                Transition t = trans.get(i);
                float half = t.duration() / 2f;
                if (t.kind() != Kind.CUT && (t.duration() <= 0 || half > shots.get(i).duration || half > shots.get(i + 1).duration))
                    throw new IllegalStateException("transition " + i + " is longer than the shots it joins");
            }
            return new Sequence(List.copyOf(shots), List.copyOf(trans), bars);
        }
    }
}
