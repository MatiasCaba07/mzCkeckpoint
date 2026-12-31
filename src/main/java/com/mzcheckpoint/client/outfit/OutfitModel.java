package com.mzcheckpoint.client.outfit;

import java.util.HashMap;
import java.util.Map;

import com.mzcheckpoint.outfit.OutfitItems;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * 3D model of one outfit set: a HumanoidModel (so the vanilla poses, sneaking, arm swing, etc. come for free) whose parts hold the original boxes. Which parts show depends on the pieces
 * worn (read from the render state). Shoes are extra root parts that copy the pose of the legs.
 */
final class OutfitModel extends HumanoidModel<HumanoidRenderState> {
    private final int set;
    private final ModelPart leftShoe, rightShoe;
    /** Model of the character wearing the outfit; set by OutfitLayer. Its pose is copied, so the outfit moves exactly like the body. */
    HumanoidModel<HumanoidRenderState> wearer;

    OutfitModel(ModelPart root, int set) {
        super(root);
        this.set = set;
        this.leftShoe = root.hasChild("left_shoe") ? root.getChild("left_shoe") : null;
        this.rightShoe = root.hasChild("right_shoe") ? root.getChild("right_shoe") : null;
    }

    static ModelLayerLocation layer(int set) { return new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "outfit_" + name(set)), "main"); }
    static String name(int set) { return switch (set) { case OutfitItems.MAID -> "maid"; case OutfitItems.EMILIA -> "emilia"; default -> "reinhard"; }; }
    static OutfitLayouts.Part[] layout(int set) { return switch (set) { case OutfitItems.MAID -> OutfitLayouts.MAID; case OutfitItems.EMILIA -> OutfitLayouts.EMILIA; default -> OutfitLayouts.REINHARD; }; }

    static LayerDefinition createLayer(int set) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Map<String, PartDefinition> defs = new HashMap<>();
        defs.put("", root);
        for (OutfitLayouts.Part q : layout(set)) {                          // parents come before their children
            CubeListBuilder cl = CubeListBuilder.create();
            for (OutfitLayouts.Cube c : q.cubes()) cl.texOffs(c.u(), c.v()).mirror(c.mirror()).addBox(c.x(), c.y(), c.z(), c.w(), c.h(), c.d(), new CubeDeformation(c.g()));
            defs.put(q.name(), defs.get(q.parent()).addOrReplaceChild(q.name(), cl, PartPose.offsetAndRotation(q.px(), q.py(), q.pz(), q.rx(), q.ry(), q.rz())));
        }
        for (String n : new String[] {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"})   // HumanoidModel needs all of them
            if (!defs.containsKey(n)) defs.put(n, root.addOrReplaceChild(n, CubeListBuilder.create(), PartPose.ZERO));
        // 1.21.11: the hat is a child of the head, not of the root (otherwise "Can't find part hat" breaks the whole resource reload)
        if (!defs.containsKey("hat")) defs.get("head").addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, OutfitLayouts.TEX, OutfitLayouts.TEX);
    }

    private boolean worn(int slot, ItemStack s) { return !s.isEmpty() && OutfitItems.PIECES[set][slot] != null && s.getItem() == OutfitItems.PIECES[set][slot]; }

    /** True when the player wears at least one piece of this set. */
    boolean any(HumanoidRenderState s) { return worn(0, s.headEquipment) || worn(1, s.chestEquipment) || worn(2, s.legsEquipment) || worn(3, s.feetEquipment); }

    @Override
    public void setupAnim(HumanoidRenderState s) {
        super.setupAnim(s);
        if (wearer != null) {                                               // same pose as the body, including animations added to the body by mixins or other mods
            wearer.setupAnim(s);
            this.root().loadPose(wearer.root().storePose());
            this.head.loadPose(wearer.head.storePose());
            this.body.loadPose(wearer.body.storePose());
            this.rightArm.loadPose(wearer.rightArm.storePose());
            this.leftArm.loadPose(wearer.leftArm.storePose());
            this.rightLeg.loadPose(wearer.rightLeg.storePose());
            this.leftLeg.loadPose(wearer.leftLeg.storePose());
        }
        boolean head = worn(0, s.headEquipment), chest = worn(1, s.chestEquipment), legs = worn(2, s.legsEquipment), feet = worn(3, s.feetEquipment);
        this.head.visible = head; this.hat.visible = false;
        this.body.visible = chest;
        this.leftArm.visible = chest && (wearer == null || wearer.leftArm.visible);       // a lost limb draws no armor
        this.rightArm.visible = chest && (wearer == null || wearer.rightArm.visible);
        // Emilia has no shoes: her boots are the legs of the outfit; the others have separate shoe parts
        boolean legsAreBoots = set == OutfitItems.EMILIA;
        boolean showLegs = legsAreBoots ? feet : legs;
        this.leftLeg.visible = showLegs && (wearer == null || wearer.leftLeg.visible);
        this.rightLeg.visible = showLegs && (wearer == null || wearer.rightLeg.visible);
        if (leftShoe != null) { leftShoe.loadPose(this.leftLeg.storePose()); leftShoe.visible = feet && (wearer == null || wearer.leftLeg.visible); }
        if (rightShoe != null) { rightShoe.loadPose(this.rightLeg.storePose()); rightShoe.visible = feet && (wearer == null || wearer.rightLeg.visible); }
    }
}
