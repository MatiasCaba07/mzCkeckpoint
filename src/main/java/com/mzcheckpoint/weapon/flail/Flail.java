package com.mzcheckpoint.weapon.flail;

import com.mzcheckpoint.weapon.whip.WhipRope.Hit;
import com.mzcheckpoint.weapon.whip.WhipRope.Solid;
import com.mzcheckpoint.weapon.whip.WhipRope.V;
import java.util.List;

/**
 * Morningstar: a heavy head on a 5 block chain. Head physics (server and client) and chain shape (drawing).
 * Pure Java. Behaviour adapted from hahueuh 2.6.3 by NoiiLive, used with the author's permission.
 */
public final class Flail {
    public static final double CHAIN = 5.0, RADIUS = 0.45;
    public static final int SWING_TICKS = 14, SPIN_TICKS = 80, NODES = 16, REEL_TICKS = 6, FULL_MOMENTUM = 180;

    /** Entity box the thrown head can bounce on. */
    public record Box(V min, V max) {}

    public V pos, prev, vel = V.ZERO;
    public int swingTicks, spinElapsed, cooldown;
    public boolean spinning;
    /** Speed of the hit against a block or floor in the last tick, when it stopped a swing. */
    public double blockImpact;
    private double spinAngle;
    private int queued, reel;
    private V pending;
    public final V[] chain = new V[NODES], chainPrev = new V[NODES];

    public Flail(V start) { pos = prev = start; }

    public boolean reeling() { return pending != null; }
    public boolean active() { return swingTicks > 0 || pending != null; }
    public boolean canSwing() { return cooldown <= 0 && pending == null && swingTicks <= 4; }

    /** While spinning, one more turn can be queued. */
    public boolean queueSpin() {
        if (!spinning || swingTicks <= 0 || queued >= 1) return false;
        queued++;
        return true;
    }

    public void swing(V look, boolean spin, int cooldownTicks) {
        look = look.normalize();
        spinning = spin;
        spinAngle = 0;
        queued = 0;
        spinElapsed = 0;
        pending = null;
        cooldown = Math.max(1, cooldownTicks);
        if (spin) {
            swingTicks = SPIN_TICKS;
            V flat = new V(look.x(), 0, look.z());
            V tangent = flat.length() > 1e-3 ? new V(-flat.z(), 0, flat.x()).normalize() : new V(1, 0, 0);
            vel = tangent.scale(0.35).add(new V(0, 0.2, 0));
        } else {                        // first reel the head in, then throw it
            pending = look;
            reel = REEL_TICKS;
            swingTicks = 0;
        }
    }

    /** Takes the server's head position, to keep clients close to the hits. */
    public void correct(V p, V v) {
        if (pending == null) { pos = p; vel = v; }
    }

    public double momentum() { return Math.max(0, Math.min(1, spinElapsed / (double) FULL_MOMENTUM)); }
    /** Spin damage of the head: 10, growing to 35 with momentum. */
    public double spinDamage() { return 10 + 25 * momentum(); }

    /** Throw damage added for hitting close to the hand: (2 + 0.5 per Density level) per block short of full reach, minus 5. */
    public static double closeness(double reach, int density) {
        return (2 + 0.5 * density) * (CHAIN - Math.max(0, Math.min(CHAIN, reach))) - 5;
    }

    public void step(V anchor, Solid world, List<Box> bodies) {
        blockImpact = 0;
        if (cooldown > 0) cooldown--;
        prev = pos;
        if (pending != null) {
            V back = anchor.sub(pos);
            if (back.length() >= 0.8 && --reel > 0) {
                pos = pos.add(back.scale(0.5));
                vel = V.ZERO;
            } else {
                pos = anchor.add(pending.scale(0.4));
                vel = pending.scale(2.2);
                swingTicks = SWING_TICKS;
                pending = null;
            }
            return;
        }
        vel = vel.sub(new V(0, 0.08, 0));
        vel = new V(vel.x() * 0.94, vel.y() * 0.98, vel.z() * 0.94);
        if (swingTicks > 0 && !spinning && vel.length() > 1.2) vel = vel.add(new V(0, 0.06, 0));
        if (swingTicks > 0 && spinning) {
            spinElapsed++;
            V radial = new V(pos.x() - anchor.x(), 0, pos.z() - anchor.z());
            if (radial.length() > 0.01) {
                V tangent = new V(-radial.z(), 0, radial.x()).normalize();
                vel = vel.add(tangent.scale(0.18)).add(radial.normalize().scale(0.05)).add(new V(0, 0.08, 0));
                double cap = 0.6 + 2.2 * momentum();
                if (vel.length() > cap) vel = vel.scale(cap / vel.length());
            }
        }
        V next = pos.add(vel);
        Hit hit = vel.length() > 1e-4 ? world.clip(pos, next) : null;
        if (hit != null) {
            V n = hit.normal();
            next = hit.point().add(n.scale(RADIUS / 2));
            double into = vel.dot(n);
            if (into < 0) {
                V slide = vel.sub(n.scale(into));
                vel = spinning && swingTicks > 0 ? slide : slide.scale(0.7);
            }
            stopOnBlock(anchor, next, -into);
        }
        if (!spinning && (swingTicks > 0 || vel.length() > 0.6)) next = bounce(next, bodies);
        double probe = RADIUS / 2 + 0.1;
        Hit floor = world.clip(next, next.sub(new V(0, probe, 0)));
        if (floor != null && floor.normal().y() > 0.5) {
            double rest = floor.point().y() + RADIUS / 2;
            if (next.y() < rest) {
                next = new V(next.x(), rest, next.z());
                double drop = -vel.y(), friction = spinning && swingTicks > 0 ? 1.0 : 0.7;
                vel = new V(vel.x() * friction, Math.max(vel.y(), 0), vel.z() * friction);
                stopOnBlock(anchor, next, drop);
            }
        }
        if (swingTicks > 0 && spinning) {       // a spinning head flies out to the end of the chain
            V off = next.sub(anchor);
            double d = off.length(), min = CHAIN * (0.97 + 0.03 * momentum()) * Math.min(1, spinElapsed / 6.0);
            if (d > 1e-3 && d < min) next = anchor.add(off.scale(min / d));
        }
        V off = next.sub(anchor);
        if (off.length() > CHAIN) {
            V n = off.normalize();
            next = anchor.add(n.scale(CHAIN));
            double out = vel.dot(n);
            if (out > 0) vel = vel.sub(n.scale(out));
        }
        if (swingTicks > 0 && spinning) {
            double a0 = Math.atan2(prev.z() - anchor.z(), prev.x() - anchor.x()), a1 = Math.atan2(next.z() - anchor.z(), next.x() - anchor.x());
            spinAngle += Math.abs(Math.IEEEremainder(a1 - a0, Math.PI * 2));
            if (spinAngle >= Math.PI * 2) {
                if (queued > 0) { queued--; spinAngle -= Math.PI * 2; swingTicks = SPIN_TICKS; newTurn = true; }
                else { swingTicks = 0; spinning = false; }
            }
        }
        pos = next;
        if (swingTicks > 0) swingTicks--;
    }

    private boolean newTurn;
    /** True once after a queued turn starts (targets can be hit again). */
    public boolean takeNewTurn() {
        boolean t = newTurn;
        newTurn = false;
        return t;
    }

    private void stopOnBlock(V anchor, V at, double impact) {
        if (swingTicks <= 0 || impact < 0.35) return;
        blockImpact = impact;
        swingTicks = 0;
        spinning = false;
        spinAngle = 0;
        queued = 0;
        vel = anchor.sub(at).normalize().scale(0.45);
    }

    private V bounce(V next, List<Box> bodies) {
        double closest = Double.MAX_VALUE;
        V contact = null, normal = null;
        for (Box b : bodies) {
            V min = b.min().sub(new V(RADIUS, RADIUS, RADIUS)), max = b.max().add(new V(RADIUS, RADIUS, RADIUS));
            double t = entry(pos, next, min, max);
            if (t < 0) continue;
            V p = pos.add(next.sub(pos).scale(t));
            double d = p.sub(pos).length();
            if (d >= closest) continue;
            closest = d;
            contact = p;
            V off = p.sub(min.add(max).scale(0.5)), half = max.sub(min).scale(0.5);
            double ax = Math.abs(off.x()) / half.x(), ay = Math.abs(off.y()) / half.y(), az = Math.abs(off.z()) / half.z();
            if (ax >= ay && ax >= az) normal = new V(Math.signum(off.x()), 0, 0);
            else if (az >= ax && az >= ay) normal = new V(0, 0, Math.signum(off.z()));
            else normal = new V(0, Math.signum(off.y()), 0);
        }
        if (contact == null) return next;
        double into = vel.dot(normal);
        if (into < 0) vel = vel.sub(normal.scale(into)).scale(0.7).add(normal.scale(-into * 0.06));
        return contact.add(normal.scale(RADIUS / 2));
    }

    /** Fraction of {@code a→b} where the segment enters the box (0 if it starts inside), or -1. */
    private static double entry(V a, V b, V min, V max) {
        double lo = 0, hi = 1;
        double[] p = {a.x(), a.y(), a.z()}, d = {b.x() - a.x(), b.y() - a.y(), b.z() - a.z()},
                mn = {min.x(), min.y(), min.z()}, mx = {max.x(), max.y(), max.z()};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) {
                if (p[i] < mn[i] || p[i] > mx[i]) return -1;
                continue;
            }
            double t0 = (mn[i] - p[i]) / d[i], t1 = (mx[i] - p[i]) / d[i];
            lo = Math.max(lo, Math.min(t0, t1));
            hi = Math.min(hi, Math.max(t0, t1));
            if (lo > hi) return -1;
        }
        return lo;
    }

    /** Chain between hand and head (only needed where it is drawn). */
    public void stepChain(V anchor, Solid world) {
        int last = NODES - 1;
        if (chain[0] == null)
            for (int i = 0; i <= last; i++) chain[i] = chainPrev[i] = anchor.add(pos.sub(anchor).scale(i / (double) last));
        for (int i = 1; i < last; i++) {
            V cur = chain[i], v = cur.sub(chainPrev[i]).scale(0.97);
            chainPrev[i] = cur;
            chain[i] = cur.add(v).sub(new V(0, 0.05, 0));
        }
        chainPrev[0] = chain[0];
        chain[0] = anchor;
        chainPrev[last] = chain[last];
        chain[last] = pos;
        relax(anchor, 10);
        for (int i = 1; i < last; i++) {
            V from = chainPrev[i], to = chain[i];
            Hit h = to.sub(from).length() > 1e-4 ? world.clip(from, to) : null;
            if (h != null) to = h.point().add(h.normal().scale(0.07));
            Hit floor = world.clip(to, to.sub(new V(0, 0.17, 0)));
            if (floor != null && floor.normal().y() > 0.5 && to.y() < floor.point().y() + 0.07)
                to = new V(from.x() + (to.x() - from.x()) * 0.7, floor.point().y() + 0.07, from.z() + (to.z() - from.z()) * 0.7);
            chain[i] = to;
        }
        relax(anchor, 3);
        double tension = Math.max(0, Math.min(1, (pos.sub(anchor).length() / CHAIN - 0.82) / 0.18));
        for (int i = 1; tension > 0 && i < last; i++) {
            V straight = anchor.add(pos.sub(anchor).scale(i / (double) last));
            chain[i] = chain[i].add(straight.sub(chain[i]).scale(tension * 0.85));
        }
    }

    private void relax(V anchor, int iterations) {
        int last = NODES - 1;
        double spacing = CHAIN / last;
        for (int it = 0; it < iterations; it++) {
            chain[0] = anchor;
            chain[last] = pos;
            for (int i = 0; i < last; i++) {
                V a = chain[i], b = chain[i + 1], d = b.sub(a);
                double dist = d.length();
                if (dist < 1e-6) continue;
                double err = (dist - spacing) / dist;
                if (i == 0) chain[i + 1] = b.sub(d.scale(err));
                else if (i + 1 == last) chain[i] = a.add(d.scale(err));
                else { V s = d.scale(err * 0.5); chain[i] = a.add(s); chain[i + 1] = b.sub(s); }
            }
        }
    }
}
