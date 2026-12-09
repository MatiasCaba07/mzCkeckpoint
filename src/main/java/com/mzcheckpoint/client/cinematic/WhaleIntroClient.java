package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.leviathan.IntroCamPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Client side of the whale appearance shot: the view turns smoothly towards the point where the whale appears (ease in 15 ticks, hold, ease out 15),
 * with a slight tremble. Only the camera rotation is overridden (CameraCinematicMixin); movement, inputs and the player model are untouched.
 * Ends on its own, on disconnect, or when there is no level/player. UNVERIFIED: ClientTickEvents.END_CLIENT_TICK, Player#getViewYRot/getViewXRot.
 */
public final class WhaleIntroClient implements ClientModInitializer {
    private static int age = -1, total;
    private static double tx, ty, tz;
    private static float baseYaw, basePitch;
    private static int mode;                                   // 0 = follow the single whale (stage 3), 1 = show every whale in turn (stage 5)
    private static float camYaw, camPitch;
    private static final java.util.List<net.minecraft.world.entity.Entity> targets = new java.util.ArrayList<>();
    private static net.minecraft.world.entity.Entity whale;   // real whale (found every 5 ticks, cached): the camera follows its true position

    public static boolean active() { return age >= 0; }

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(IntroCamPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> { total = p.ticks(); tx = p.x(); ty = p.y(); tz = p.z(); mode = p.mode(); targets.clear(); whale = null; age = 0; var pl = ctx.client().player; if (pl != null) { baseYaw = pl.getYRot(); basePitch = pl.getXRot(); camYaw = baseYaw; camPitch = basePitch; } }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> age = -1);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (age < 0) return; if (mc.level == null || mc.player == null || ++age > total) { age = -1; whale = null; targets.clear(); return; }
            if (mode == 1 && age % 5 == 0) { try { targets.clear(); targets.addAll(mc.level.getEntitiesOfClass(com.mzcheckpoint.leviathan.LeviathanEntity.class, mc.player.getBoundingBox().inflate(220))); targets.sort(java.util.Comparator.comparingDouble(e -> e.getY())); } catch (Throwable ignored) { targets.clear(); } }
            if (age % 5 == 0 && (whale == null || whale.isRemoved())) { try { var l = mc.level.getEntitiesOfClass(com.mzcheckpoint.leviathan.LeviathanEntity.class, mc.player.getBoundingBox().inflate(160)); whale = l.isEmpty() ? null : l.get(0); } catch (Throwable ignored) { whale = null; } } });
    }

    /** Cinematic bars (same 8.5% as the other scenes) + vignette, eased in/out with the shot. */
    public static void render(Minecraft mc, net.minecraft.client.gui.render.state.GuiRenderState state) {
        if (age < 0) return;
        try {
            double t = age, k = Mth.clamp(Math.min(t / 15.0, (total - t) / 15.0), 0.0, 1.0);
            k = k * k * (3 - 2 * k);
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            var g = new net.minecraft.client.gui.GuiGraphics(mc, state, 0, 0);
            int bar = (int) (h * 0.085f * k);
            if (bar > 0) { g.fill(0, 0, w, bar, 0xFF000000); g.fill(0, h - bar, w, h, 0xFF000000); }
            SceneOverlay.vignette(g, w, h, (float) (0.5 * k));
        } catch (Throwable ignored) { }
    }

    /** Fills {yaw, pitch} and the camera position (x,y,z at out[2..4]); false = leave the camera alone. View is locked to where the player looked, then pans to the whale and pushes in. */
    public static boolean pose(Minecraft mc, float partial, double[] out) {
        if (age < 0 || mc.player == null) return false;
        double t = age + partial, u = Mth.clamp(t / total, 0.0, 1.0);
        double fadeOut = Mth.clamp((total - t) / 12.0, 0.0, 1.0);
        double pan = ease(Mth.clamp((u - 0.2) / 0.45, 0.0, 1.0)), push = -ease(Mth.clamp((u - 0.6) / 0.3, 0.0, 1.0)) * fadeOut;   // slow turn to the sky, then pull back
        if (mode == 1 && !targets.isEmpty()) {                          // stage 5: low clone -> next whale -> the original high above; smooth pan between them
            var e = targets.get(Math.min(targets.size() - 1, (int) (u * targets.size())));
            if (!e.isRemoved()) { var wp = e.getPosition(partial); tx = wp.x; ty = wp.y; tz = wp.z; }
            push = -0.35 * fadeOut;
        } else if (whale != null && !whale.isRemoved()) { var wp = whale.getPosition(partial); tx = wp.x; ty = wp.y; tz = wp.z; }
        var eye = mc.player.getEyePosition(partial);
        double dx = tx - eye.x, dy = ty - eye.y, dz = tz - eye.z;
        float wantYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float wantPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        float yaw, pitch;
        if (mode == 1) {                                                // eased follow of the current target (no jump when it changes)
            float k = (float) (0.06 * Mth.clamp(u / 0.1, 0.0, 1.0));
            camYaw += Mth.wrapDegrees(wantYaw - camYaw) * k; camPitch += (wantPitch - camPitch) * k;
            yaw = camYaw; pitch = camPitch;
        } else {
            yaw = baseYaw + Mth.wrapDegrees(wantYaw - baseYaw) * (float) pan;
            pitch = basePitch + (wantPitch - basePitch) * (float) pan;
        }
        if (fadeOut < 1.0) { float py = mc.player.getViewYRot(partial), pp = mc.player.getViewXRot(partial); float f = (float) fadeOut; yaw = py + Mth.wrapDegrees(yaw - py) * f; pitch = pp + (pitch - pp) * f; }
        float sh = (float) (0.25 * Math.min(1.0, u * 4) * fadeOut * Math.sin(t * 1.3));
        out[0] = yaw + sh; out[1] = Mth.clamp(pitch + sh * 0.6F, -90F, 90F);
        // dolly: pulls back up to 9 blocks along the view direction (kept out of blocks)
        double cy = Math.cos(Math.toRadians(-out[1])), vx = -Math.sin(Math.toRadians(out[0])) * cy, vy = Math.sin(Math.toRadians(-out[1])), vz = Math.cos(Math.toRadians(out[0])) * cy;
        var want = new net.minecraft.world.phys.Vec3(eye.x + vx * 9.0 * push, eye.y + vy * 9.0 * push, eye.z + vz * 9.0 * push);
        try {
            var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(eye, want, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) want = eye.add(want.subtract(eye).scale(0.8 * Math.max(0, hit.getLocation().subtract(eye).length() / Math.max(1.0E-4, want.subtract(eye).length()))));
        } catch (Throwable ignored) { }
        out[2] = want.x; out[3] = want.y; out[4] = want.z;
        return true;
    }

    private static double ease(double x) { return x * x * (3 - 2 * x); }
}
