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
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * The armor of a detached limb, in the 64x32 layout of the vanilla armor textures (right arm 40,16; right leg 0,16; the left ones are the same UVs mirrored), inflated like the
 * armor models (chestplate and boots 1.0, leggings 0.5). One piece is visible per submit: {@code kind} 0 = chestplate sleeve (arm), 1 = leggings (leg), 2 = boots on a leg,
 * 3 = boots on a foot (the lower third of the leg cube; its top face shows the next rows up, as in LimbModel). UNVERIFIED APIs: same as LimbModel, plus CubeListBuilder#mirror().
 */
public final class LimbArmorModel extends EntityModel<LimbArmorModel.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "detached_limb"), "armor");
    public static final class State extends EntityRenderState { public int kind, part; }
    private static final String[] NAMES = {"arm_r", "arm_l", "legs_r", "legs_l", "boots_r", "boots_l", "bfoot_r", "bfoot_l"};
    private final ModelPart[] parts = new ModelPart[NAMES.length];

    public LimbArmorModel(ModelPart root) { super(root); for (int i = 0; i < NAMES.length; i++) parts[i] = root.getChild(NAMES[i]); }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        CubeDeformation chest = new CubeDeformation(1.0F), legs = new CubeDeformation(0.5F);
        r.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(40, 16).addBox(-2F, -6F, -2F, 4F, 12F, 4F, chest), PartPose.ZERO);
        r.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-2F, -6F, -2F, 4F, 12F, 4F, chest), PartPose.ZERO);
        r.addOrReplaceChild("legs_r", CubeListBuilder.create().texOffs(0, 16).addBox(-2F, -6F, -2F, 4F, 12F, 4F, legs), PartPose.ZERO);
        r.addOrReplaceChild("legs_l", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2F, -6F, -2F, 4F, 12F, 4F, legs), PartPose.ZERO);
        r.addOrReplaceChild("boots_r", CubeListBuilder.create().texOffs(0, 16).addBox(-2F, -6F, -2F, 4F, 12F, 4F, chest), PartPose.ZERO);
        r.addOrReplaceChild("boots_l", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2F, -6F, -2F, 4F, 12F, 4F, chest), PartPose.ZERO);
        r.addOrReplaceChild("bfoot_r", CubeListBuilder.create().texOffs(0, 24).addBox(-2F, -2F, -2F, 4F, 4F, 4F, chest), PartPose.ZERO);
        r.addOrReplaceChild("bfoot_l", CubeListBuilder.create().texOffs(0, 24).mirror().addBox(-2F, -2F, -2F, 4F, 4F, 4F, chest), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(State s) {
        super.setupAnim(s);
        boolean left = s.part == com.mzcheckpoint.body.BodyPart.ARM_L.ordinal() || s.part == com.mzcheckpoint.body.BodyPart.LEG_L.ordinal() || s.part == com.mzcheckpoint.body.BodyPart.FOOT_L.ordinal();
        int idx = switch (s.kind) { case 0 -> 0; case 1 -> 2; case 2 -> 4; default -> 6; } + (left ? 1 : 0);
        for (int i = 0; i < parts.length; i++) parts[i].visible = i == idx;
    }
}
