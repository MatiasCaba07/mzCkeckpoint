package com.mzcheckpoint.client.body;

import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import com.mzcheckpoint.client.direct.DirectorClient;
import com.mzcheckpoint.direct.Ease;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Track;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Short scene for the player who loses a limb (about 3 s): close on the wound / the limb falling, a red flash, then pulling back to see the body. Same engine and the
 * same frame (forward / right / up from the player) as the death scenes and the Petelgeuse scenes. Played only for the owner, never during a death scene or another
 * engine scene; further damage after the first second ends it (DirectorClient hurt grace) and the camera is handed back. A DIFFERENT feature from the death scenes.
 */
final class LimbLossScene {
    private LimbLossScene() {}

    static void play(Minecraft mc, int part, double lx, double ly, double lz) {
        if (mc.player == null || mc.level == null || mc.player.isDeadOrDying() || ReviveCinematic.isActive() || DirectorClient.active()) return;
        try {
            BodyPart bp = BodyPart.values()[Math.floorMod(part, BodyPart.values().length)];
            double side = bp.side();                                   // right +1 / left -1
            Vec3 feet = mc.player.position();
            double yaw = Math.toRadians(mc.player.getYRot());
            final double[] limb = {lx, ly, lz};
            Shot close = Shot.on(1.5f, (u, out) -> pos(feet, yaw, lerp(new double[] {1.9, side * 1.1, 1.5}, new double[] {1.3, side * 0.8, 1.1}, u), out))
                .ease(Ease.SMOOTHER).aimAt(out -> { out[0] = limb[0]; out[1] = limb[1]; out[2] = limb[2]; }, 0, 0, 0, 7.0, 1.0)
                .fov(Track.scalar().key(0, 56).key(1.5f, 42)).handheld(new Handheld(0.35, 0.9, 71, 0, 1));
            Shot back = Shot.on(1.4f, (u, o) -> pos(feet, yaw, lerp(new double[] {1.3, side * 0.8, 1.1}, new double[] {3.2, side * 1.6, 1.9}, u), o))
                .ease(Ease.SMOOTHER).aimAt(o -> { Vec3 p = mc.player.getPosition(DirectorClient.partial); o[0] = p.x; o[1] = p.y + 1.0; o[2] = p.z; }, 0, 0, 0, 6.0, 1.0)
                .fov(Track.scalar().key(0, 42).key(1.4f, 60)).handheld(Handheld.calm(72));
            Sequence seq = Sequence.begin().shot(close).flash(0.25f, 0x8B0000, 0.55f).shot(back)
                .bars(Track.scalar().key(0, 0).key(0.6f, 0.09f).key(2.5f, 0.09f).key(3.1f, 0)).build();
            DirectorClient.play(mc, seq, false, 1.0f);
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] escena de pérdida de miembro: " + t); }
    }

    private static double[] lerp(double[] a, double[] b, float u) { return new double[] {a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u}; }

    private static void pos(Vec3 feet, double yaw, double[] f, double[] out) {
        out[0] = feet.x - Math.sin(yaw) * f[0] - Math.cos(yaw) * f[1];
        out[1] = feet.y + f[2];
        out[2] = feet.z + Math.cos(yaw) * f[0] - Math.sin(yaw) * f[1];
    }
}
