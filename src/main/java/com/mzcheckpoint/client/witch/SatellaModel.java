package com.mzcheckpoint.client.witch;

import java.util.HashMap;
import java.util.Map;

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
import net.minecraft.util.Mth;

/**
 * Satella (the Witch of Envy) as an apparition (M2). Model and texture come from the Satella of the mod "Hah! Ueuh~" by NoiiLive (see CREDITOS_MOD_AMIGO.md);
 * the geometry lives in the generated SatellaLayout. Animation: head follows the look direction, the arms swing like in that mod, plus a slow float and breathing sway.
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
            CubeListBuilder cl = CubeListBuilder.create();
            for (SatellaLayout.Cube c : q.cubes()) cl.texOffs(c.u(), c.v()).mirror(c.mirror()).addBox(c.x(), c.y(), c.z(), c.w(), c.h(), c.d(), new CubeDeformation(c.g()));
            defs.put(q.name(), defs.get(q.parent()).addOrReplaceChild(q.name(), cl, PartPose.offsetAndRotation(q.px(), q.py(), q.pz(), q.rx(), q.ry(), q.rz())));
        }
        return LayerDefinition.create(mesh, SatellaLayout.TEX, SatellaLayout.TEX);
    }

    @Override
    public void setupAnim(ShadowFigureRenderer.State s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        root.y -= (1.5F + Mth.sin(age * 0.05F) * 0.6F) * SatellaLayout.K;            // floats a little above the ground
        p.get("head").yRot = Mth.clamp(s.yRot, -40F, 40F) * Mth.DEG_TO_RAD * 0.5F;
        p.get("head").xRot = Mth.clamp(s.xRot, -25F, 25F) * Mth.DEG_TO_RAD * 0.5F;
        float sway = Mth.sin(age * 0.07F);
        // arms: same swing formula as the original model (right arm in counter-phase), at full amplitude while crossing and a faint sway otherwise
        float amp = s.running ? 1.0F : 0.04F, ph = s.running ? age * 0.6662F : age * 0.07F;
        p.get("right_arm").xRot = Mth.cos(ph + Mth.PI) * amp;
        p.get("left_arm").xRot = Mth.cos(ph) * amp;
        p.get("right_arm").zRot = 0.03F + sway * 0.02F;
        p.get("left_arm").zRot = -0.03F - sway * 0.02F;
    }
}
