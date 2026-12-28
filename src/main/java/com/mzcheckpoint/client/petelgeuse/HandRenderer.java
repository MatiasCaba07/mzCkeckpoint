package com.mzcheckpoint.client.petelgeuse;

import com.mzcheckpoint.petelgeuse.HandEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

/** Mano Invisible: inclina el modelo segun la direccion desde Petelgeuse y estira el brazo hasta su espalda. */
public final class HandRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HandEntity, R> {
    private static final DataTicket<Float> REACH = DataTicket.create("mzcheckpoint_hand_reach", Float.class);
    private static final DataTicket<Float> PITCH = DataTicket.create("mzcheckpoint_hand_pitch", Float.class);

    public HandRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<HandEntity>(Identifier.fromNamespaceAndPath("mzcheckpoint", "invisible_hand")) {
            @Override
            public void addAdditionalStateData(HandEntity hand, Object related, GeoRenderState state) {
                state.addGeckolibData(REACH, hand.reach());
                state.addGeckolibData(PITCH, hand.getXRot());
            }
        });
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> info, BoneSnapshots bones) {
        float pitch = info.renderState().getOrDefaultGeckolibData(PITCH, 0f);
        float reach = info.renderState().getOrDefaultGeckolibData(REACH, 2f);
        bones.ifPresent("aim", b -> b.setRotX(-pitch * Mth.DEG_TO_RAD));
        bones.ifPresent("arm", b -> b.setScaleZ(Math.max(0.3f, reach / 2f)));
    }
}
