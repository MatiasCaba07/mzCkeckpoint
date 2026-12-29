package com.mzcheckpoint.client.echidna;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERADO por tools/npc/chicas_3d.py (no editar a mano): piezas en 3D de Echidna. */
final class EchidnaExtras {
    private EchidnaExtras() {}

    static void add(PartDefinition body, PartDefinition head, PartDefinition armR, PartDefinition armL) {
        head.addOrReplaceChild("x_head", CubeListBuilder.create()
            .texOffs(64, 0).addBox(-4.5000F, -9.5000F, -4.5000F, 9.0000F, 1.0000F, 9.0000F, new CubeDeformation(0.0000F))
            .texOffs(100, 0).addBox(-3.5000F, -10.5000F, -3.5000F, 7.0000F, 1.0000F, 7.0000F, new CubeDeformation(0.0000F))
            .texOffs(64, 10).addBox(-5.5000F, -8.5000F, -3.5000F, 1.0000F, 13.0000F, 7.0000F, new CubeDeformation(0.0000F))
            .texOffs(80, 10).addBox(4.5000F, -8.5000F, -3.5000F, 1.0000F, 13.0000F, 7.0000F, new CubeDeformation(0.0000F))
            .texOffs(96, 10).addBox(-5.0000F, -8.0000F, -5.5000F, 1.0000F, 14.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(100, 10).addBox(4.0000F, -8.0000F, -5.5000F, 1.0000F, 14.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(104, 10).addBox(-4.0000F, -9.0000F, -5.5000F, 2.0000F, 3.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(110, 10).addBox(-2.0000F, -9.0000F, -5.5000F, 2.0000F, 2.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(116, 10).addBox(0.0000F, -9.0000F, -5.5000F, 2.0000F, 2.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(122, 10).addBox(2.0000F, -9.0000F, -5.5000F, 2.0000F, 3.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(64, 30).addBox(5.5000F, -8.0000F, -3.0000F, 1.0000F, 3.0000F, 2.0000F, new CubeDeformation(0.0000F))
            .texOffs(70, 30).addBox(5.5000F, -8.0000F, 0.0000F, 1.0000F, 3.0000F, 2.0000F, new CubeDeformation(0.0000F))
            .texOffs(76, 30).addBox(5.6000F, -7.0000F, -1.0000F, 1.0000F, 1.0000F, 1.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("x_hair_long", CubeListBuilder.create()
            .texOffs(80, 30).addBox(-4.5000F, -6.0000F, 2.7000F, 3.0000F, 9.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(88, 30).addBox(-1.5000F, -6.0000F, 2.7000F, 3.0000F, 11.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(96, 30).addBox(1.5000F, -6.0000F, 2.7000F, 3.0000F, 8.0000F, 1.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("x_chest", CubeListBuilder.create()
            .texOffs(104, 30).addBox(-4.0000F, -5.0000F, -2.0000F, 8.0000F, 4.0000F, 2.0000F, new CubeDeformation(0.2600F)), PartPose.offsetAndRotation(0.0000F, -6.6000F, -2.0700F, -0.3927F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("x_collar", CubeListBuilder.create()
            .texOffs(64, 42).addBox(-2.0000F, -12.0000F, -3.0000F, 4.0000F, 1.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(74, 42).addBox(-0.5000F, -11.0000F, -4.2000F, 1.0000F, 1.0000F, 1.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("x_skirt", CubeListBuilder.create()
            .texOffs(78, 42).addBox(-4.5000F, -1.0000F, -2.5000F, 9.0000F, 4.0000F, 5.0000F, new CubeDeformation(0.1000F))
            .texOffs(64, 51).addBox(-5.0000F, 3.0000F, -3.0000F, 10.0000F, 4.0000F, 6.0000F, new CubeDeformation(0.1000F))
            .texOffs(64, 61).addBox(-5.5000F, 7.0000F, -3.5000F, 11.0000F, 3.0000F, 7.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        armR.addOrReplaceChild("x_sleeve_right", CubeListBuilder.create()
            .texOffs(100, 61).addBox(-3.0000F, 5.0000F, -3.0000F, 5.0000F, 4.0000F, 6.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        armL.addOrReplaceChild("x_sleeve_left", CubeListBuilder.create()
            .texOffs(64, 71).addBox(-2.0000F, 5.0000F, -3.0000F, 5.0000F, 4.0000F, 6.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
    }
}
