package com.mzcheckpoint.client.mabeast;

import java.util.HashMap;
import java.util.Map;

import com.mzcheckpoint.mabeast.MabeastLayout;
import com.mzcheckpoint.mabeast.MabeastLayout.Cube;
import com.mzcheckpoint.mabeast.MabeastLayout.Part;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Cuboid model of a Mabeast, built from {@link MabeastLayout} (generated; geometry + UV). One class for the three species; the walk/idle animation differs per species.
 * Only rigid cubes, moved by rotation. v8: layout parts have relative offsets + static rest rotations (horns, tails, wing tips); joints added: leg_*_low, tail_2/3, jaw, horn_*, wing_*_2. UNVERIFIED APIs: same as EchidnaModel, plus LivingEntityRenderState#walkAnimationPos/walkAnimationSpeed.
 */
public final class MabeastModel extends EntityModel<LivingEntityRenderState> {
    public enum Kind {
        WOLGARM("wolgarm", MabeastLayout.WOLGARM, MabeastLayout.WOLGARM_TEX_H),
        RAT("black_winged_rat", MabeastLayout.BLACK_WINGED_RAT, MabeastLayout.BLACK_WINGED_RAT_TEX_H),
        WAGPIG("wagpig", MabeastLayout.WAGPIG, MabeastLayout.WAGPIG_TEX_H);
        public final String id; final Part[] parts; final int texH; public final ModelLayerLocation layer;
        Kind(String id, Part[] parts, int texH) { this.id = id; this.parts = parts; this.texH = texH; layer = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", id), "main"); }
    }

    private final Kind kind;
    private final Map<String, ModelPart> p = new HashMap<>();

    public MabeastModel(ModelPart root, Kind kind) {
        super(root);
        this.kind = kind;
        for (Part part : kind.parts) p.put(part.name(), find(root, part.name()));
    }

    private ModelPart find(ModelPart root, String name) {
        String parent = parentOf(name);
        return parent.isEmpty() ? root.getChild(name) : find(root, parent).getChild(name);
    }
    private String parentOf(String name) { for (Part q : kind.parts) if (q.name().equals(name)) return q.parent(); return ""; }

    public static LayerDefinition createLayer(Kind kind) {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> defs = new HashMap<>();
        defs.put("", mesh.getRoot());
        for (Part q : kind.parts) {                                          // parents are declared before their children
            CubeListBuilder cl = CubeListBuilder.create();
            for (Cube c : q.cubes()) cl.texOffs(c.u(), c.v()).addBox(c.x(), c.y(), c.z(), c.w(), c.h(), c.d());
            // v8: offsets are RELATIVE to the parent pivot (inside the parent's frame) and parts carry a static rest rotation
            defs.put(q.name(), defs.get(q.parent()).addOrReplaceChild(q.name(), cl, PartPose.offsetAndRotation(q.px(), q.py(), q.pz(), q.rx(), q.ry(), q.rz())));
        }
        return LayerDefinition.create(mesh, 64, kind.texH);
    }

    @Override
    public void setupAnim(LivingEntityRenderState s) {
        super.setupAnim(s);
        resetPose();
        float age = s.ageInTicks, pos = s.walkAnimationPos, spd = Math.min(1F, s.walkAnimationSpeed);
        ModelPart head = p.get("head");
        if (head != null) {
            head.yRot = Mth.clamp(s.yRot, -60F, 60F) * Mth.DEG_TO_RAD;
            head.xRot = Mth.clamp(s.xRot, -40F, 40F) * Mth.DEG_TO_RAD;
        }
        float swing = s instanceof MabeastClient.Renderer.State st ? st.attack : 0F;
        float atk = swing > 0F ? Mth.sin(swing * Mth.PI) : 0F;            // 0..1..0 over the swing
        boolean still = spd < 0.05F;
        switch (kind) {
            case WOLGARM -> {
                float g = smooth((spd - 0.55F) / 0.35F);                                // 0 = trot, 1 = gallop
                quad(pos, spd, 0.67F + 0.25F * g, 1.2F + 0.35F * g);
                if (g > 0F) {                                                          // gallop: each pair moves together, spine flexes
                    float f = Mth.cos(pos * 0.92F) * 1.55F * spd, r = Mth.cos(pos * 0.92F + 0.9F) * 1.55F * spd;
                    lerpLeg("leg_fl", f, g); lerpLeg("leg_fr", f, g); lerpLeg("leg_bl", r, g); lerpLeg("leg_br", r, g);
                    p.get("body").xRot += Mth.sin(pos * 0.92F) * 0.10F * g;
                }
                knee("leg_fl"); knee("leg_fr"); knee("leg_bl"); knee("leg_br");
                p.get("tail").xRot = 0.8F - 0.25F * g;
                p.get("tail").yRot = Mth.sin(age * 0.12F) * 0.22F;
                p.get("tail_2").yRot = Mth.sin(age * 0.12F - 0.7F) * 0.22F;
                p.get("tail_3").yRot = Mth.sin(age * 0.12F - 1.4F) * 0.22F;
                p.get("body").xRot += Mth.sin(age * 0.08F) * 0.015F;                    // slow, hungry breathing
                p.get("mane").xRot = Mth.sin(age * 0.08F + 0.5F) * 0.03F;
                p.get("jaw").xRot = 0.05F + Mth.sin(age * 0.15F) * 0.035F + 0.85F * atk; // lunge: the jaw snaps open
                head.xRot += 0.32F * atk;                                              // and the head thrusts forward and down
                p.get("body").xRot -= 0.18F * atk;
                if (still) head.yRot += Mth.sin(age * 0.03F) * 0.12F;                    // scanning
                p.get("ear_r").zRot = -0.25F - 0.45F * atk; p.get("ear_l").zRot = 0.25F + 0.45F * atk;   // ears flatten when it bites
            }
            case WAGPIG -> {
                quad(pos, spd, 0.5F, 0.8F);
                knee("leg_fl"); knee("leg_fr"); knee("leg_bl"); knee("leg_br");
                head.xRot += 0.08F + Mth.sin(age * 0.05F) * 0.03F - 0.30F * atk;         // heavy, low-slung head; it rams upward on attack
                p.get("body").zRot = Mth.sin(pos * 0.5F) * 0.035F * spd;                 // heavy waddle
                p.get("body").xRot = Mth.sin(age * 0.06F) * 0.012F;
                p.get("tail").zRot = Mth.sin(age * 0.07F) * 0.2F;
                p.get("tail_2").zRot = Mth.sin(age * 0.07F - 0.8F) * 0.2F;
                p.get("mane").xRot = Mth.sin(age * 0.06F) * 0.02F;
            }
            case RAT -> {
                float flap = Mth.sin(age * 1.1F) * 0.85F;
                p.get("wing_r").zRot = -flap; p.get("wing_l").zRot = flap;
                p.get("wing_r_2").zRot = -Mth.sin(age * 1.1F - 0.9F) * 0.45F;           // wing tips lag behind
                p.get("wing_l_2").zRot = Mth.sin(age * 1.1F - 0.9F) * 0.45F;
                p.get("body").xRot = 0.15F + Mth.sin(age * 0.2F) * 0.05F - 0.25F * atk;
                p.get("tail").xRot = 0.3F + Mth.sin(age * 0.3F) * 0.15F;
                p.get("tail_2").xRot = Mth.sin(age * 0.3F - 0.8F) * 0.2F;
                p.get("tail_3").xRot = Mth.sin(age * 0.3F - 1.6F) * 0.2F;
                for (String l : new String[] {"leg_fr", "leg_fl", "leg_br", "leg_bl"}) p.get(l).xRot = 0.6F + Mth.sin(age * 0.25F) * 0.06F;   // legs tucked in flight
                head.xRot += Mth.sin(age * 0.45F) * 0.05F;
                p.get("ear_r").yRot = 0.3F; p.get("ear_l").yRot = -0.3F;
            }
        }
    }

    private static float smooth(float x) { x = Mth.clamp(x, 0F, 1F); return x * x * (3F - 2F * x); }
    private void lerpLeg(String n, float target, float g) { ModelPart l = p.get(n); l.xRot = Mth.lerp(g, l.xRot, target); }
    /** The lower leg folds when the upper leg swings back, so the stride reads as an animal's and not a block's. */
    private void knee(String up) { ModelPart u = p.get(up), l = p.get(up + "_low"); if (l != null) l.xRot = Math.max(0F, -u.xRot) * 0.9F; }

    /** Diagonal-pair trot of four legs. */
    private void quad(float pos, float spd, float freq, float amp) {
        float a = Mth.cos(pos * freq) * amp * spd, b = Mth.cos(pos * freq + (float) Math.PI) * amp * spd;
        p.get("leg_fl").xRot = a; p.get("leg_br").xRot = a; p.get("leg_fr").xRot = b; p.get("leg_bl").xRot = b;
    }
}
