package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.leviathan.SceneCamPayload;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.leviathan.SceneScript.Shot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Client side of the whale cinematics: plays the {@link SceneScript} the server sent (smooth shots, black fades, shake, caption, bars). The pose maths lives in
 * {@link SceneScript#pose} (pure, tested). The camera is detached from the player (the real player model is drawn: see CameraCinematicMixin), kept out of blocks
 * for close shots, and handed back by a final toPlayer shot (no pop). Ends by itself on disconnect, when there is no level, or on an empty script.
 * rel shots follow the nearest LeviathanEntity (live position, found every 5 ticks, last known position kept if it vanishes for a moment) and fall back to
 * the player's eye when none exists. UNVERIFIED: Camera/GuiGraphics calls shared with WhaleIntroClient, Entity#getPosition(float).
 */
public final class SceneClient implements ClientModInitializer {
    private static SceneScript script;
    private static int age = -1, total;
    private static Entity whale;
    private static double wx, wy, wz;
    private static final double[] prevCam = new double[3], prevLook = new double[3], out = new double[6];
    private static int shotIdx = -1;
    private static boolean havePrev;
    private static float frozenYaw, frozenPitch;
    private static net.minecraft.client.CameraType savedCam;      // first-person hand/weapon is drawn only in first person: scenes switch to third person and hand the setting back

    private static float fovMul = 1F, rollDeg = 0F;
    private static java.lang.reflect.Field rotField;
    private static boolean rotLooked;

    /** FOV multiplier of the running scene (1 when none). */
    public static float fovMul() { return script != null && age >= 0 ? fovMul : 1F; }

    /** Applies the scene's roll to the camera's rotation quaternion. Found by TYPE through reflection (names differ between mappings); if it is not there the roll is simply skipped. */
    public static void applyRoll(Object camera) {
        if (script == null || age < 0 || Math.abs(rollDeg) < 0.01F) return;
        try {
            if (!rotLooked) {
                rotLooked = true;
                for (var f : camera.getClass().getDeclaredFields()) if (f.getType() == org.joml.Quaternionf.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); rotField = f; break; }
            }
            if (rotField != null) ((org.joml.Quaternionf) rotField.get(camera)).rotateZ((float) Math.toRadians(rollDeg));
        } catch (Throwable ignored) { rotField = null; }
    }

    public static boolean active() { return script != null && age >= 0; }
    /** En las escenas de la Ballena no se dibuja a los jugadores (ver PetelHidePlayersMixin). */
    public static boolean hidingPlayers() { return active() && script.cine; }

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SceneCamPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> start(ctx.client(), p.script())));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> end());
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {          // the player watches: controls released and view frozen (cinematic engine services); jump / sneak 3 times skips to the hand-back
            if (script == null || age < 0 || mc.player == null) return;
            try {
                if (com.mzcheckpoint.client.direct.DirectorClient.pollSkip(mc)) skip();
                net.minecraft.client.KeyMapping.releaseAll();
                mc.player.setYRot(frozenYaw); mc.player.setXRot(frozenPitch);
            } catch (Throwable t) { System.err.println("[ZeroCheckpoint] bloqueo de controles de la escena: " + t); }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (script == null) return;
            if (mc.level == null || mc.player == null || ++age > total) { end(); return; }
            if (age % 5 == 0 && (whale == null || whale.isRemoved())) {
                try { Entity best = null; double bd = Double.MAX_VALUE;
                    for (var e : mc.level.getEntitiesOfClass(LeviathanEntity.class, mc.player.getBoundingBox().inflate(300))) { double d = e.distanceToSqr(mc.player); if (d < bd) { bd = d; best = e; } }
                    whale = best; } catch (Throwable ignored) { whale = null; }
            }
        });
    }

    private static void start(Minecraft mc, SceneScript s) {
        if (s == null || s.shots.isEmpty() || mc.player == null) { end(); return; }
        com.mzcheckpoint.client.direct.WhaleSceneEngine.reset();
        script = s; total = s.total(); age = 0; shotIdx = -1; havePrev = false; whale = null;
        var e = mc.player.getEyePosition(); wx = e.x; wy = e.y; wz = e.z;
        frozenYaw = mc.player.getYRot(); frozenPitch = mc.player.getXRot();
        com.mzcheckpoint.client.direct.DirectorClient.hold("whale_scene", true, true);
        try { if (savedCam == null) { savedCam = mc.options.getCameraType(); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); } } catch (Throwable ignored) { savedCam = null; }
    }

    /** Skip gesture: jumps to the final hand-back shot (so the camera still slides back to the player) or ends the scene when the script has none. */
    private static void skip() {
        if (script == null || script.shots.isEmpty()) return;
        Shot last = script.shots.get(script.shots.size() - 1);
        int from = total - Math.min(last.dur, total);
        if (last.toPlayer && age < from) age = from; else if (!last.toPlayer) end();
        com.mzcheckpoint.client.direct.DirectorClient.resetSkip();
    }

    private static void end() {
        com.mzcheckpoint.client.direct.DirectorClient.release("whale_scene");
        try { if (savedCam != null) { Minecraft.getInstance().options.setCameraType(savedCam); } } catch (Throwable ignored) { }
        savedCam = null;
        fovMul = 1F; rollDeg = 0F; script = null; age = -1; whale = null; havePrev = false; shotIdx = -1; }

    /** The tick's shot index and local tick for the current time. */
    private static int locate(double t, double[] local) {
        double acc = 0;
        for (int i = 0; i < script.shots.size(); i++) {
            int d = script.shots.get(i).dur;
            if (t < acc + d || i == script.shots.size() - 1) { local[0] = Math.min(d, t - acc); return i; }
            acc += d;
        }
        return script.shots.size() - 1;
    }

    /** out: yaw, pitch, x, y, z. false = leave the camera alone. */
    public static boolean pose(Minecraft mc, float partial, double[] o) {
        if (script == null || age < 0 || mc.player == null || mc.level == null) return false;
        try {
            if (whale != null && !whale.isRemoved()) { Vec3 w = whale.getPosition(partial); wx = w.x; wy = w.y; wz = w.z; }
            double t = age + partial; double[] loc = new double[1];
            int i = locate(t, loc);
            if (shotIdx < 0) { shotIdx = i; havePrev = false; }
            while (shotIdx < i) {                                            // entering a new shot: it starts where the previous one ended (used by "cont" shots)
                Shot pj = script.shots.get(shotIdx);
                SceneScript.pose(pj, pj.dur, wx, wy, wz, havePrev ? prevCam : null, havePrev ? prevLook : null, out);
                prevCam[0] = out[0]; prevCam[1] = out[1]; prevCam[2] = out[2]; prevLook[0] = out[3]; prevLook[1] = out[4]; prevLook[2] = out[5]; havePrev = true; shotIdx++;
            }
            Shot s = script.shots.get(i);
            SceneScript.pose(s, loc[0], wx, wy, wz, havePrev ? prevCam : null, havePrev ? prevLook : null, out);
            double cx = out[0], cy = out[1], cz = out[2], lx = out[3], ly = out[4], lz = out[5];
            float u = (float) (s.linear ? Mth.clamp(loc[0] / s.dur, 0, 1) : SceneScript.smooth(loc[0] / s.dur));
            double yaw = SceneScript.yawTo(lx - cx, lz - cz), pitch = SceneScript.pitchTo(lx - cx, ly - cy, lz - cz);
            boolean eng = false; double engFov = 1.0, engRoll = 0.0;
            if (script.cine && !s.toPlayer) {          // whale scenes: cinematic-engine camera; the hand-back keeps the classic blend
                try {
                    double[] ev = new double[7];
                    if (com.mzcheckpoint.client.direct.WhaleSceneEngine.sample(script, wx, wy, wz, t, mc.options.fov().get(), ev)) { cx = ev[0]; cy = ev[1]; cz = ev[2]; yaw = ev[3]; pitch = ev[4]; engFov = ev[5]; engRoll = ev[6]; eng = true; }
                } catch (Throwable ex) { System.err.println("[ZeroCheckpoint] camara de la Ballena con el motor, vuelve a la clasica: " + ex); script.cine = false; }
            }
            if (s.toPlayer) {                                                // hand-back: slide to the player's own view
                Vec3 eye = mc.player.getEyePosition(partial); float py = mc.player.getViewYRot(partial), pp = mc.player.getViewXRot(partial);
                double[] bl = new double[5]; SceneScript.blend(yaw, pitch, cx, cy, cz, eye.x, eye.y, eye.z, py, pp, u, bl);
                yaw = bl[0]; pitch = bl[1]; cx = bl[2]; cy = bl[3]; cz = bl[4];
            } else {
                // never inside blocks: close shots are pulled in front of the first block between the look point and the camera
                Vec3 look = new Vec3(lx, ly, lz), want = new Vec3(cx, cy, cz);
                {       // camera collision: march from the look point to the camera and stop before the first SOLID NON-LEAF block. Leaves are ignored: the old ClipContext treated the 150k leaves of the Great Tree as walls and
                        // collapsed every tree shot to 0.35 blocks from the look point inside the foliage (= sky / foliage only).
                    Vec3 dv = want.subtract(look); double len = dv.length();
                    boolean outOfSolid = false;                       // a look point inside a trunk/wall (tree shots) must not count: only blocks AFTER leaving the solid are obstacles
                    for (double d = 0.5; d <= len && len <= 60.0; d += 0.5) {          // long shots are far outside by construction: no pull-in (it dragged tree shots into the trunk)
                        Vec3 q = look.add(dv.scale(d / len)); var bp = net.minecraft.core.BlockPos.containing(q); var st = mc.level.getBlockState(bp);
                        if (st.isAir() || st.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) { outOfSolid = true; continue; }
                        if (st.getCollisionShape(mc.level, bp).isEmpty()) { outOfSolid = true; continue; }
                        if (!outOfSolid) continue;
                        double use = Math.max(0.35, d - 0.8); want = look.add(dv.scale(use / len)); cx = want.x; cy = want.y; cz = want.z; break;
                    }
                }
            }
            {       // never inside the whale's body: if the camera is within a hit-zone box, push it out radially from the whale position
                Vec3 cp = new Vec3(cx, cy, cz);
                for (var part : mc.level.getEntitiesOfClass(com.mzcheckpoint.leviathan.LeviathanPart.class, new net.minecraft.world.phys.AABB(cp, cp).inflate(24))) {
                    var bb = part.getBoundingBox().inflate(1.2);
                    if (bb.contains(cp)) {
                        Vec3 c0 = bb.getCenter(), out2 = cp.subtract(c0); if (out2.lengthSqr() < 1.0E-4) out2 = new Vec3(0, 1, 0);
                        out2 = out2.normalize(); double step = 0; Vec3 q = cp;
                        while (bb.contains(q) && step < 40) { step += 1.0; q = cp.add(out2.scale(step)); }
                        cx = q.x; cy = q.y; cz = q.z; cp = q;
                    }
                }
            }
            double k = Math.min(1.0, age / 10.0) * Math.min(1.0, Math.max(0.0, (total - t) / 10.0)), sh = eng ? 0.0 : s.shakeAt(u) * k;
            yaw += sh * Math.sin(t * 1.9) * 0.9; pitch += sh * Math.sin(t * 2.7 + 1.0) * 0.6;
            yaw += sh * (Math.sin(t * 6.3) * 0.35 + Math.sin(t * 11.1 + 2.0) * 0.2); pitch += sh * Math.sin(t * 8.7 + 0.5) * 0.3;       // rumble: fast tremor on top of the slow sway
            if (!eng) { yaw += k * 0.12 * Math.sin(t * 0.41); pitch += k * 0.08 * Math.sin(t * 0.33 + 1.3); }                                           // handheld drift: the camera is never perfectly still
            fovMul = eng ? (float) engFov : (float) SceneScript.lerp(s.fov0, s.fov1, u);
            rollDeg = eng ? (float) engRoll : (float) (SceneScript.lerp(s.roll0, s.roll1, u) + sh * 3.0 * Math.sin(t * 1.1) * k);                       // sway: the horizon rocks with the tremor
            o[0] = yaw; o[1] = Mth.clamp(pitch, -90.0, 90.0); o[2] = cx; o[3] = cy; o[4] = cz;
            return true;
        } catch (Throwable ex) { end(); return false; }
    }

    /** Bars, vignette, black fade, caption. */
    public static void render(Minecraft mc, net.minecraft.client.gui.render.state.GuiRenderState state) {
        if (script == null || age < 0) return;
        try {
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            var g = new net.minecraft.client.gui.GuiGraphics(mc, state, 0, 0);
            double t = age, k = Mth.clamp(Math.min(t / 12.0, (total - t) / 12.0), 0.0, 1.0); k = k * k * (3 - 2 * k);
            int bar = (int) (h * (script.cine ? 0.11f : 0.085f) * k);
            if (bar > 0) { g.fill(0, 0, w, bar, 0xFF000000); g.fill(0, h - bar, w, h, 0xFF000000); }
            SceneOverlay.vignette(g, w, h, (float) (0.45 * k));
            double[] loc = new double[1]; int i = locate(t, loc); Shot s = script.shots.get(i);
            double u = s.linear ? Mth.clamp(loc[0] / s.dur, 0, 1) : SceneScript.smooth(loc[0] / s.dur);
            float fade = (float) SceneScript.lerp(s.fade0, s.fade1, u);
            if (fade > 0.01f) g.fill(0, 0, w, h, ((int) (Mth.clamp(fade, 0f, 1f) * 255f) << 24));
            float fl = (float) SceneScript.lerp(s.flash0, s.flash1, u);
            if (fl > 0.01f) g.fill(0, 0, w, h, ((int) (Mth.clamp(fl, 0f, 1f) * 255f) << 24) | 0xE8EEFF);                  // white-blue flash
            if (!script.title.isEmpty() && t >= script.titleAt && t <= script.titleAt + script.titleLen) {
                double a = Math.min(1.0, Math.min((t - script.titleAt) / 18.0, (script.titleAt + script.titleLen - t) / 18.0));
                int alpha = (int) (Mth.clamp(a, 0.0, 1.0) * 255);
                if (alpha > 8) {
                    var f = mc.font; var ps = g.pose();
                    ps.pushMatrix(); ps.translate(w / 2f, h * 0.42f); ps.scale(4f, 4f);
                    g.drawString(f, script.title, -f.width(script.title) / 2, -4, (alpha << 24) | 0xF2F2F2, false);
                    ps.popMatrix();
                    if (!script.sub.isEmpty()) g.drawString(f, script.sub, (w - f.width(script.sub)) / 2, (int) (h * 0.42f) + 22, (alpha << 24) | 0xB8C4CC, false);
                }
            }
        } catch (Throwable ignored) { }
    }
}
