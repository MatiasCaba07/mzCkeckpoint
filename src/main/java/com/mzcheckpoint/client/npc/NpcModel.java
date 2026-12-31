package com.mzcheckpoint.client.npc;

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

/** Model of one character NPC, built from {@link NpcLayouts}. Animation = the one of the original mod: head follows the look, arms and legs swing with the walk. */
final class NpcModel extends EntityModel<NpcRenderer.State> {
    private final Map<String, ModelPart> p = new HashMap<>();

    NpcModel(ModelPart root, NpcLayouts.Part[] layout) {
        super(root);
        for (NpcLayouts.Part q : layout) p.put(q.name(), find(root, layout, q.name()));
    }

    static ModelLayerLocation layer(String key) { return new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "npc_" + key), "main"); }

    /** Los que no tienen modelo propio usan la distribución estándar de una skin. */
    static NpcLayouts.Part[] parts(String key) {
        if (key.equals("roswaal")) return RoswaalLayout.PARTS;
        if (key.equals("rom")) return RomLayout.PARTS;
        if (SkinnedLayouts.ALL.containsKey(key)) return SkinnedLayouts.ALL.get(key);       // skin propia + volumen (tools/npc/skins_3d.py)
        NpcLayouts.Part[] base = NpcLayouts.ALL.getOrDefault(key, SkinLayout.PARTS), extra = NpcExtras.ALL.get(key);
        if (extra == null) return base;
        NpcLayouts.Part[] all = java.util.Arrays.copyOf(base, base.length + extra.length);     // el modelo de siempre + volumen en 3D
        System.arraycopy(extra, 0, all, base.length, extra.length);
        return all;
    }

    private static ModelPart find(ModelPart r, NpcLayouts.Part[] layout, String name) {
        String parent = "";
        for (NpcLayouts.Part q : layout) if (q.name().equals(name)) parent = q.parent();
        return parent.isEmpty() ? r.getChild(name) : find(r, layout, parent).getChild(name);
    }

    static LayerDefinition createLayer(String key) {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> defs = new HashMap<>();
        defs.put("", mesh.getRoot());
        for (NpcLayouts.Part q : parts(key)) {              // parents come before their children
            CubeListBuilder cl = CubeListBuilder.create();
            for (NpcLayouts.Cube c : q.cubes()) cl.texOffs(c.u(), c.v()).mirror(c.mirror()).addBox(c.x(), c.y(), c.z(), c.w(), c.h(), c.d(), new CubeDeformation(c.g()));
            defs.put(q.name(), defs.get(q.parent()).addOrReplaceChild(q.name(), cl, PartPose.offsetAndRotation(q.px(), q.py(), q.pz(), q.rx(), q.ry(), q.rz())));
        }
        int tex = key.equals("roswaal") ? RoswaalLayout.TEX : key.equals("rom") ? RomLayout.TEX : SkinnedLayouts.ALL.containsKey(key) ? SkinnedLayouts.TEX : NpcExtras.ALL.containsKey(key) ? NpcExtras.TEX : NpcLayouts.ALL.containsKey(key) ? NpcLayouts.TEX : SkinLayout.TEX;
        return LayerDefinition.create(mesh, tex, tex);
    }

    @Override
    public void setupAnim(NpcRenderer.State s) {
        super.setupAnim(s);
        ModelPart head = p.get("head");
        if (head != null) { head.yRot = s.yRot * Mth.DEG_TO_RAD; head.xRot = s.xRot * Mth.DEG_TO_RAD; }
        float pos = s.walkAnimationPos, amt = Math.min(1F, s.walkAnimationSpeed);
        set("right_arm", Mth.cos(pos * 0.6662F + Mth.PI) * amt);
        set("left_arm", Mth.cos(pos * 0.6662F) * amt);
        set("left_leg", -Mth.cos(pos) * amt);
        set("right_leg", Mth.cos(pos) * amt);
        if (s.riding) {                                   // seated: legs forward and a little open, arms forward (as the vanilla riding pose)
            set("right_arm", -0.63F); set("left_arm", -0.63F);
            set("right_leg", -1.4F); set("left_leg", -1.4F);
            ModelPart rl = p.get("right_leg"), ll = p.get("left_leg");
            if (rl != null) { rl.yRot = 0.31F; rl.zRot = 0.08F; }
            if (ll != null) { ll.yRot = -0.31F; ll.zRot = -0.08F; }
        }
    }

    private void set(String name, float xRot) { ModelPart m = p.get(name); if (m != null) m.xRot = xRot; }
}
