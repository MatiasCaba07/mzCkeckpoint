package com.mzcheckpoint.client.spirit;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import com.mzcheckpoint.client.anim.PuckAnimations;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.resources.Identifier;

/** Puck's model: geometry from hahueuh 2.6.3 by NoiiLive, used with the author's permission. */
public final class PuckModel extends EntityModel<SpiritRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "puck"), "main");

    private final KeyframeAnimation idleFly, flying, idleWalk, walking;
    private final ModelPart head;

    public PuckModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        idleFly = PuckAnimations.idle_fly.bake(root);
        flying = PuckAnimations.flying.bake(root);
        idleWalk = PuckAnimations.idle_walk.bake(root);
        walking = PuckAnimations.walking.bake(root);
    }

    @Override
    public void setupAnim(SpiritRenderState s) {
        super.setupAnim(s);
        head.yRot = s.yRot * (float) (Math.PI / 180);
        head.xRot = s.xRot * (float) (Math.PI / 180);
        KeyframeAnimation now = s.grounded ? (s.moving ? walking : idleWalk) : (s.moving ? flying : idleFly);
        now.apply(s.running, s.ageInTicks);
    }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition meshdefinition = new MeshDefinition();
      PartDefinition partdefinition = meshdefinition.getRoot();
      PartDefinition head = partdefinition.addOrReplaceChild(
         "head",
         CubeListBuilder.create()
            .texOffs(22, 0)
            .addBox(-2.0F, -4.0F, -2.5F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.1F))
            .texOffs(16, 31)
            .addBox(2.0F, -3.0F, -1.5F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F))
            .texOffs(0, 33)
            .addBox(-3.0F, -3.0F, -1.5F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F))
            .texOffs(30, 18)
            .addBox(-1.5F, -2.0F, -3.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 12.0F, 0.0F)
      );
      PartDefinition cube_r1 = head.addOrReplaceChild(
         "cube_r1",
         CubeListBuilder.create()
            .texOffs(18, 24)
            .addBox(0.5F, -1.0F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
            .texOffs(8, 31)
            .addBox(-1.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(2.5F, -3.75F, 0.5F, 0.0F, 0.0F, 0.7854F)
      );
      PartDefinition cube_r2 = head.addOrReplaceChild(
         "cube_r2",
         CubeListBuilder.create().texOffs(32, 21).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(-1.75F, -4.0F, 0.75F, -0.8375F, 0.639F, -1.165F)
      );
      PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 12.0F, 0.0F));
      PartDefinition cube_r3 = body.addOrReplaceChild(
         "cube_r3",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-1.5F, -4.0F, -8.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
            .texOffs(22, 21)
            .addBox(-1.5F, -3.0F, -8.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.5F)),
         PartPose.offsetAndRotation(0.0F, 8.0F, -2.25F, -1.5708F, 0.0F, 0.0F)
      );
      PartDefinition cube_r4 = body.addOrReplaceChild(
         "cube_r4",
         CubeListBuilder.create().texOffs(0, 24).addBox(-1.5F, -3.0F, -8.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.5F)),
         PartPose.offsetAndRotation(0.0F, 11.0F, -2.25F, -1.5708F, 0.0F, 0.0F)
      );
      PartDefinition strap = body.addOrReplaceChild("strap", CubeListBuilder.create(), PartPose.offset(1.5F, 4.75F, -0.5F));
      PartDefinition cube_r5 = strap.addOrReplaceChild(
         "cube_r5",
         CubeListBuilder.create().texOffs(0, 12).addBox(-1.5F, -4.0F, -8.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(0.25F)),
         PartPose.offsetAndRotation(-1.5F, 3.25F, -1.75F, -1.5708F, 0.0F, 0.0F)
      );
      PartDefinition pouch = strap.addOrReplaceChild("pouch", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition cube_r6 = pouch.addOrReplaceChild(
         "cube_r6",
         CubeListBuilder.create().texOffs(22, 8).addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(0.5F, 1.0F, 0.0F, -1.6374F, 0.2079F, -0.3124F)
      );
      PartDefinition tail_1 = body.addOrReplaceChild(
         "tail_1",
         CubeListBuilder.create().texOffs(0, 29).addBox(-0.5F, -0.5F, -0.25F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 7.0F, 1.75F)
      );
      PartDefinition tail_2 = tail_1.addOrReplaceChild(
         "tail_2",
         CubeListBuilder.create().texOffs(30, 14).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 0.0F, 2.75F)
      );
      PartDefinition tail_3 = tail_2.addOrReplaceChild(
         "tail_3",
         CubeListBuilder.create().texOffs(30, 26).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 0.0F, 3.0F)
      );
      PartDefinition left_arm = partdefinition.addOrReplaceChild(
         "left_arm",
         CubeListBuilder.create().texOffs(18, 26).addBox(-0.5F, -1.0F, -1.0F, 1.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
         PartPose.offset(2.0F, 13.0F, -0.25F)
      );
      PartDefinition right_arm = partdefinition.addOrReplaceChild(
         "right_arm",
         CubeListBuilder.create().texOffs(24, 26).addBox(-0.5F, -1.0F, -1.0F, 1.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
         PartPose.offset(-2.0F, 13.0F, -0.25F)
      );
      PartDefinition left_leg = partdefinition.addOrReplaceChild(
         "left_leg",
         CubeListBuilder.create()
            .texOffs(22, 14)
            .addBox(0.0F, -0.75F, -1.5F, 1.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
            .texOffs(30, 30)
            .addBox(0.0F, 3.25F, -0.5F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
         PartPose.offset(1.25F, 17.75F, -0.25F)
      );
      PartDefinition right_leg = partdefinition.addOrReplaceChild(
         "right_leg",
         CubeListBuilder.create()
            .texOffs(10, 24)
            .addBox(-1.0F, -0.75F, -1.5F, 1.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
            .texOffs(32, 8)
            .addBox(-1.0F, 3.25F, -0.5F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
         PartPose.offset(-1.25F, 17.75F, -0.25F)
      );
      return LayerDefinition.create(meshdefinition, 64, 64);
   }
}
