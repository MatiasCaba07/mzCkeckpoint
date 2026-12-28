package com.mzcheckpoint.client.anim;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometry of the spell effects and the unseen hand, from hahueuh 2.6.3 by NoiiLive (used with permission). */
public final class EffectModels {
    private EffectModels() { }

    private static final CubeDeformation NONE = new CubeDeformation(0.0F);

    private static void add(PartDefinition parent, String name, int u, int v, float x, float y, float z, float dx, float dy, float dz,
                            float px, float py, float pz) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, dx, dy, dz, NONE), PartPose.offset(px, py, pz));
    }

    public static ModelPart blackHole() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        add(root, "bone", 0, 48, -8, -8, -8, 16, 16, 16, 0, 16, 0);
        add(root, "bone2", 0, 0, -24, 0, -24, 48, 0, 48, 0, 16, 0);
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    public static ModelPart seal() {
        MeshDefinition mesh = new MeshDefinition();
        add(mesh.getRoot(), "bone", 0, 48, -8, -8, -8, 16, 16, 16, 0, 16, 0);
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }

    public static ModelPart ring() {
        MeshDefinition mesh = new MeshDefinition();
        add(mesh.getRoot(), "bb_main", 0, 0, -8, 0, -8, 16, 0, 16, 0, 24, 0);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    public static ModelPart spike() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("spike", CubeListBuilder.create()
                .texOffs(10, 11).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, NONE)
                .texOffs(10, 0).addBox(-2.5F, -8.0F, 0.0F, 5.0F, 11.0F, 0.0F, NONE)
                .texOffs(0, 0).addBox(0.0F, -8.0F, -2.5F, 0.0F, 11.0F, 5.0F, NONE), PartPose.offset(0.0F, 21.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }

    /** Tendril segment with the whole hand at its end. */
    public static ModelPart hand() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition tendril = mesh.getRoot().addOrReplaceChild("tendril",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -5.0F, 2.0F, 2.0F, 6.0F, NONE), PartPose.offset(0, 0, 0));
        PartDefinition hand = tendril.addOrReplaceChild("hand",
                CubeListBuilder.create().texOffs(0, 8).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 4.0F, 2.0F, NONE), PartPose.offset(0, -1, -5));
        add(hand, "index", 12, 13, -0.5F, -1, -3.5F, 1, 1, 4, 1.5F, -3, -1.5F);
        add(hand, "middle", 0, 14, -0.5F, -1, -3.5F, 1, 1, 4, 0.5F, -3, -1.5F);
        add(hand, "ring", 16, 0, -0.5F, -1, -3.5F, 1, 1, 4, -0.5F, -3, -1.5F);
        add(hand, "pinky", 10, 18, -0.5F, -1, -2.5F, 1, 1, 3, -1.5F, -3, -1.5F);
        add(hand, "thumb", 12, 8, 0, -0.5F, -3, 1, 1, 4, 2, 0.5F, -1);
        return LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }

    public static ModelPart tendril() {
        MeshDefinition mesh = new MeshDefinition();
        add(mesh.getRoot(), "tendril", 0, 0, -1, -1, -5, 2, 2, 6, 0, 0, 0);
        return LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }
}
