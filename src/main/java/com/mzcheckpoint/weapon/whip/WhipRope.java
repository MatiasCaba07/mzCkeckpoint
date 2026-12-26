package com.mzcheckpoint.weapon.whip;

/**
 * Guiltywhip rope simulation (Verlet chain of 16 nodes), shared by server (hits) and client (drawing).
 * Pure Java so it can be tested without Minecraft. Behaviour adapted from hahueuh 2.6.3 by NoiiLive, used with the author's permission.
 */
public final class WhipRope {
    public static final int NODES = 16, CRACK_TICKS = 6, SWEEP_TICKS = 9, GRAPPLE_EXTEND = 4, GRAPPLE_HOLD = 8, GRAPPLE_COOLDOWN = 16;
    public static final int PULL_AT_REMAINING = 8;          // grappleTicks value at which the hook pulls
    public static final double IDLE_LENGTH = 2.5, CRACK_LENGTH = 4.0, GRAPPLE_LENGTH = 6.0;

    public record V(double x, double y, double z) {
        public static final V ZERO = new V(0, 0, 0), UP = new V(0, 1, 0);
        public V add(V o) { return new V(x + o.x, y + o.y, z + o.z); }
        public V sub(V o) { return new V(x - o.x, y - o.y, z - o.z); }
        public V scale(double s) { return new V(x * s, y * s, z * s); }
        public double dot(V o) { return x * o.x + y * o.y + z * o.z; }
        public V cross(V o) { return new V(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }
        public double length() { return Math.sqrt(x * x + y * y + z * z); }
        public V normalize() { double l = length(); return l < 1e-9 ? ZERO : scale(1 / l); }
    }

    public record Hit(V point, V normal) {}

    /** Block collision: first hit on the segment, or null. */
    public interface Solid { Hit clip(V from, V to); }

    public final V[] pos = new V[NODES], prev = new V[NODES];
    private V crackDir = V.ZERO, crackUp = V.UP, grappleDir = V.ZERO, grapplePoint = V.ZERO;
    private boolean sweeping, sweepFlip, wrap, grappleHit;
    private double reach, wrapRadius = 0.28;
    public int crackTicks, grappleTicks, cooldown;

    /** Starts hanging from the hand; links that would start inside the ground are laid on it. */
    public WhipRope(V anchor, Solid world) {
        for (int i = 0; i < NODES; i++) pos[i] = prev[i] = resolve(world, anchor, anchor.sub(new V(0, IDLE_LENGTH / (NODES - 1) * i, 0)));
    }

    public boolean ready() { return cooldown <= 0 && crackTicks <= 0 && grappleTicks <= 0; }
    public V crackDir() { return crackDir; }

    public double length() {
        if (grappleTicks > 0) return reach + wrapLength();
        return crackTicks > 0 ? CRACK_LENGTH : IDLE_LENGTH;
    }

    /** Damage grows from 30 % next to the hand to 100 % at the tip. */
    public static double damageFraction(int node) {
        return 0.3 + 0.7 * Math.max(0, Math.min(1, node / (double) (NODES - 1)));
    }

    /** Velocity added when the hook pulls along {@code to} (from the pulled body to the destination). */
    public static V pull(V to, double lift) {
        return to.normalize().scale(Math.min(1.45, 0.35 + to.length() * 0.19)).add(new V(0, lift, 0));
    }

    /** {@code dir}: where the whip lashes (normalised); {@code forward}: horizontal facing, used when looking straight up or down. */
    public void crack(V dir, V forward, boolean sweep, int cooldownTicks) {
        crackDir = dir.normalize();
        crackUp = perpUp(crackDir, forward);
        sweeping = sweep;
        if (sweep) sweepFlip = !sweepFlip;
        crackTicks = sweep ? SWEEP_TICKS : CRACK_TICKS;
        cooldown = Math.max(1, cooldownTicks);
    }

    /** {@code wrapAround}: radius of the entity to wrap, or 0 for a block or an empty throw ({@code hit} false). */
    public void grapple(V anchor, V point, V forward, double wrapAround, boolean hit) {
        wrap = wrapAround > 0;
        if (wrap) wrapRadius = Math.max(0.28, wrapAround);
        V to = point.sub(anchor);
        reach = Math.max(0.5, to.length());
        grappleDir = to.length() < 1e-3 ? forward : to.normalize();
        grapplePoint = point;
        grappleHit = hit;
        crackUp = perpUp(grappleDir, forward);
        grappleTicks = GRAPPLE_EXTEND + GRAPPLE_HOLD;
        cooldown = GRAPPLE_COOLDOWN;
    }

    /** One tick. {@code movedTarget}: current centre of the wrapped entity, or null if it did not move / is gone. */
    public void step(V anchor, V forward, V movedTarget, Solid world) {
        if (cooldown > 0) cooldown--;
        if (grappleTicks > 0) {
            if (movedTarget != null) grapplePoint = movedTarget;
            poseGrapple(anchor, world);
            grappleTicks--;
        } else if (crackTicks > 0) {
            poseCrack(anchor, world);
            crackTicks--;
        } else {
            idle(anchor, forward, world);
        }
    }

    private static V perpUp(V dir, V forward) {
        V up = V.UP.sub(dir.scale(dir.dot(V.UP)));
        if (up.length() < 1e-2) up = forward.sub(dir.scale(dir.dot(forward)));
        return up.normalize();
    }

    private void verlet(int i) {
        V cur = pos[i], vel = cur.sub(prev[i]).scale(0.96);
        prev[i] = cur;
        pos[i] = cur.add(vel).sub(new V(0, 0.04, 0));
    }

    private void idle(V anchor, V forward, Solid world) {
        for (int i = 1; i < NODES; i++) verlet(i);
        prev[0] = pos[0];
        pos[0] = anchor;
        relax(anchor, null, 8);
        // the first links keep the shape of a handle held pointing down and forward
        double spacing = length() / (NODES - 1);
        V handle = new V(forward.x() * 0.45, -0.9, forward.z() * 0.45).normalize();
        V first = anchor.add(handle.scale(spacing));
        pos[1] = pos[1].add(first.sub(pos[1]).scale(0.55));
        pos[2] = pos[2].add(first.add(handle.scale(spacing)).sub(pos[2]).scale(0.2));
        for (int i = 1; i < NODES; i++) pos[i] = resolve(world, prev[i], pos[i]);
        relax(anchor, null, 4);
        clampReach(anchor);
        for (int i = 1; i < NODES; i++) pos[i] = resolve(world, prev[i], pos[i]);   // relaxing may push links into the ground again
    }

    /** Moves node {@code i} towards the scripted shape; the tip lags more than the base. */
    private void follow(int i, V target, double settle, Solid world) {
        double f = 0.92 - 0.32 * (i / (double) (NODES - 1));
        f += (1 - f) * settle;
        V blended = pos[i].add(target.sub(pos[i]).scale(f));
        prev[i] = pos[i];
        pos[i] = resolve(world, prev[i], blended);
    }

    /** Point of the unrolling loop at parameter {@code t} beyond the front. */
    private V loop(V frontPos, V dir, double theta, double radius) {
        V centre = frontPos.add(crackUp.scale(radius));
        return centre.sub(crackUp.scale(radius * Math.cos(theta))).sub(dir.scale(radius * Math.sin(theta)));
    }

    private void poseCrack(V anchor, Solid world) {
        int total = sweeping ? SWEEP_TICKS : CRACK_TICKS;
        double elapsed = total - crackTicks, unroll = sweeping ? 2 : 4, len = length(), spacing = len / (NODES - 1);
        double front = Math.min(1, (elapsed + 1) / unroll), radius = 0.55 * (1 - 0.5 * front);
        double settle = sweeping ? 0 : clamp01((elapsed + 1 - unroll) / 2);
        V side = crackUp.cross(crackDir), dir = crackDir;
        double trail = 0;
        if (sweeping) {
            double p = elapsed / (total - 1), ease = p * p * (3 - 2 * p), sign = sweepFlip ? -1 : 1;
            double angle = Math.toRadians(sign * 70 * (1 - 2 * ease));
            dir = crackDir.scale(Math.cos(angle)).add(side.scale(Math.sin(angle)));
            trail = Math.toRadians(85) * sign * (1 - 0.78 * ease);
        }
        V walk = anchor;
        for (int i = 1; i < NODES; i++) {
            double t = i / (double) (NODES - 1);
            V target;
            if (sweeping) {
                double a = trail * t, b = t <= front ? 0 : (t - front) * len / radius;
                walk = walk.add(dir.scale(Math.cos(a) * Math.cos(b)).add(side.scale(Math.sin(a) * Math.cos(b)))
                        .add(crackUp.scale(Math.sin(b))).scale(spacing));
                target = walk;
            } else if (t <= front) {
                target = anchor.add(dir.scale(t * len));
            } else {
                target = loop(anchor.add(dir.scale(front * len)), dir, (t - front) * len / radius, radius);
            }
            follow(i, target, settle, world);
        }
        prev[0] = pos[0];
        pos[0] = anchor;
        relax(anchor, null, 4);
        clampReach(anchor);
    }

    private double wrapLength() { return wrap ? Math.PI * 2 * wrapRadius : 0; }

    private V wrapPath(double arc) {
        V flat = new V(grappleDir.x(), 0, grappleDir.z());
        V h = flat.length() < 1e-3 ? new V(1, 0, 0) : flat.normalize();
        V side = new V(-h.z(), 0, h.x());
        double r = wrapRadius, theta = arc / r;
        return grapplePoint.add(h.scale(r)).sub(h.scale(r * Math.cos(theta))).add(side.scale(r * Math.sin(theta)));
    }

    private V grapplePath(V anchor, double straight, double arc) {
        return arc <= straight ? anchor.add(grappleDir.scale(arc)) : wrapPath(arc - straight);
    }

    private void poseGrapple(V anchor, Solid world) {
        V to = grapplePoint.sub(anchor);
        double dist = Math.max(0.5, to.length());
        if (to.length() > 1e-3) grappleDir = to.normalize();
        if (grappleHit && dist > reach) reach = dist;
        double elapsed = GRAPPLE_EXTEND + GRAPPLE_HOLD - grappleTicks, front = Math.min(1, (elapsed + 1) / GRAPPLE_EXTEND);
        if (front >= 1 && grappleHit) { hold(anchor, world); return; }
        double len = dist + wrapLength(), radius = 0.55 * (1 - 0.5 * front), settle = clamp01((elapsed + 1 - GRAPPLE_EXTEND) / 2);
        for (int i = 1; i < NODES; i++) {
            double t = i / (double) (NODES - 1);
            V target = t <= front ? grapplePath(anchor, dist, t * len)
                    : loop(grapplePath(anchor, dist, front * len), grappleDir, (t - front) * len / radius, radius);
            follow(i, target, settle, world);
        }
        prev[0] = pos[0];
        pos[0] = anchor;
    }

    /** Taut rope: the last links stay pinned around the target (or on the block point). */
    private void hold(V anchor, Solid world) {
        double spacing = length() / (NODES - 1);
        V[] pins = new V[NODES];
        int wrapNodes = wrap ? Math.min(NODES - 2, Math.max(2, (int) Math.round(wrapLength() / spacing) + 1)) : 1;
        for (int i = NODES - wrapNodes; i < NODES; i++) pins[i] = wrap ? wrapPath(spacing * (i - (NODES - wrapNodes))) : grapplePoint;
        for (int i = 1; i < NODES; i++) if (pins[i] == null) verlet(i);
        prev[0] = pos[0];
        pos[0] = anchor;
        for (int i = 1; i < NODES; i++) if (pins[i] != null) { prev[i] = pos[i]; pos[i] = pins[i]; }
        relax(anchor, pins, 8);
        for (int i = 1; i < NODES; i++) if (pins[i] == null) pos[i] = resolve(world, prev[i], pos[i]);
        relax(anchor, pins, 4);
    }

    /** Keeps the links at equal distance. The hand (and any pinned node) never moves. */
    private void relax(V anchor, V[] pins, int iterations) {
        double spacing = length() / (NODES - 1);
        for (int it = 0; it < iterations; it++) {
            pos[0] = anchor;
            for (int i = 0; i < NODES - 1; i++) {
                V a = pos[i], b = pos[i + 1], d = b.sub(a);
                double dist = d.length();
                if (dist < 1e-6) continue;
                double err = (dist - spacing) / dist;
                boolean aFixed = i == 0 || (pins != null && pins[i] != null), bFixed = pins != null && pins[i + 1] != null;
                if (aFixed && bFixed) continue;
                if (aFixed) pos[i + 1] = b.sub(d.scale(err));
                else if (bFixed) pos[i] = a.add(d.scale(err));
                else { V s = d.scale(err * 0.5); pos[i] = a.add(s); pos[i + 1] = b.sub(s); }
            }
        }
    }

    private void clampReach(V anchor) {
        double spacing = length() / (NODES - 1);
        for (int i = 1; i < NODES; i++) {
            V off = pos[i].sub(anchor);
            double max = spacing * i, d = off.length();
            if (d > max) pos[i] = anchor.add(off.scale(max / d));
        }
    }

    private static V resolve(Solid world, V from, V to) {
        V d = to.sub(from);
        if (d.dot(d) > 1e-8) {
            Hit h = world.clip(from, to);
            if (h != null) to = h.point().add(h.normal().scale(0.08));
        }
        Hit floor = world.clip(to, to.sub(new V(0, 0.18, 0)));
        if (floor != null && floor.normal().y() > 0.5) {
            double rest = floor.point().y() + 0.08;
            if (to.y() < rest) {
                V drift = to.sub(from);
                to = new V(from.x() + drift.x() * 0.8, rest, from.z() + drift.z() * 0.8);
            }
        }
        return to;
    }

    private static double clamp01(double v) { return Math.max(0, Math.min(1, v)); }
}
