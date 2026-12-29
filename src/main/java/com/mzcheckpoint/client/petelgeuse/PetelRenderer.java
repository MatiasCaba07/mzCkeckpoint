package com.mzcheckpoint.client.petelgeuse;

import com.mzcheckpoint.petelgeuse.Petelgeuse;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.util.Mth;
import java.util.WeakHashMap;
import java.util.Map;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;

/** Un solo jefe, dos modelos independientes (humano y aracnido). Para el modelo definitivo basta cambiar los archivos. */
public final class PetelRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<Petelgeuse, R> {
    public PetelRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 0.6f;
    }

    /** La forma aracnida es mucho mas ancha que su caja de golpe: no se recorta por ella. */
    @Override
    public boolean shouldRender(Petelgeuse boss, Frustum frustum, double x, double y, double z) {
        return boss.distanceToSqr(x, y, z) < 128 * 128;
    }

    private static final DataTicket<float[]> LEGS = DataTicket.create("mzcheckpoint_petel_legs", float[].class);
    private static final String[] LEG = {"leg_fr", "leg_fl", "leg_br", "leg_bl", "leg_mr", "leg_ml"};
    /** Direccion de cada pata respecto del cuerpo: {adelante, derecha} y signo de "levantar" (como en gen.py). */
    private static final double[][] LEG_DIR = {{.67, .74, 1}, {.67, -.74, -1}, {-.67, .74, 1}, {-.67, -.74, -1}, {0, 1, 1}, {0, -1, -1}};
    private final Map<Petelgeuse, float[]> legs = new WeakHashMap<>();

    /** Medidas del modelo aracnido en bloques (gen.py): femur, tibia, alcance del pie, desnivel cadera-suelo y angulos de reposo. */
    private static final double THIGH = 3.0, SHIN = 4.375, REACH = 2.46, DROP = -1.97, HIP = 0.75;
    private static final double REST_UP = Math.toRadians(52), REST_LOW = Math.toRadians(-134);

    /**
     * Cinematica inversa de dos huesos: con rayos contra los bloques se busca el suelo bajo cada pie y la pared de ese lado, y de ahi
     * salen los giros de femur y tibia. Se suaviza entre cuadros. Solo afecta al dibujo: los golpes siguen siendo del servidor.
     */
    private float[] probe(Petelgeuse boss, float partialTick) {
        float[] now = legs.computeIfAbsent(boss, b -> new float[12]);
        boolean free = boss.state() == Petelgeuse.FIGHT && !boss.clinging() && boss.onGround();
        double yaw = Math.toRadians(boss.yBodyRot);
        Vec3 base = boss.getPosition(partialTick);
        for (int i = 0; i < LEG.length; i++) {
            float up = 0, low = 0;
            if (free) {
                Vec3 dir = new Vec3(-Math.sin(yaw) * LEG_DIR[i][0] - Math.cos(yaw) * LEG_DIR[i][1], 0, Math.cos(yaw) * LEG_DIR[i][0] - Math.sin(yaw) * LEG_DIR[i][1]).normalize();
                Vec3 from = base.add(0, 1.6, 0);
                HitResult wall = ray(boss, from, from.add(dir.scale(5.2)));
                double free5 = wall.getType() == HitResult.Type.MISS ? 99 : wall.getLocation().distanceTo(from);
                double r = Mth.clamp(free5 - HIP - 1.0, 0.3, REACH);              // la mano mide ~1 bloque hacia cada lado
                Vec3 foot = base.add(dir.scale(HIP + r));
                HitResult floor = ray(boss, foot.add(0, 2.5, 0), foot.add(0, -3, 0));
                double h = floor.getType() == HitResult.Type.MISS ? -1.5 : floor.getLocation().y - base.y;
                float[] ik = solve(r, Mth.clamp(h, -1.5, 2), Math.max(0.2, free5 - HIP - 0.3));
                up = ik[0];
                low = ik[1];
            }
            now[i * 2] += (up - now[i * 2]) * 0.15f;
            now[i * 2 + 1] += (low - now[i * 2 + 1]) * 0.15f;
        }
        return now.clone();
    }

    /** Giros {femur, tibia} respecto del reposo para apoyar el pie a r bloques y altura h, sin que la rodilla pase de kneeMax. */
    private static float[] solve(double r, double h, double kneeMax) {
        double dy = DROP + h, d = Mth.clamp(Math.hypot(r, dy), SHIN - THIGH + 0.01, SHIN + THIGH - 0.01);
        double up = Math.atan2(dy, r) + Math.acos(Mth.clamp((THIGH * THIGH + d * d - SHIN * SHIN) / (2 * THIGH * d), -1.0, 1.0));
        boolean folded = THIGH * Math.cos(up) > kneeMax;                        // la rodilla tocaria la pared: femur mas vertical
        if (folded) up = Math.acos(Mth.clamp(kneeMax / THIGH, 0.0, 1.0));
        double kx = THIGH * Math.cos(up), ky = THIGH * Math.sin(up), low;
        if (folded) {
            double q = Mth.clamp((ky - dy) / SHIN, -1.0, 1.0);
            low = r < kx ? -Math.PI + Math.asin(q) : -Math.asin(q);
        } else low = Math.atan2(dy - ky, r - kx);
        double bend = (low - up - REST_LOW) % (2 * Math.PI);
        if (bend > Math.PI) bend -= 2 * Math.PI;
        if (bend < -Math.PI) bend += 2 * Math.PI;
        return new float[] {(float) (up - REST_UP), (float) bend};
    }

    private static HitResult ray(Petelgeuse boss, Vec3 a, Vec3 b) {
        return boss.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
    }

    @Override
    public void addRenderData(Petelgeuse boss, Void related, R state, float partialTick) {
        super.addRenderData(boss, related, state, partialTick);
        if (boss.isSpider()) state.addGeckolibData(LEGS, probe(boss, partialTick));
    }

    /** La cabeza sigue la mirada (tambien fuera de los ataques) y las patas se acomodan al terreno. */
    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> info, BoneSnapshots bones) {
        R state = info.renderState();
        float turn = Mth.clamp(state.yRot, -65f, 65f) * Mth.DEG_TO_RAD, nod = Mth.clamp(state.xRot, -35f, 35f) * Mth.DEG_TO_RAD;
        bones.ifPresent("head", b -> {
            b.setRotY(b.getRotY() - turn * 0.8f);
            b.setRotX(b.getRotX() - nod * 0.6f);
        });
        float[] adjust = state.getGeckolibData(LEGS);
        if (!Model.spider(state) || adjust == null) return;
        for (int i = 0; i < LEG.length; i++) {
            float sign = (float) LEG_DIR[i][2];
            float up = adjust[i * 2] * sign, low = adjust[i * 2 + 1] * sign;
            bones.ifPresent(LEG[i] + "_up", b -> b.setRotZ(b.getRotZ() + up));
            bones.ifPresent(LEG[i] + "_low", b -> b.setRotZ(b.getRotZ() + low));
            bones.ifPresent(LEG[i] + "_tip", b -> b.setRotZ(b.getRotZ() - up - low));         // la mano queda plana
        }
    }

    /**
     * La forma aracnida usa las mismas manos como patas: el cubo invertido del contorno necesita descarte de caras
     * traseras, si no envuelve cada pata en violeta. El modelo humano sigue igual (capas de piel con transparencia).
     */
    @Override
    public RenderType getRenderType(R state, Identifier texture) {
        return Model.spider(state) ? RenderTypes.entitySolid(texture) : super.getRenderType(state, texture);
    }

    private static final class Model extends GeoModel<Petelgeuse> {
        private static final DataTicket<Boolean> SPIDER = DataTicket.create("mzcheckpoint_petel_spider", Boolean.class);

        private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }
        private static String name(boolean spider) { return spider ? "petelgeuse_spider" : "petelgeuse"; }
        private static boolean spider(GeoRenderState s) { return Boolean.TRUE.equals(s.getGeckolibData(SPIDER)); }

        @Override public void addAdditionalStateData(Petelgeuse boss, Object related, GeoRenderState state) { state.addGeckolibData(SPIDER, boss.isSpider()); }
        @Override public Identifier getModelResource(GeoRenderState state) { return id("entity/" + name(spider(state))); }
        @Override public Identifier getTextureResource(GeoRenderState state) { return id("textures/entity/" + name(spider(state)) + ".png"); }
        @Override public Identifier getAnimationResource(Petelgeuse boss) { return id("entity/" + name(boss.isSpider())); }
    }
}
