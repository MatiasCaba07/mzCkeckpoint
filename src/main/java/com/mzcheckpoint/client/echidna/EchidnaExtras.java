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
            .texOffs(64, 0).addBox(-4.0000F, -9.0000F, -4.0000F, 8.0000F, 1.0000F, 8.0000F, new CubeDeformation(0.0000F))
            .texOffs(96, 0).addBox(-5.0000F, -8.0000F, -2.5000F, 1.0000F, 12.0000F, 6.0000F, new CubeDeformation(0.0000F))
            .texOffs(110, 0).addBox(4.0000F, -8.0000F, -2.5000F, 1.0000F, 12.0000F, 6.0000F, new CubeDeformation(0.0000F))
            .texOffs(124, 0).addBox(-4.6000F, -8.0000F, -5.0000F, 1.0000F, 12.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(64, 18).addBox(3.6000F, -8.0000F, -5.0000F, 1.0000F, 12.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(68, 18).addBox(-4.0000F, -9.0000F, -5.0000F, 2.0000F, 3.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(74, 18).addBox(-2.0000F, -9.0000F, -5.0000F, 2.0000F, 2.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(80, 18).addBox(0.0000F, -9.0000F, -5.0000F, 2.0000F, 2.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(86, 18).addBox(2.0000F, -9.0000F, -5.0000F, 2.0000F, 3.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(92, 18).addBox(5.0000F, -8.0000F, -2.5000F, 1.0000F, 3.0000F, 2.0000F, new CubeDeformation(0.0000F))
            .texOffs(98, 18).addBox(5.0000F, -8.0000F, 0.5000F, 1.0000F, 3.0000F, 2.0000F, new CubeDeformation(0.0000F))
            .texOffs(104, 18).addBox(5.1000F, -7.0000F, -0.5000F, 1.0000F, 1.0000F, 1.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("x_hair_long", CubeListBuilder.create()
            .texOffs(108, 18).addBox(-3.5000F, -6.0000F, 2.6000F, 2.0000F, 9.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(114, 18).addBox(-1.0000F, -6.0000F, 2.6000F, 2.0000F, 11.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(120, 18).addBox(1.5000F, -6.0000F, 2.6000F, 2.0000F, 8.0000F, 1.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("x_chest", CubeListBuilder.create()
            .texOffs(64, 31).addBox(-4.0000F, -5.0000F, -3.0000F, 8.0000F, 4.0000F, 3.0000F, new CubeDeformation(0.2500F)), PartPose.offsetAndRotation(0.0000F, -5.0000F, -2.0700F, -0.3927F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("x_collar", CubeListBuilder.create()
            .texOffs(86, 31).addBox(-2.0000F, -12.0000F, -2.8000F, 4.0000F, 1.0000F, 1.0000F, new CubeDeformation(0.0000F))
            .texOffs(96, 31).addBox(-0.5000F, -11.0000F, -3.4000F, 1.0000F, 1.0000F, 1.0000F, new CubeDeformation(0.0000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("x_skirt", CubeListBuilder.create()
            .texOffs(100, 31).addBox(-4.0000F, -1.0000F, -2.0000F, 8.0000F, 4.0000F, 4.0000F, new CubeDeformation(0.3000F))
            .texOffs(64, 39).addBox(-4.0000F, 3.0000F, -2.0000F, 8.0000F, 4.0000F, 4.0000F, new CubeDeformation(0.5000F))
            .texOffs(88, 39).addBox(-4.5000F, 7.0000F, -2.5000F, 9.0000F, 4.0000F, 5.0000F, new CubeDeformation(0.2000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        armR.addOrReplaceChild("x_sleeve_right", CubeListBuilder.create()
            .texOffs(64, 48).addBox(-2.0000F, 6.0000F, -2.0000F, 3.0000F, 3.0000F, 4.0000F, new CubeDeformation(0.4000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        armL.addOrReplaceChild("x_sleeve_left", CubeListBuilder.create()
            .texOffs(78, 48).addBox(-1.0000F, 6.0000F, -2.0000F, 3.0000F, 3.0000F, 4.0000F, new CubeDeformation(0.4000F)), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
    }
}
