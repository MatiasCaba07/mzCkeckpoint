package com.mzcheckpoint.client.explore;

import com.mzcheckpoint.client.direct.DirectorClient;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Spline;
import com.mzcheckpoint.direct.Track;
import com.mzcheckpoint.explore.ExploreCinePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Plays the short "something changed over there" glance of an exploration site with the existing director engine (it only calls {@code DirectorClient.play}; nothing of the
 * engine is changed). One shot: the camera drifts a little from the player's eyes while it looks at the point; letterbox bars; the engine's own skip (3 presses) and the
 * hand-back morph apply. Never starts over another scene. UNVERIFIED: not compiled, not seen in game.
 */
public final class ExploreCineClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ExploreCinePayload.TYPE, (payload, context) -> context.client().execute(() -> play(context.client(), payload)));
    }

    private static void play(Minecraft mc, ExploreCinePayload p) {
        if (mc.player == null || mc.level == null || DirectorClient.active()) return;
        float sec = Math.max(2f, Math.min(6f, p.seconds()));
        Vec3 eye = mc.player.getEyePosition();
        double dx = p.x() - eye.x, dz = p.z() - eye.z, len = Math.max(0.001, Math.hypot(dx, dz));
        double ux = dx / len, uz = dz / len, step = Math.min(1.5, len * 0.25);
        double[] a = {eye.x, eye.y, eye.z}, b = {eye.x + ux * step, eye.y + 0.1, eye.z + uz * step};
        double[] target = {p.x(), p.y(), p.z()};
        Shot shot = Shot.on(sec, new Spline(a, b)).aimAt(out -> { out[0] = target[0]; out[1] = target[1]; out[2] = target[2]; }, 0, 0, 0, 5.0, 1.0)
            .fov(Track.constant(62f)).handheld(Handheld.calm(7));
        Sequence s = Sequence.begin().shot(shot).bars(Track.scalar().key(0, 0).key(0.6f, 0.08f).key(sec - 0.6f, 0.08f).key(sec, 0)).build();
        DirectorClient.play(mc, s);
    }
}
