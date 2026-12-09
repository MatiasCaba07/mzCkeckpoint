package com.mzcheckpoint.client.leviathan;

import java.util.HashMap;
import java.util.Map;

import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.leviathan.LeviathanLayout;
import com.mzcheckpoint.leviathan.LeviathanLayout.Cube;
import com.mzcheckpoint.leviathan.LeviathanLayout.Part;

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
 * Cuboid model of the Leviathan, built from the generated {@link LeviathanLayout}. Hierarchy (parent -> child), all names stable for later stages:
 * torso -> head -> {horn, jaw};  torso -> tail_1 -> tail_2 -> tail_3 -> fluke.  Pectoral wings (wing_r / wing_l) flap about the shoulder.
 * Animation (all rigid rotations): jaw (xRot, positive opens), tail chain undulation with a travelling wave, fluke flap, slow breathing of the torso, head sway.
 * UNVERIFIED APIs: same as EchidnaModel (EntityModel(ModelPart), resetPose, LayerDefinition.create(mesh,w,h)), CubeListBuilder#addBox(float x6).
 */
public final class LeviathanModel extends EntityModel<LeviathanRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "leviathan"), "main");

    private final Map<String, ModelPart> p = new HashMap<>();

    public LeviathanModel(ModelPart root) {
        super(root);
        for (Part part : LeviathanLayout.PARTS) p.put(part.name(), find(root, part.name()));
    }

    private ModelPart find(ModelPart root, String name) {
        String parent = parentOf(name);
        return parent.isEmpty() ? root.getChild(name) : find(root, parent).getChild(name);
    }

    private static String parentOf(String name) {
        for (Part q : LeviathanLayout.PARTS) if (q.name().equals(name)) return q.parent();
        return "";
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> defs = new HashMap<>();
        defs.put("", mesh.getRoot());
        for (Part q : LeviathanLayout.PARTS) {                                    // parents are declared before their children
            CubeListBuilder cl = CubeListBuilder.create();
            for (Cube c : q.cubes()) cl.texOffs(c.u(), c.v()).addBox(c.x(), c.y(), c.z(), c.w(), c.h(), c.d());
            defs.put(q.name(), defs.get(q.parent()).addOrReplaceChild(q.name(), cl, PartPose.offsetAndRotation(q.px(), q.py(), q.pz(), q.rx(), q.ry(), q.rz())));
        }
        return LayerDefinition.create(mesh, LeviathanLayout.TEX_W, LeviathanLayout.TEX_H);
    }

    private void rot(String n, float x, float y, float z) {
        ModelPart q = p.get(n);
        if (q != null) { q.xRot += x; q.yRot += y; q.zRot += z; }      // added to the static rest rotation of the part
    }

    @Override
    public void setupAnim(LeviathanRenderer.State s) {
        super.setupAnim(s);
        resetPose();
        assemble(s.reveal);
        float t = s.ageInTicks;
        float swim = t * (0.035F + 0.25F * Math.min(0.4F, s.speed));                 // faster beat when flying faster
        rot("torso", Mth.sin(t * 0.04F) * 0.012F + s.hurt * 0.03F, 0, 0);                           // slow breathing
        rot("head", Mth.sin(t * 0.045F + 1.0F) * 0.02F - s.hurt * 0.10F, Mth.sin(t * 0.03F) * 0.05F, 0);
        rot("jaw", s.mouth * LeviathanEntity.JAW_MAX_RAD, 0, 0);                    // positive xRot opens the jaw (front goes down)
        // tail: travelling wave, amplitude grows towards the tip
        rot("tail_1", Mth.sin(swim) * 0.04F, Mth.sin(swim * 0.5F) * 0.03F, 0);
        rot("tail_2", Mth.sin(swim - 0.7F) * 0.07F, Mth.sin(swim * 0.5F - 0.6F) * 0.05F, 0);
        rot("tail_3", Mth.sin(swim - 1.4F) * 0.10F, Mth.sin(swim * 0.5F - 1.2F) * 0.06F, 0);
        // wings and flippers: slow powerful beat, mirrored left/right
        float beat = swim * 0.5F, flap = Mth.sin(beat) + 0.25F * Mth.sin(2.0F * beat + 0.6F);
        rot("LeftTopWing", 0, 0, flap * 0.16F);
        rot("RightTopWing", 0, 0, -flap * 0.16F);
        rot("LeftFlipper", 0, 0, flap * 0.26F);
        rot("RightFlipper", 0, 0, -flap * 0.26F);
    }

    /** Cinematic assembly: each named part appears in turn (centre first, then the head/jaw, the tail chain and finally the wings/flippers), sliding in from above
     * (offset in model units, shrinking to 0). reveal >= 1 = everything visible and in place (the normal state). UNVERIFIED: ModelPart#visible / ModelPart#y are public fields in 1.21.11. */
    private static final String[] ORDER = { "torso", "head", "horn", "jaw", "tail_1", "tail_2", "tail_3", "fluke", "LeftTopWing", "RightTopWing", "LeftFlipper", "RightFlipper" };
    private static final float[] START = { 0.00F, 0.18F, 0.30F, 0.36F, 0.26F, 0.38F, 0.50F, 0.60F, 0.62F, 0.66F, 0.76F, 0.80F };

    private void assemble(float reveal) {
        for (int i = 0; i < ORDER.length; i++) {
            ModelPart q = p.get(ORDER[i]);
            if (q == null) continue;
            if (reveal >= 1.0F) { q.visible = true; continue; }
            float k = Mth.clamp((reveal - START[i]) / 0.22F, 0.0F, 1.0F);
            q.visible = k > 0.0F;
            float inv = 1.0F - k * k * (3.0F - 2.0F * k);
            q.y -= inv * inv * 90.0F;                   // starts 90 model units (~9 blocks) above its place
        }
    }
}
