package com.mzcheckpoint.client.direct;

import com.mzcheckpoint.direct.Ease;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Orbit;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Spline;
import com.mzcheckpoint.direct.Track;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Test scene for the cinematic engine (20-ish seconds, 4 shots, 3 different transitions) built around the player and the nearest living entity (or a point 5 blocks
 * ahead when there is none). It only shows what the engine can do: crane with look-at, orbit with roll, over-the-shoulder with hand-held, and a dolly-zoom.
 * No story, no sounds, no existing cinematic is touched.
 */
final class DirectorDemo {
    private DirectorDemo() {}

    static Sequence build(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        Vec3 feet = mc.player.position();
        double yaw = Math.toRadians(mc.player.getYRot());
        final double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);   // forward and right (horizontal)

        LivingEntity ent = null; double best = Double.MAX_VALUE;
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(16), x -> x != mc.player && x.isAlive())) {
            double d = e.distanceToSqr(mc.player); if (d < best) { best = d; ent = e; }
        }
        final LivingEntity focusEnt = ent;
        final double[] snap = ent != null ? new double[] {ent.getX(), ent.getY() + ent.getBbHeight() * 0.65, ent.getZ()} : new double[] {feet.x + fx * 5, feet.y + 1.2, feet.z + fz * 5};
        Shot.Target focus = out -> {                                              // live position of the subject; its last known place if it vanishes
            if (focusEnt != null && !focusEnt.isRemoved()) {
                Vec3 v = focusEnt.getPosition(DirectorClient.partial);
                snap[0] = v.x; snap[1] = v.y + focusEnt.getBbHeight() * 0.65; snap[2] = v.z;
            }
            out[0] = snap[0]; out[1] = snap[1]; out[2] = snap[2];
        };
        Shot.Target both = out -> {                                              // between the player and the subject
            focus.at(out);
            Vec3 p = mc.player.getPosition(DirectorClient.partial);
            out[0] = (out[0] + p.x) / 2; out[1] = (out[1] + p.y + 1.0) / 2; out[2] = (out[2] + p.z) / 2;
        };
        Shot.Target player = out -> { Vec3 p = mc.player.getPosition(DirectorClient.partial); out[0] = p.x; out[1] = p.y + 1.3; out[2] = p.z; };

        // 1: crane up and over, always looking between player and subject
        Shot crane = Shot.on(6f, new Spline(rel(feet, fx, fz, rx, rz, -5.5, 2.5, 1.0), rel(feet, fx, fz, rx, rz, -3.5, 4.0, 3.2), rel(feet, fx, fz, rx, rz, -1.0, 3.0, 4.4)))
            .aimAt(both, 0, 0, 0, 2.0, 1.0).fov(Track.scalar().key(0, 52).key(6, 66)).handheld(Handheld.calm(11));

        // 2: orbit around the subject, slightly tilted, a little push-in
        double dx = feet.x - snap[0], dz = feet.z - snap[2];
        double a0 = Math.toDegrees(Math.atan2(-dx, dz));
        Shot orbit = Shot.on(6f, new Orbit(snap[0], snap[1], snap[2], 6.0, 4.0, a0, a0 + 75, 0.4, -0.2))
            .aimAt(focus, 0, 0, 0, 6.0, 0.85).fov(Track.scalar().key(0, 68).key(6, 56))
            .roll(Track.scalar().key(0, 0).key(3, 2.5f).key(6, 0)).handheld(Handheld.calm(23));

        // 3: over the shoulder of the player, looking at the subject (hand-held with a small shake at the start)
        Shot shoulder = Shot.on(5f, new Spline(rel(feet, fx, fz, rx, rz, -2.6, -0.9, 1.9), rel(feet, fx, fz, rx, rz, -2.9, -1.1, 1.8)))
            .aimAt(focus, 0, 0, 0, 3.5, 1.0).fov(Track.constant(60f)).handheld(new Handheld(0.30, 1.3, 37, 0.6, 0.8));

        // 4: dolly zoom: the camera backs away from the subject while the lens closes, so the subject keeps its size and the background compresses
        double len = Math.max(0.5, Math.hypot(dx, dz)), ux = dx / len, uz = dz / len;
        double d0 = 3.2, d1 = 7.5, h = 1.4;
        Shot dolly = Shot.on(4f, new Spline(new double[] {snap[0] + ux * d0, snap[1] + h - 1.0, snap[2] + uz * d0}, new double[] {snap[0] + ux * d1, snap[1] + h - 1.0, snap[2] + uz * d1}))
            .aimAt(focus, 0, 0, 0, 8.0, 1.0).fov(dollyFov(70f, d0, d1, 4f)).handheld(Handheld.calm(41));

        float total = 6 + 6 + 5 + 4;
        return Sequence.begin()
            .shot(crane).morph(1.2f, Ease.SMOOTHER)
            .shot(orbit).flash(0.3f, 0xFFFFFF, 0.7f)
            .shot(shoulder).morph(1.0f, Ease.SMOOTHER)
            .shot(dolly)
            .bars(Track.scalar().key(0, 0).key(1.2f, 0.11f).key(total - 1.2f, 0.11f).key(total, 0))
            .build();
    }

    private static double[] rel(Vec3 feet, double fx, double fz, double rx, double rz, double fwd, double right, double up) {
        return new double[] {feet.x + fx * fwd + rx * right, feet.y + up, feet.z + fz * fwd + rz * right};
    }

    /** FOV that keeps the subject the same size while the camera goes from distance d0 to d1 (eased like the path). */
    private static Track dollyFov(float fov0, double d0, double d1, float dur) {
        Track t = Track.scalar();
        double k = Math.tan(Math.toRadians(fov0 / 2.0));
        int n = 16;
        for (int i = 0; i <= n; i++) {
            float f = i / (float) n;
            double d = d0 + (d1 - d0) * Ease.SMOOTHER.at(f);
            t.key(dur * f, (float) Math.toDegrees(2 * Math.atan(k * d0 / d)), Ease.LINEAR);
        }
        return t;
    }
}
