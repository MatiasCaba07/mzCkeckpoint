package com.mzcheckpoint.sloth;

import com.mzcheckpoint.weapon.whip.WhipRope.V;
import java.util.UUID;

/** Variants and hand placement of Sloth's authority. Pure Java; server (hits) and client (drawing) share it. */
public final class SlothRules {
    private SlothRules() {}

    public static final int PROVIDENCE = 0, UNSEEN_HANDS = 1, SEKHMET = 2;
    public static final double MAX_DISTANCE = 16, MIN_DISTANCE = 3;

    /** 55 / 40 / 5; {@code roll} in 0..99. */
    public static int variant(int roll) { return roll < 55 ? PROVIDENCE : roll < 95 ? UNSEEN_HANDS : SEKHMET; }

    public static double maxDistance(int variant) { return variant == SEKHMET ? MAX_DISTANCE / 2 : MAX_DISTANCE; }

    /** Deterministic value in [0,1) per owner, hand and purpose. */
    public static double rnd(UUID id, int hand, int salt) {
        long h = id.getMostSignificantBits() ^ id.getLeastSignificantBits();
        h ^= (hand + 1) * 0x9E3779B97F4A7C15L;
        h ^= (salt + 1) * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }

    public static int handCount(UUID id, int variant) {
        if (variant == PROVIDENCE) return 1;
        if (variant == SEKHMET) return 2;
        return 5 + (int) (rnd(id, 0, 0) * 11);              // 5 to 15
    }

    /** Size of Sekhmet's two hands: 3 to 6. */
    public static double sekhmetSize(UUID id) { return 3 + 3 * rnd(id, 0, 9); }

    public static V direction(double yaw, double pitch) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        return new V(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
    }

    /** Where the arms start: the back of a body standing at {@code feet}. */
    public static V anchor(V feet, double height, double yaw) {
        return feet.add(new V(0, height * 0.65, 0)).sub(direction(yaw, 0).scale(0.12));
    }

    /** Tip of hand {@code i}. When {@code flailing} each unseen hand whips around on its own. */
    public static V tip(UUID id, int variant, int i, V anchor, double yaw, double pitch, double distance, boolean flailing, double seconds) {
        V right = new V(-Math.cos(Math.toRadians(yaw)), 0, -Math.sin(Math.toRadians(yaw)));
        if (variant == PROVIDENCE) return anchor.add(direction(yaw, pitch).scale(distance));
        if (variant == SEKHMET) {
            double off = 0.6 + 0.2 * sekhmetSize(id);
            return anchor.add(right.scale(i == 0 ? -off : off)).add(direction(yaw, pitch).scale(distance));
        }
        if (flailing) {
            double phase = rnd(id, i, 4) * Math.PI * 2;
            double wy = yaw + 110 * Math.sin(seconds * 4.5 + phase), wp = pitch + 45 * Math.sin(seconds * 5.9 + phase * 2);
            return anchor.add(direction(wy, wp).scale(distance * (0.6 + 0.4 * rnd(id, i, 5))));
        }
        double side = (i % 2 == 0 ? 1 : -1) * (0.5 + 1.5 * rnd(id, i, 1));
        return anchor.add(direction(yaw, pitch).scale(Math.max(0.5, distance + rnd(id, i, 3) - 0.5)))
                .add(right.scale(side)).add(new V(0, -0.9 + 3.0 * rnd(id, i, 2), 0));
    }

    /** Compatibility below 100 has a price: seconds between damage (0 = none) and which ailments apply. */
    public static int damageInterval(int compatibility) {
        return compatibility < 50 ? 20 : compatibility < 75 ? 60 : compatibility < 90 ? 100 : 0;
    }
}
