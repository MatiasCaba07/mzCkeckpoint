package com.mzcheckpoint.client.witch;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Silhouette of the Witch's shadow (M2, adaptation): a tall, thin humanoid with arms that hang past the hips and a head that rests tilted.
 * It is deliberately NOT a player or a villager: no face, no clothes. Rigid cubes moved by rotation, like the rest of the mod's models.
 */
final class ShadowFigureModel extends EntityModel<ShadowFigureRenderer.State> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "shadow_figure"), "main");
    private final ModelPart head, body, armR, armL, legR, legL;

    ShadowFigureModel(ModelPart root) {
        super(root);
        head = root.getChild("head"); body = root.getChild("body");
        armR = root.getChild("arm_r"); armL = root.getChild("arm_l");
        legR = root.getChild("leg_r"); legL = root.getChild("leg_l");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -8.0F, -3.5F, 7.0F, 8.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-3.0F, 0.0F, -2.0F, 6.0F, 12.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        r.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(40, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 17.0F, 2.0F), PartPose.offset(-4.5F, 2.0F, 0.0F));
        r.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0F, -2.0F, -1.0F, 2.0F, 17.0F, 2.0F), PartPose.offset(4.5F, 2.0F, 0.0F));
        r.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(-1.6F, 12.0F, 0.0F));
        r.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(1.6F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(ShadowFigureRenderer.State s) {
        super.setupAnim(s);
        resetPose();
        float age = s.ageInTicks;
        head.yRot = Mth.clamp(s.yRot, -50F, 50F) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(s.xRot, -30F, 30F) * Mth.DEG_TO_RAD + 0.12F;
        head.zRot = 0.24F + Mth.sin(age * 0.035F) * 0.03F;                      // the head rests tilted, almost imperceptibly swaying
        if (s.running) {
            float w = age * 0.8F;
            legR.xRot = Mth.sin(w) * 1.1F; legL.xRot = -Mth.sin(w) * 1.1F;
            armR.xRot = -Mth.sin(w) * 0.9F; armL.xRot = Mth.sin(w) * 0.9F;
            body.xRot = 0.22F; head.xRot += 0.1F;
        } else {
            armR.zRot = 0.05F + Mth.sin(age * 0.03F) * 0.015F; armL.zRot = -0.05F - Mth.sin(age * 0.03F + 1.0F) * 0.015F;
            armR.xRot = Mth.sin(age * 0.025F) * 0.03F; armL.xRot = Mth.sin(age * 0.025F + 2.0F) * 0.03F;
        }
    }
}
