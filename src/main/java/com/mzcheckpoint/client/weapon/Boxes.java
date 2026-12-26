package com.mzcheckpoint.client.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/** Straight boxes between two points, for whip links, chain links and the morningstar head. */
public final class Boxes {
    private Boxes() {}

    /**
     * Box from {@code a} to {@code b} (camera relative) with half widths {@code w} (sideways) and {@code h} (the other way).
     * {@code u} picks the left (0) or right (0.5) half of the texture.
     */
    public static void draw(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, float w, float h, int light, float u) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1e-6) return;
        dir = dir.normalize();
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        Vec3 s = side.scale(w), t = up.scale(h);
        Vec3[] c = {s.add(t), t.subtract(s), s.add(t).scale(-1), s.subtract(t)};
        for (int f = 0; f < 4; f++) {
            Vec3 c0 = c[f], c1 = c[(f + 1) % 4], n = c0.add(c1).normalize();
            face(out, pose, a.add(c0), a.add(c1), b.add(c1), b.add(c0), u, light, n);
        }
        face(out, pose, a.add(c[3]), a.add(c[2]), a.add(c[1]), a.add(c[0]), u, light, dir.scale(-1));
        face(out, pose, b.add(c[0]), b.add(c[1]), b.add(c[2]), b.add(c[3]), u, light, dir);
    }

    private static void face(VertexConsumer out, PoseStack.Pose pose, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float u, int light, Vec3 n) {
        vertex(out, pose, p0, u, 0, light, n);
        vertex(out, pose, p1, u + 0.5F, 0, light, n);
        vertex(out, pose, p2, u + 0.5F, 1, light, n);
        vertex(out, pose, p3, u, 1, light, n);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, float u, float v, int light, Vec3 n) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }
}
