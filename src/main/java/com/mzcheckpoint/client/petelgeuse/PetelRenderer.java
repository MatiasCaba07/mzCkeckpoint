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
    /** Brazos delanteros: largo de cada tramo, angulos de reposo (desde la vertical, hacia delante), altura del hombro y de los dedos. */
    private static final double ARM = 1.5, REST_ARM = Math.toRadians(20), REST_FORE = Math.toRadians(75), SHOULDER = 3.625, FINGERS = 1.36;
    /** Cada cadera respecto del centro del cuerpo, hacia delante, y altura del eje sobre el que se inclina el cuerpo. */
    private static final double[] HIP_FRONT = {0.5, 0.5, -0.75, -0.75, -0.125, -0.125};
    private static final double PIVOT = 2.5;
    private static final String[] SIDE = {"right", "left"};
    /** Datos suavizados: por pata {alcance, suelo, tope de rodilla}, por brazo {suelo, pared}, peso del ajuste y hora del ultimo cuadro. */
    private static final int ARMS_AT = 18, ON = 22, TIME = 23;

    /**
     * Con rayos contra los bloques busca el suelo bajo cada pie y cada mano delantera, y la pared de ese lado. El suavizado usa el
     * tiempo de juego, no los cuadros. Los angulos se calculan despues, cuando ya se conoce la animacion. Solo afecta al dibujo.
     */
    private float[] probe(Petelgeuse boss, float partialTick) {
        float[] now = legs.computeIfAbsent(boss, b -> {
            float[] fresh = new float[24];
            fresh[TIME] = Float.NEGATIVE_INFINITY;
            return fresh;
        });
        float time = boss.tickCount + partialTick, dt = time - now[TIME];
        boolean snap = !(dt >= 0 && dt < 20);                                   // primer cuadro o salto de tiempo
        float k = snap ? 1f : 1f - (float) Math.exp(-dt / 2f);
        now[TIME] = time;
        boolean free = boss.state() == Petelgeuse.FIGHT && !boss.clinging() && boss.onGround();
        now[ON] += ((free ? 1f : 0f) - now[ON]) * k;
        if (!free) return now.clone();                                          // se desvanece con las ultimas medidas

        double yaw = Math.toRadians(boss.yBodyRot);
        Vec3 base = boss.getPosition(partialTick);
        Vec3 front = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        for (int i = 0; i < LEG.length; i++) {
            Vec3 dir = front.scale(LEG_DIR[i][0]).add(right.scale(LEG_DIR[i][1])).normalize();
            double wall = distance(boss, base.add(0, 1.6, 0), dir, 5.2);
            double r = Mth.clamp(wall - HIP - 1.0, 0.3, REACH);                  // la mano mide ~1 bloque hacia cada lado
            smooth(now, i * 3, r, k);
            smooth(now, i * 3 + 1, floor(boss, base, base.add(dir.scale(HIP + r))), k);
            smooth(now, i * 3 + 2, Mth.clamp(wall - HIP - 0.3, 0.2, 9.0), k);
        }
        for (int i = 0; i < SIDE.length; i++) {
            Vec3 lateral = right.scale(i == 0 ? 1.8 : -1.8);
            double wall = distance(boss, base.add(0, 1.5, 0).add(lateral), front, 4.5);
            smooth(now, ARMS_AT + i * 2, floor(boss, base, base.add(lateral).add(front.scale(Math.max(0.3, Math.min(2.85, wall - 0.7))))), k);
            smooth(now, ARMS_AT + i * 2 + 1, Math.min(wall, 9.0), k);
        }
        return now.clone();
    }

    private static void smooth(float[] a, int i, double target, float k) { a[i] += ((float) target - a[i]) * k; }

    private static double distance(Petelgeuse boss, Vec3 from, Vec3 dir, double max) {
        HitResult hit = ray(boss, from, from.add(dir.scale(max)));
        return hit.getType() == HitResult.Type.MISS ? 99 : hit.getLocation().distanceTo(from);
    }

    /** Altura del suelo en ese punto respecto de los pies del jefe. */
    private static double floor(Petelgeuse boss, Vec3 base, Vec3 at) {
        HitResult hit = ray(boss, at.add(0, 2.5, 0), at.add(0, -3, 0));
        return hit.getType() == HitResult.Type.MISS ? -1.5 : Mth.clamp(hit.getLocation().y - base.y, -1.5, 2.0);
    }

    /** Giros {femur, tibia} respecto del reposo para apoyar el pie a r bloques y dy de la cadera, sin que la rodilla pase de kneeMax. */
    private static float[] solve(double r, double dy, double kneeMax) {
        double d = Mth.clamp(Math.hypot(r, dy), SHIN - THIGH + 0.01, SHIN + THIGH - 0.01);
        double up = Math.atan2(dy, r) + Math.acos(Mth.clamp((THIGH * THIGH + d * d - SHIN * SHIN) / (2 * THIGH * d), -1.0, 1.0));
        boolean folded = THIGH * Math.cos(up) > kneeMax;                        // la rodilla tocaria la pared: femur mas vertical
        if (folded) up = Math.acos(Mth.clamp(kneeMax / THIGH, 0.0, 1.0));
        double kx = THIGH * Math.cos(up), ky = THIGH * Math.sin(up), low;
        if (folded) {
            double q = Mth.clamp((ky - dy) / SHIN, -1.0, 1.0);
            low = r < kx ? -Math.PI + Math.asin(q) : -Math.asin(q);
        } else low = Math.atan2(dy - ky, r - kx);
        return new float[] {(float) (up - REST_UP), (float) wrap(low - up - REST_LOW)};
    }

    private static double wrap(double a) { return Math.atan2(Math.sin(a), Math.cos(a)); }

    /** Cuanto sube o baja un punto (altura sobre el eje, distancia hacia delante) al inclinarse el cuerpo. */
    private static double tilt(double above, double ahead, double pitch) {
        return above * (Math.cos(pitch) - 1) + ahead * Math.sin(pitch);
    }

    /**
     * Cada pata: apoyada, el pie se clava en el suelo aunque la animacion baje o suba el cuerpo; levantada por un ataque, manda la
     * animacion. La mezcla entre ambos casos es continua.
     */
    private static void plant(BoneSnapshots bones, float[] data, double bodyY, double pitch) {
        for (int i = 0; i < LEG.length; i++) {
            float sign = (float) LEG_DIR[i][2];
            String up = LEG[i] + "_up", low = LEG[i] + "_low", tip = LEG[i] + "_tip";
            float du = rotZ(bones, up) * sign, dl = rotZ(bones, low) * sign, dt = rotZ(bones, tip) * sign;
            double u = REST_UP + du, l = u + REST_LOW + dl;
            double lifted = THIGH * Math.sin(u) + SHIN * Math.sin(l) - DROP;      // cuanto levanta el pie la propia animacion
            double moved = bodyY + tilt(DROP, HIP_FRONT[i] + data[i * 3] * LEG_DIR[i][0], pitch);
            float raised = (float) Mth.clamp((lifted + Math.min(0, moved)) / 0.5, 0.0, 1.0);
            float[] ik = solve(data[i * 3], DROP + data[i * 3 + 1] - moved, data[i * 3 + 2]);
            float newUp = Mth.lerp(data[ON], du, Mth.lerp(raised, ik[0], du));
            float newLow = Mth.lerp(data[ON], dl, Mth.lerp(raised, ik[1], dl));
            float newTip = Mth.lerp(data[ON] * (1f - raised), dt, -(newUp + newLow));    // la mano queda plana
            bones.ifPresent(up, b -> b.setRotZ(newUp * sign));
            bones.ifPresent(low, b -> b.setRotZ(newLow * sign));
            bones.ifPresent(tip, b -> b.setRotZ(newTip * sign));
        }
    }

    /** Brazos delanteros: suben si el suelo esta mas alto que los dedos y se recogen ante una pared. Sin obstaculo no cambian nada. */
    private static void reachArms(BoneSnapshots bones, float[] data, double bodyY, double pitch) {
        for (int i = 0; i < SIDE.length; i++) {
            String arm = SIDE[i] + "_arm", fore = SIDE[i] + "_forearm", hand = SIDE[i] + "_hand";
            float[] pose = new float[3];
            bones.ifPresent(arm, b -> { pose[0] = b.getRotX(); pose[2] = b.getRotZ(); });
            bones.ifPresent(fore, b -> pose[1] = b.getRotX());
            double a1 = REST_ARM + pose[0], a2 = REST_FORE + pose[0] + pose[1];
            double f = ARM * (Math.sin(a1) + Math.sin(a2)), y = -ARM * (Math.cos(a1) + Math.cos(a2));
            double lift = Mth.clamp(data[ARMS_AT + i * 2] + 0.05 - (SHOULDER + y + bodyY + tilt(SHOULDER + y - PIVOT, 1.1 + f, pitch) - FINGERS), 0.0, 1.6);
            double pull = Mth.clamp(f - (data[ARMS_AT + i * 2 + 1] - 1.67), 0.0, 1.5);
            // con el brazo abierto hacia un lado (ataques) este calculo plano no vale: se desvanece
            double weight = data[ON] * Mth.clamp(2.0 - 2.0 * Math.abs(pose[2]), 0.0, 1.0);
            if (weight <= 0 || lift <= 0 && pull <= 0) continue;
            double[] from = elbow(f, y), to = elbow(f - pull, y + lift);
            float d1 = (float) (wrap(to[0] - from[0]) * weight), d2 = (float) (wrap(to[1] - from[1]) * weight);
            bones.ifPresent(arm, b -> b.setRotX(b.getRotX() + d1));
            bones.ifPresent(fore, b -> b.setRotX(b.getRotX() + d2 - d1));
            bones.ifPresent(hand, b -> b.setRotX(b.getRotX() - d2));              // la mano conserva su orientacion
        }
    }

    /** Angulos {brazo, antebrazo} desde la vertical para llevar la muneca a f delante e y de altura del hombro. */
    private static double[] elbow(double f, double y) {
        double d = Mth.clamp(Math.hypot(f, y), 0.05, 2 * ARM - 0.01), aim = Math.atan2(f, -y), open = Math.acos(d / (2 * ARM));
        return new double[] {aim - open, aim + open};
    }

    private static float rotZ(BoneSnapshots bones, String name) {
        float[] out = new float[1];
        bones.ifPresent(name, b -> out[0] = b.getRotZ());
        return out[0];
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
        float[] data = state.getGeckolibData(LEGS);
        if (!Model.spider(state) || data == null || data[ON] <= 0.001f) return;
        float[] body = new float[2];                                          // {desplazamiento vertical, inclinacion}
        bones.ifPresent("body", b -> { body[0] = b.getTranslateY() / 16f; body[1] = b.getRotX(); });
        plant(bones, data, body[0], body[1]);
        reachArms(bones, data, body[0], body[1]);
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
        private static final DataTicket<Boolean> POSSESSED = DataTicket.create("mzcheckpoint_petel_possessed", Boolean.class);

        private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }
        private static String name(boolean spider) { return spider ? "petelgeuse_spider" : "petelgeuse"; }
        private static boolean spider(GeoRenderState s) { return Boolean.TRUE.equals(s.getGeckolibData(SPIDER)); }

        @Override public void addAdditionalStateData(Petelgeuse boss, Object related, GeoRenderState state) {
            state.addGeckolibData(SPIDER, boss.isSpider());
            state.addGeckolibData(POSSESSED, boss.phase() == 2);
        }
        @Override public Identifier getModelResource(GeoRenderState state) { return id("entity/" + name(spider(state))); }
        @Override public Identifier getTextureResource(GeoRenderState state) { 
            // cada fase con su piel: humana, poseida y (en el atlas de la arana) desquiciada
            boolean possessed = !spider(state) && Boolean.TRUE.equals(state.getGeckolibData(POSSESSED));
            return id("textures/entity/" + (possessed ? "petelgeuse_p2" : name(spider(state))) + ".png");
        }
        @Override public Identifier getAnimationResource(Petelgeuse boss) { return id("entity/" + name(boss.isSpider())); }
    }
}
