package com.mzcheckpoint.client.witch;

import java.util.HashMap;
import java.util.Map;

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
 * Satella (the Witch of Envy) as an apparition (M2): hooded witch with silver-lavender hair, violet eyes and gold brooches, after the reference sheet the user supplied; an adaptation, not canon.
 */
final class SatellaModel extends EntityModel<ShadowFigureRenderer.State> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "satella"), "main");
    private final Map<String, ModelPart> p = new HashMap<>();
    private final ModelPart root;

    SatellaModel(ModelPart root) {
        super(root);
        this.root = root;
        for (SatellaLayout.Part q : SatellaLayout.PARTS) p.put(q.name(), find(root, q.name()));
    }

    private static ModelPart find(ModelPart r, String name) {
        String parent = "";
        for (SatellaLayout.Part q : SatellaLayout.PARTS) if (q.name().equals(name)) parent = q.parent();
        return parent.isEmpty() ? r.getChild(name) : find(r, parent).getChild(name);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> defs = new HashMap<>();
        defs.put("", mesh.getRoot());
        for (SatellaLayout.Part q : SatellaLayout.PARTS) {              // parents come before their children
            CubeListBuilder cl = CubeListBuilder.create().texOffs(q.u(), q.v()).addBox(q.x(), q.y(), q.z(), q.w(), q.h(), q.d());
            defs.put(q.name(), defs.get(q.parent()).addOrReplaceChild(q.name(), cl, PartPose.offset(q.px(), q.py(), q.pz())));
        }
        return LayerDefinition.create(mesh, SatellaLayout.TEX, SatellaLayout.TEX);
    }

    @Override
    public void setupAnim(ShadowFigureRenderer.State s) {
        super.setupAnim(s);
        float age = s.ageInTicks, k = SatellaLayout.K;
        root.y -= (1.5F + Mth.sin(age * 0.05F) * 0.6F) * k;            // floats a little above the ground
        ModelPart head = p.get("head");
        head.yRot = Mth.clamp(s.yRot, -40F, 40F) * Mth.DEG_TO_RAD * 0.5F;
        float sway = Mth.sin(age * 0.07F);
        p.get("hair_r").xRot = 0.05F + sway * 0.04F; p.get("hair_l").xRot = 0.05F - sway * 0.04F;
        p.get("hair_r").zRot = 0.05F; p.get("hair_l").zRot = -0.05F;
        p.get("cape").xRot = 0.08F + (s.running ? 0.35F : 0F) + sway * 0.03F;      // the cape drifts behind her
        p.get("arm_r").zRot = 0.10F + sway * 0.02F; p.get("arm_l").zRot = -0.10F - sway * 0.02F;
        p.get("arm_r").xRot = -0.08F; p.get("arm_l").xRot = -0.08F;
        p.get("skirt_1").xRot = s.running ? -0.08F : 0F;
    }
}
