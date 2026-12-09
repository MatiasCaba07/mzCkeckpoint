package com.mzcheckpoint.client.cult;

import java.util.HashMap;
import java.util.Map;

import com.mzcheckpoint.cult.CultLayout;
import com.mzcheckpoint.cult.CultLayout.Cube;
import com.mzcheckpoint.cult.CultLayout.Part;
import com.mzcheckpoint.cult.CultRules;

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
 * Cuboid model of a Witch Cult follower, built from {@link CultLayout} (generated). Same construction as MabeastModel (rigid cubes moved by rotation, no mesh deformation).
 * UNVERIFIED APIs: as MabeastModel/EchidnaModel (EntityModel#setupAnim(S), resetPose, LivingEntityRenderState#walkAnimationPos/Speed/ageInTicks/xRot/yRot).
 */
public final class CultModel extends EntityModel<CultRenderer.State> {
    public enum Kind {
        COMMON("cultist", CultLayout.COMMON, CultLayout.COMMON_TEX_H, CultRules.Rank.COMMON, false),
        ADEPT("cultist_adept", CultLayout.ADEPT, CultLayout.ADEPT_TEX_H, CultRules.Rank.ADEPT, false),
        LEADER("cultist_leader", CultLayout.LEADER, CultLayout.LEADER_TEX_H, CultRules.Rank.LEADER, false),
        COMMON_F("cultist_female", CultLayout.COMMON_F, CultLayout.COMMON_F_TEX_H, CultRules.Rank.COMMON, true),
        ADEPT_F("cultist_adept_female", CultLayout.ADEPT_F, CultLayout.ADEPT_F_TEX_H, CultRules.Rank.ADEPT, true),
        LEADER_F("cultist_leader_female", CultLayout.LEADER_F, CultLayout.LEADER_F_TEX_H, CultRules.Rank.LEADER, true),
        CHAMPION("cultist_champion", CultLayout.CHAMPION, CultLayout.CHAMPION_TEX_H, CultRules.Rank.CHAMPION, false);
        public final String id; final Part[] parts; final int texH; final CultRules.Rank rank; final boolean female; public final ModelLayerLocation layer;
        Kind(String id, Part[] parts, int texH, CultRules.Rank rank, boolean female) {
            this.id = id; this.parts = parts; this.texH = texH; this.rank = rank; this.female = female;
            layer = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", id), "main");
        }
    }

    private final Kind kind;
    private final Map<String, ModelPart> p = new HashMap<>();

    public CultModel(ModelPart root, Kind kind) {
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
        Map<String, Part> byName = new HashMap<>();
        for (Part q : kind.parts) byName.put(q.name(), q);
        defs.put("", mesh.getRoot());
        for (Part q : kind.parts) {                                          // parents are declared before their children
            Part par = q.parent().isEmpty() ? null : byName.get(q.parent());
            CubeListBuilder cl = CubeListBuilder.create();
            for (Cube c : q.cubes()) cl.texOffs(c.u(), c.v()).addBox(c.x(), c.y(), c.z(), c.w(), c.h(), c.d());
            defs.put(q.name(), defs.get(q.parent()).addOrReplaceChild(q.name(), cl,
                PartPose.offset(q.px() - (par == null ? 0 : par.px()), q.py() - (par == null ? 0 : par.py()), q.pz() - (par == null ? 0 : par.pz()))));
        }
        return LayerDefinition.create(mesh, 64, kind.texH);
    }

    private ModelPart part(String n) { return p.get(n); }
    private void show(String n, boolean v) { ModelPart m = p.get(n); if (m != null) m.visible = v; }

    @Override
    public void setupAnim(CultRenderer.State s) {
        super.setupAnim(s);
        resetPose();
        float age = s.ageInTicks, pos = s.walkAnimationPos, spd = Math.min(1F, s.walkAnimationSpeed);
        ModelPart head = part("head"), ar = part("arm_r"), al = part("arm_l"), skirt = part("skirt"), body = part("body");
        head.yRot = Mth.clamp(s.yRot, -50F, 50F) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(s.xRot, -30F, 30F) * Mth.DEG_TO_RAD;
        float swing = Mth.cos(pos * 0.6662F) * 0.6F * spd;
        boolean champ = kind.rank == CultRules.Rank.CHAMPION;
        // the weapon in the right hand is a pure function of rank/sex/UUID, so it matches what the server equipped
        CultRules.Weapon w = CultRules.weaponOf(kind.rank, kind.female, s.bits);
        show("w_dagger", w == CultRules.Weapon.DAGGER);
        show("w_sword", w == CultRules.Weapon.SWORD);
        if (s.aggressive) {                                                  // arms forward, weapons levelled at the target
            ar.xRot = (champ ? -1.0F : -1.25F) + Mth.sin(age * 0.3F) * 0.05F; al.xRot = (champ ? -1.0F : -1.1F) - Mth.sin(age * 0.3F) * 0.05F;
            ar.zRot = champ ? 0.35F : 0.1F; al.zRot = champ ? -0.35F : -0.1F;
        } else {                                                             // idle: hands close to the robe, slow breathing; the champion keeps its blades crossed in front
            ar.xRot = (champ ? -0.7F : -0.35F) - swing * 0.5F; al.xRot = (champ ? -0.7F : -0.35F) + swing * 0.5F;
            ar.zRot = (champ ? -0.25F : 0.12F) + Mth.sin(age * 0.05F) * 0.02F; al.zRot = (champ ? 0.25F : -0.12F) - Mth.sin(age * 0.05F) * 0.02F;
        }
        skirt.xRot = Mth.cos(pos * 0.6662F) * 0.12F * spd;
        body.xRot = Mth.sin(age * 0.04F) * 0.01F + (s.aggressive ? 0.12F : 0F);
        ModelPart fr = part("flap_r"), fl = part("flap_l");
        if (fr != null) { float f = 0.5F + Math.abs(swing) * 0.5F + (s.aggressive ? 0.2F : 0F); fr.zRot = f; fl.zRot = -f; }
        if (part("blade_a") != null) { part("blade_a").zRot = 0.62F; part("blade_b").zRot = -0.62F; }
        if (part("cape") != null) part("cape").xRot = 0.06F + Math.abs(swing) * 0.4F;
        if (champ) {                                                         // the four extra (blue) arms: daggers raised in front, the rear pair spread wide
            float t = Mth.sin(age * 0.07F) * 0.06F;
            part("arm_r2").xRot = -1.0F + t; part("arm_l2").xRot = -1.0F - t; part("arm_r2").zRot = -0.2F; part("arm_l2").zRot = 0.2F;
            part("arm_r3").zRot = -1.15F - t; part("arm_l3").zRot = 1.15F + t; part("arm_r3").xRot = -0.2F; part("arm_l3").xRot = -0.2F;
        }
    }
}
