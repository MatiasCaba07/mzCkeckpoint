package com.mzcheckpoint.client.petelgeuse;

import com.mzcheckpoint.petelgeuse.HandEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

/**
 * Mano Invisible: inclina el modelo segun la direccion desde Petelgeuse, gira la palma, quiebra la muneca
 * y coloca los 8 tramos del brazo sobre un arco que llega hasta su espalda.
 * El calculo esta duplicado en tools/petelgeuse/preview.py (composicion): cambiar los dos juntos.
 */
public final class HandRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HandEntity, R> {
    private static final DataTicket<Float> REACH = DataTicket.create("mzcheckpoint_hand_reach", Float.class);
    private static final DataTicket<Float> PITCH = DataTicket.create("mzcheckpoint_hand_pitch", Float.class);
    private static final DataTicket<Float> ROLL = DataTicket.create("mzcheckpoint_hand_roll", Float.class);
    private static final DataTicket<Float> BEND = DataTicket.create("mzcheckpoint_hand_bend", Float.class);
    private static final DataTicket<Float> SAG = DataTicket.create("mzcheckpoint_hand_sag", Float.class);
    private static final DataTicket<Integer> SLOT = DataTicket.create("mzcheckpoint_hand_slot", Integer.class);
    private static final DataTicket<Float> YAW = DataTicket.create("mzcheckpoint_hand_yaw", Float.class);
    private static final DataTicket<Float> BACK_YAW = DataTicket.create("mzcheckpoint_hand_back_yaw", Float.class);
    private static final DataTicket<Boolean> CURVED = DataTicket.create("mzcheckpoint_hand_curved", Boolean.class);
    private static final int SEGMENTS = 8;
    private static final float SEGMENT = 4f, WRIST_Z = 3f;

    public HandRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
    }

    /** Las manos del lado derecho de la imagen usan el modelo espejado (pulgar hacia dentro). */
    private static final class Model extends GeoModel<HandEntity> {
        private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }
        private static String name(int slot) { return slot >= 3 ? "entity/invisible_hand_izq" : "entity/invisible_hand"; }

        @Override
        public void addAdditionalStateData(HandEntity hand, Object related, GeoRenderState state) {
            state.addGeckolibData(REACH, hand.reach());
            state.addGeckolibData(PITCH, hand.getXRot());
            state.addGeckolibData(ROLL, hand.roll());
            state.addGeckolibData(BEND, hand.bend());
            state.addGeckolibData(SAG, hand.sag());
            state.addGeckolibData(SLOT, hand.handSlot());
            state.addGeckolibData(YAW, hand.getYRot());
            state.addGeckolibData(BACK_YAW, hand.backYaw());
            state.addGeckolibData(CURVED, hand.curved());
        }

        @Override public Identifier getModelResource(GeoRenderState state) { return id(name(state.getOrDefaultGeckolibData(SLOT, 0))); }
        @Override public Identifier getTextureResource(GeoRenderState state) { return id("textures/entity/invisible_hand.png"); }
        @Override public Identifier getAnimationResource(HandEntity hand) { return id(name(hand.handSlot())); }
    }

    /** Con descarte de caras traseras: el cubo invertido del modelo se ve solo como contorno violeta. */
    @Override
    public RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entitySolid(texture); }

    @Override
    protected int getBlockLightLevel(HandEntity hand, BlockPos pos) { return 15; }

    /** El brazo sale de la caja de la entidad: no se puede recortar por ella. */
    @Override
    public boolean shouldRender(HandEntity hand, Frustum frustum, double x, double y, double z) {
        return hand.shouldRenderAtSqrDistance(hand.distanceToSqr(x, y, z));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> info, BoneSnapshots bones) {
        R state = info.renderState();
        float pitch = state.getOrDefaultGeckolibData(PITCH, 0f);
        float roll = state.getOrDefaultGeckolibData(ROLL, 0f);
        float bend = state.getOrDefaultGeckolibData(BEND, 0f);
        float sag = state.getOrDefaultGeckolibData(SAG, 0f);
        float reach = state.getOrDefaultGeckolibData(REACH, 2f);
        int slot = state.getOrDefaultGeckolibData(SLOT, 0);
        bones.ifPresent("aim", b -> b.setRotX(-pitch * Mth.DEG_TO_RAD));
        bones.ifPresent("roll", b -> b.setRotZ(roll * Mth.DEG_TO_RAD));
        bones.ifPresent("wrist", b -> b.setRotY(bend * Mth.DEG_TO_RAD));
        float length = Math.max(2f, reach * 16f - WRIST_Z);
        // las animaciones mueven toda la mano con "root": el extremo del brazo se compensa para que siga en la espalda
        float e = -pitch * Mth.DEG_TO_RAD;
        float tx = bones.get("root").map(b -> b.getTranslateX()).orElse(0f), ry = bones.get("root").map(b -> b.getTranslateY()).orElse(0f), rz = bones.get("root").map(b -> b.getTranslateZ()).orElse(0f);
        float oy = Mth.cos(e) * ry + Mth.sin(e) * rz, oz = -Mth.sin(e) * ry + Mth.cos(e) * rz;
        float arc = sag * Math.min(1f, reach / 3f) + Mth.sin(state.ageInTicks * 0.09f + slot * 1.9f) * 0.05f;
        // curva tipo Doc Ock: el brazo sale de la espalda hacia atras y rodea al jefe por un costado
        float cx = 0, cy = 0, cz = 0;
        if (state.getOrDefaultGeckolibData(CURVED, false)) {
            float yaw = state.getOrDefaultGeckolibData(YAW, 0f) * Mth.DEG_TO_RAD, body = state.getOrDefaultGeckolibData(BACK_YAW, 0f) * Mth.DEG_TO_RAD;
            float frontX = -Mth.sin(body), frontZ = Mth.cos(body), rightX = -Mth.cos(body), rightZ = -Mth.sin(body);
            float aimX = -Mth.sin(yaw), aimZ = Mth.cos(yaw);
            float ahead = Math.max(0f, frontX * aimX + frontZ * aimZ);
            float side = Mth.clamp((rightX * aimX + rightZ * aimZ) * 3f + (slot < 3 ? 0.3f : -0.3f), -1f, 1f);
            float size = 16f * Math.min(1f, reach / 2f), out = side * (0.5f + 1.3f * ahead) * size, back = 1.3f * size;
            float wx = rightX * out - frontX * back, wy = 0.35f * size, wz = rightZ * out - frontZ * back;
            // a coordenadas del brazo: x lateral, y arriba, z desde la mano hacia la espalda
            cx = -Mth.cos(yaw) * wx - Mth.sin(yaw) * wz;
            cy = Mth.sin(yaw) * Mth.sin(e) * wx + Mth.cos(e) * wy - Mth.cos(yaw) * Mth.sin(e) * wz;
            cz = Mth.sin(yaw) * Mth.cos(e) * wx - Mth.sin(e) * wy - Mth.cos(yaw) * Mth.cos(e) * wz;
        }
        for (int i = 0; i < SEGMENTS; i++) {
            float s0 = i / (float) SEGMENTS, s1 = (i + 1) / (float) SEGMENTS;
            float y0 = 16f * arc * Mth.sin(Mth.PI * s0), y1 = 16f * arc * Mth.sin(Mth.PI * s1);
            float w0 = 6.75f * s0 * s0 * (1 - s0), w1 = 6.75f * s1 * s1 * (1 - s1);       // 0 en la muneca y en la espalda
            y0 += cy * w0 - oy * s0;
            y1 += cy * w1 - oy * s1;
            float z0 = WRIST_Z + (length - oz) * s0 + cz * w0, dx = tx * (s1 - s0) + cx * (w1 - w0), dy = y1 - y0,
                dz = (length - oz) / SEGMENTS + cz * (w1 - w0);
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            float x0 = tx * s0 + cx * w0, lift = y0;
            float tz = z0 - (WRIST_Z + SEGMENT * i);
            bones.ifPresent("arm_" + (i + 1), b -> {
                b.setRotX((float) -Math.asin(dy / len));
                b.setRotY((float) Math.atan2(dx, dz));
                b.setTranslateX(-x0);
                b.setTranslateY(lift);
                b.setTranslateZ(tz);
                b.setScaleZ(len * 1.06f / SEGMENT);       // leve solape: sin muescas en las curvas
            });
        }
    }
}
