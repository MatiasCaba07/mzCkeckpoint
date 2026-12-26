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
 * Satella (the Witch of Envy) as an apparition (M2): a replica of the reference model the user supplied (tall dark slab, pale mask, two orange diamonds); not canon.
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
        float run = s.running ? 1F : 0F;
        // shadow tentacles ending in hands: slow, delayed waves; each segment curls a little more, and they stream behind when she moves
        String[] tents = {"r", "l", "br", "bl"};
        for (int t = 0; t < tents.length; t++) {
            boolean side = t < 2, left = tents[t].endsWith("l");
            float sgn = left ? 1F : -1F, ph = t * 1.7F;
            float outward = side ? 0.55F : 0.95F;                              // angle away from the body
            for (int seg = 0; seg < 3; seg++) {
                ModelPart m = p.get("tent_" + tents[t] + seg);
                m.zRot = sgn * (seg == 0 ? outward : 0.18F) * -1F + Mth.sin(age * 0.045F - seg * 0.8F + ph) * 0.16F;
                m.xRot = (side ? 0F : 0.35F) + Mth.sin(age * 0.06F - seg * 0.9F + ph * 1.3F) * 0.18F + run * (0.35F + 0.15F * seg);
            }
            ModelPart h = p.get("hand_" + tents[t]);
            h.xRot = 0.2F + Mth.sin(age * 0.08F + ph) * 0.25F;
            h.zRot = sgn * -0.1F + Mth.sin(age * 0.07F + ph) * 0.12F;
        }
        ModelPart gr = p.get("gem_r"), gl = p.get("gem_l");              // orange diamonds: a square turned 45 degrees, bobbing slowly
        gr.zRot = Mth.PI / 4F; gl.zRot = Mth.PI / 4F;
        gr.y += Mth.sin(age * 0.06F) * 0.8F; gl.y += Mth.sin(age * 0.06F + 1.7F) * 0.8F;
    }
}
