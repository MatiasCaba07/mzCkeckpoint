package com.mzcheckpoint.direct;

import java.util.ArrayList;
import java.util.List;

/**
 * Animated scalar (FOV, roll, bars, aim angles...) made of keyframes. Every keyframe carries the easing used to travel to the NEXT one, so a shot can hold,
 * accelerate and settle (IC only interpolates linearly between keyframes). Before the first / after the last keyframe the value is held. An angle track
 * travels the shortest way round (350 -> 10 passes through 0).
 */
public final class Track {
    private final boolean angle;
    private final List<float[]> keys = new ArrayList<>();       // {time, value}
    private final List<Ease> eases = new ArrayList<>();

    private Track(boolean angle) { this.angle = angle; }
    public static Track scalar() { return new Track(false); }
    public static Track angle() { return new Track(true); }
    public static Track constant(float v) { return scalar().key(0f, v); }

    /** Keyframe; the easing to the next one is smoother-step. Times must be increasing. */
    public Track key(float t, float v) { return key(t, v, Ease.SMOOTHER); }

    public Track key(float t, float v, Ease easeToNext) {
        if (!keys.isEmpty() && t <= keys.get(keys.size() - 1)[0]) throw new IllegalArgumentException("keyframes must be increasing in time: " + t);
        keys.add(new float[] {t, v}); eases.add(easeToNext);
        return this;
    }

    public float at(float t) {
        if (keys.isEmpty()) return 0f;
        float[] first = keys.get(0), last = keys.get(keys.size() - 1);
        if (t <= first[0]) return first[1];
        if (t >= last[0]) return last[1];
        int i = 0;
        while (keys.get(i + 1)[0] < t) i++;
        float[] a = keys.get(i), b = keys.get(i + 1);
        float w = eases.get(i).at((t - a[0]) / (b[0] - a[0]));
        return angle ? a[1] + Pose.angleDiff(a[1], b[1]) * w : a[1] + (b[1] - a[1]) * w;
    }
}
