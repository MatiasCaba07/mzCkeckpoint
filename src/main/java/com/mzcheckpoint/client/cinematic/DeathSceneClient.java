package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.client.direct.DirectorClient;
import com.mzcheckpoint.cinematic.DeathScene;
import com.mzcheckpoint.direct.Ease;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Track;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Turns a {@link DeathScene.Plan} into a normal engine {@link Sequence} around the body of the local player, same pattern as the Petelgeuse scenes
 * (positions relative to the subject: forward / right / up) and plays it with {@link DirectorClient}. No camera code of its own.
 * Never touches the limbs: what is drawn of the body is decided by the model mixins (lost parts stay hidden).
 */
final class DeathSceneClient {
    private DeathSceneClient() {}

    /** Story scenes the client is playing right now raise the category (the server decides the rest). */
    static DeathScene.Category categoryNow() {
        if (SceneClient.active() || DirectorClient.active()) return DeathScene.Category.CINEMATIC;
        if (GardenIntroClient.wantsDetached() || GardenExitClient.wantsDetached()) return DeathScene.Category.NARRATIVE;
        return DeathScene.Category.ACCIDENT;
    }

    /** Plays the plan; returns false when it could not (no player / world), so the caller goes straight to the screen presentation. */
    static boolean play(Minecraft mc, DeathScene.Plan plan, float yawDeg) {
        if (mc.player == null || mc.level == null) return false;
        try {
            Vec3 feet = mc.player.position();
            double yaw = Math.toRadians(yawDeg);
            Sequence.Builder b = Sequence.begin();
            float total = 0;
            long seed = 100 + plan.category().ordinal() * 10L;
            DeathScene.ShotSpec prev = null;
            for (DeathScene.ShotSpec s : plan.shots()) {
                if (prev != null) b = transition(b, prev);
                b = b.shot(shot(feet, yaw, s, seed++));
                total += s.dur() + (prev != null && prev.after() != DeathScene.Trans.CUT ? prev.afterS() : 0f);
                prev = s;
            }
            if (plan.bars()) b = b.bars(Track.scalar().key(0, 0).key(0.8f, 0.11f).key(Math.max(1f, total - 0.8f), 0.11f).key(total, 0));
            DirectorClient.play(mc, b.build(), true, Float.MAX_VALUE);        // goes on while dying, never ended by damage
            return DirectorClient.playing();
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] escena de muerte: " + t);
            return false;
        }
    }

    private static Sequence.Builder transition(Sequence.Builder b, DeathScene.ShotSpec s) {
        return switch (s.after()) {
            case MORPH -> b.morph(s.afterS(), Ease.SMOOTHER);
            case FLASH -> b.flash(s.afterS(), s.rgb(), s.afterPeak());
            case DIP -> b.dip(s.afterS(), s.rgb());
            default -> b.cut();
        };
    }

    private static Shot shot(Vec3 feet, double yaw, DeathScene.ShotSpec s, long seed) {
        double[] a = at(feet, yaw, s.from()), c = at(feet, yaw, s.to()), look = at(feet, yaw, new double[] {0, 0, s.aimUp()});
        return Shot.on(s.dur(), (u, out) -> { for (int i = 0; i < 3; i++) out[i] = a[i] + (c[i] - a[i]) * u; })
            .ease(Ease.SMOOTHER)
            .aimAt(out -> { out[0] = look[0]; out[1] = look[1]; out[2] = look[2]; }, 0, 0, 0, 8.0, 1.0)
            .fov(Track.scalar().key(0, s.fov0()).key(s.dur(), s.fov1()))
            .roll(Track.scalar().key(0, 0).key(s.dur(), s.rollDeg()))
            .handheld(new Handheld(s.shake(), 0.9, seed, 0, 1));
    }

    /** Same frame as the Petelgeuse scenes: forward follows the subject's yaw, right is to his right. */
    private static double[] at(Vec3 feet, double yaw, double[] f) {
        return new double[] {feet.x - Math.sin(yaw) * f[0] - Math.cos(yaw) * f[1], feet.y + f[2], feet.z + Math.cos(yaw) * f[0] - Math.sin(yaw) * f[1]};
    }
}
