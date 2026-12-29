package com.mzcheckpoint.client.body;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;

/**
 * The six detachable pieces of the standard 64x64 player skin (wide arms), each with its second layer (sleeve / pants), as cuboids centred on their own middle so the
 * piece can tumble. Arms also exist in the 3-wide slim variant (chosen by the owner's skin model). A foot is the lower third of the leg: a 4x4x4 cube whose side faces use the last four rows of the leg's UV block (its top face shows the
 * next rows up: an acceptable stand-in for the cut surface). Only the piece selected by the state is visible. UNVERIFIED APIs: same as EchidnaModel.
 */
public final class LimbModel extends EntityModel<LimbRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "detached_limb"), "main");
    private static final String[] NAMES = {"head_unused", "torso_unused", "arm_l", "arm_r", "leg_l", "leg_r", "foot_l", "foot_r"};   // BodyPart ordinals
    private static final CubeDeformation OUT = new CubeDeformation(0.25F);
    private final ModelPart[] parts = new ModelPart[NAMES.length];
    private final ModelPart slimL, slimR;      // 3-wide arms of the slim skin model (Alex)

    public LimbModel(ModelPart root) {
        super(root);
        for (int i = 2; i < NAMES.length; i++) parts[i] = root.getChild(NAMES[i]);
        slimL = root.getChild("arm_l_slim"); slimR = root.getChild("arm_r_slim");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(40, 16).addBox(-2F, -6F, -2F, 4F, 12F, 4F).texOffs(40, 32).addBox(-2F, -6F, -2F, 4F, 12F, 4F, OUT), PartPose.ZERO);
        r.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(32, 48).addBox(-2F, -6F, -2F, 4F, 12F, 4F).texOffs(48, 48).addBox(-2F, -6F, -2F, 4F, 12F, 4F, OUT), PartPose.ZERO);
        r.addOrReplaceChild("arm_r_slim", CubeListBuilder.create().texOffs(40, 16).addBox(-1.5F, -6F, -2F, 3F, 12F, 4F).texOffs(40, 32).addBox(-1.5F, -6F, -2F, 3F, 12F, 4F, OUT), PartPose.ZERO);
        r.addOrReplaceChild("arm_l_slim", CubeListBuilder.create().texOffs(32, 48).addBox(-1.5F, -6F, -2F, 3F, 12F, 4F).texOffs(48, 48).addBox(-1.5F, -6F, -2F, 3F, 12F, 4F, OUT), PartPose.ZERO);
        r.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(0, 16).addBox(-2F, -6F, -2F, 4F, 12F, 4F).texOffs(0, 32).addBox(-2F, -6F, -2F, 4F, 12F, 4F, OUT), PartPose.ZERO);
        r.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(16, 48).addBox(-2F, -6F, -2F, 4F, 12F, 4F).texOffs(0, 48).addBox(-2F, -6F, -2F, 4F, 12F, 4F, OUT), PartPose.ZERO);
        r.addOrReplaceChild("foot_r", CubeListBuilder.create().texOffs(0, 24).addBox(-2F, -2F, -2F, 4F, 4F, 4F).texOffs(0, 40).addBox(-2F, -2F, -2F, 4F, 4F, 4F, OUT), PartPose.ZERO);
        r.addOrReplaceChild("foot_l", CubeListBuilder.create().texOffs(16, 56).addBox(-2F, -2F, -2F, 4F, 4F, 4F).texOffs(0, 56).addBox(-2F, -2F, -2F, 4F, 4F, 4F, OUT), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LimbRenderer.State s) {
        super.setupAnim(s);
        for (int i = 2; i < parts.length; i++) parts[i].visible = i == s.part && !(s.slim && (i == 2 || i == 3));
        slimL.visible = s.slim && s.part == 2;
        slimR.visible = s.slim && s.part == 3;
    }
}
