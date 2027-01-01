package com.mzcheckpoint.client.rpg;

import com.mojang.blaze3d.platform.InputConstants;
import com.mzcheckpoint.client.cinematic.GardenExitClient;
import com.mzcheckpoint.client.cinematic.GardenIntroClient;
import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import com.mzcheckpoint.client.cinematic.SceneClient;
import com.mzcheckpoint.client.cinematic.WhaleIntroClient;
import com.mzcheckpoint.client.direct.DirectorClient;
import com.mzcheckpoint.client.video.GardenVideoClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Cámara de aventura: tercera persona sobre el hombro. La vista (giro) sigue siendo la del jugador; solo cambia desde
 * dónde se mira, así que golpes y usos salen igual que siempre, de sus ojos. Como eso no coincide con el centro de la
 * pantalla, se dibuja una mira donde realmente apunta. F5 sigue sirviendo. SIN COMPILAR NI PROBAR.
 */
public final class ZeroCamera {
    private static final double BACK = 3.6, SHOULDER = 0.75, LIFT = 0.15, REACH = 24.0, SKIN = 0.12;

    private static KeyMapping shoulderKey;
    private static double side = 1, sideNow = 1, eyeHeight = -1, ratio = 1;
    private static long lastNanos;
    private static boolean chosen;
    private static CameraType beforeRevive;
    /** Dónde quedó la cámara en este cuadro; nulo si no la puso esta clase. */
    private static Vec3 position;

    private ZeroCamera() {}

    static void register() {
        shoulderKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mzcheckpoint.shoulder",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(ZeroCamera::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> c.execute(() -> {
            if (chosen) c.options.setCameraType(CameraType.FIRST_PERSON);
            chosen = false;
            beforeRevive = null;
            position = null;
            eyeHeight = -1;
        }));
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
            Identifier.fromNamespaceAndPath("mzcheckpoint", "aim"), ZeroCamera::reticle);
    }

    /** Hay una escena que maneja la cámara por su cuenta. */
    private static boolean busy() {
        return DirectorClient.hudHidden() || ReviveCinematic.isActive() || SceneClient.active() || WhaleIntroClient.active()
            || GardenIntroClient.isActive() || GardenExitClient.isActive() || GardenVideoClient.filming();
    }

    private static void tick(Minecraft mc) {
        while (shoulderKey.consumeClick()) if (mc.screen == null) side = -side;
        if (mc.player == null) return;
        // Return by Death está pensada en primera persona: se cambia mientras dura y después se devuelve
        if (ReviveCinematic.isActive()) {
            if (beforeRevive == null && mc.options.getCameraType() != CameraType.FIRST_PERSON) {
                beforeRevive = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            return;
        }
        if (beforeRevive != null) {
            mc.options.setCameraType(beforeRevive);
            beforeRevive = null;
        }
        // una vez por mundo; si el jugador vuelve a primera persona con F5, se respeta
        if (!chosen && RpgClient.active() && !busy()) {
            chosen = true;
            if (mc.options.getCameraType() == CameraType.FIRST_PERSON) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    private static boolean applies(Minecraft mc, Entity entity) {
        return RpgClient.active() && entity == mc.player && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK
            && !mc.player.isPassenger() && !mc.player.isSleeping() && !mc.player.isDeadOrDying() && !busy();
    }

    /** La llama {@code ZeroCameraMixin} al armar la cámara. Nulo: se queda la de Minecraft (montado, escenas, F5). */
    public static Vec3 place(Level level, Entity entity, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        position = null;
        if (!applies(mc, entity)) {
            eyeHeight = -1;
            return null;
        }
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastNanos) / 1e9);
        lastNanos = now;
        Vec3 eye = entity.getEyePosition(partialTick);
        double height = eye.y - entity.getPosition(partialTick).y;
        // al agacharse los ojos saltan de golpe: la cámara baja de a poco
        if (eyeHeight < 0) {
            eyeHeight = height;
            ratio = 1;
        } else eyeHeight += (height - eyeHeight) * Math.min(1.0, dt * 12);
        eye = new Vec3(eye.x, eye.y - height + eyeHeight, eye.z);
        sideNow += (side - sideNow) * Math.min(1.0, dt * 10);

        double yaw = Math.toRadians(entity.getViewYRot(partialTick)), pitch = Math.toRadians(entity.getViewXRot(partialTick));
        Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        Vec3 offset = forward.scale(-BACK).add(right.scale(SHOULDER * sideNow)).add(up.scale(LIFT));

        // ocho rayos alrededor, como la cámara de Minecraft, para que no atraviese paredes
        double free = 1;
        double full = offset.length();
        for (int i = 0; i < 8; i++) {
            Vec3 from = eye.add(((i & 1) * 2 - 1) * SKIN, (((i >> 1) & 1) * 2 - 1) * SKIN, (((i >> 2) & 1) * 2 - 1) * SKIN);
            HitResult hit = level.clip(new ClipContext(from, from.add(offset), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
            if (hit.getType() != HitResult.Type.MISS) free = Math.min(free, hit.getLocation().distanceTo(from) / full);
        }
        // se acerca en el acto y se aleja suave
        ratio = free < ratio ? free : ratio + (free - ratio) * Math.min(1.0, dt * 6);
        position = eye.add(offset.scale(ratio));
        return position;
    }

    /** Desde dónde se ve el mundo, para proyectar marcas en pantalla: la cámara propia o, si no, los ojos. */
    public static Vec3 viewPos(Vec3 eye) {
        return position != null ? position : eye;
    }

    private static void reticle(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (position == null || mc.player == null || mc.level == null || mc.screen != null || mc.options.hideGui
            || !applies(mc, mc.player)) return;
        float pt = delta.getGameTimeDeltaPartialTick(true);
        Vec3 eye = mc.player.getEyePosition(pt);
        Entity target = mc.crosshairPickEntity;
        double distance;
        if (target != null) distance = eye.distanceTo(target.getBoundingBox().getCenter());
        else {
            HitResult hit = mc.level.clip(new ClipContext(eye, eye.add(mc.player.getViewVector(pt).scale(REACH)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
            distance = hit.getType() == HitResult.Type.MISS ? REACH : hit.getLocation().distanceTo(eye);
        }
        int w = g.guiWidth(), h = g.guiHeight();
        double scale = (h / 2.0) / Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        double depth = distance + BACK * ratio;
        int x = (int) Math.round(w / 2.0 - SHOULDER * sideNow * ratio / depth * scale);
        int y = (int) Math.round(h / 2.0 + LIFT * ratio / depth * scale);
        int color = target != null ? ZeroUi.GOLD : ZeroUi.TEXT;
        g.fill(x - 1, y - 1, x + 1, y + 1, color);
        g.fill(x - 5, y - 1, x - 3, y + 1, color);
        g.fill(x + 3, y - 1, x + 5, y + 1, color);
        g.fill(x - 1, y - 5, x + 1, y - 3, color);
        g.fill(x - 1, y + 3, x + 1, y + 5, color);
    }
}
