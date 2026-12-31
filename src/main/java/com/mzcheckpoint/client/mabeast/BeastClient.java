package com.mzcheckpoint.client.mabeast;

import com.mzcheckpoint.mabeast.Beast;
import com.mzcheckpoint.mabeast.BeastKind;
import com.mzcheckpoint.mabeast.BeastService;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

/** GeckoLib renderers of the large Mabeasts: glowing eyes (_glowmask) and heads that follow the target. */
public final class BeastClient implements ClientModInitializer {
    static final class Renderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<Beast, R> {
        private final BeastKind kind;

        Renderer(EntityRendererProvider.Context ctx, EntityType<Beast> type, BeastKind kind) {
            super(ctx, type);
            this.kind = kind;
            withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> info, BoneSnapshots snapshots) {
            R st = info.renderState();
            float yaw = Mth.clamp(st.yRot, -40F, 40F), pitch = Mth.clamp(st.xRot, -30F, 30F);
            if (kind == BeastKind.ORTHRUS) { turn(snapshots, "head_r", yaw, pitch); turn(snapshots, "head_l", yaw, pitch); }
            else turn(snapshots, "head", yaw, pitch);
        }

        private static void turn(BoneSnapshots snapshots, String bone, float yaw, float pitch) {
            snapshots.get(bone).ifPresent(b -> {
                b.setRotX(b.getRotX() - pitch * Mth.DEG_TO_RAD);
                b.setRotY(b.getRotY() - yaw * Mth.DEG_TO_RAD);
            });
        }
    }

    @Override
    public void onInitializeClient() {
        for (BeastKind k : BeastKind.values()) {
            EntityType<Beast> type = BeastService.TYPES.get(k);
            EntityRendererRegistry.register(type, c -> new Renderer<>(c, type, k));
        }
    }
}
