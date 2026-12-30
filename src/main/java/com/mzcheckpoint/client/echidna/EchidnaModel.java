package com.mzcheckpoint.client.echidna;

import java.util.HashMap;
import java.util.Map;

import com.mzcheckpoint.echidna.EchidnaEntity;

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
 * Echidna's model: the classic Minecraft humanoid (Alex/"slim" proportions: 3-px arms) built only from cuboids, textured with her 64x64 skin at its
 * standard UV layout (head 0,0 / hat 32,0 / body 16,16 / jacket 16,32 / R arm 40,16 / sleeve 40,32 / L arm 32,48 / sleeve 48,48 / R leg 0,16 / pants 0,32 / L leg 16,48 / pants 0,48).
 * echidna_3d.png is 128x128: the old 64x96 sheet at the top left (extra 3D parts to its right); there the skin sits untouched in the top 64 rows; below it are the 5 face tiles, the back-hair box (pixels copied from the torso-back layer and erased there) (expressions, copies of the skin's face with a few pixels changed)
 * and flat colours for the cup and the teapot. Everything moves by rotating rigid cuboids (no deformation). Poses/gestures live in {@link #setupAnim}.
 * Hierarchy: root -> body (pivot at the hips, so leaning bends the torso only) -> head, arm_r, arm_l; root -> leg_r, leg_l; arm_r -> cup, pot.
 * UNVERIFIED APIs (1.21.11): EntityModel(ModelPart), EntityModel#setupAnim(S), Model#resetPose(), ModelPart#getChild/visible/xRot..., LayerDefinition.create(mesh,w,h),
 * ModelLayerLocation(Identifier,String), PartPose.offset, CubeListBuilder#texOffs/addBox(float x6 + CubeDeformation).
 */
public final class EchidnaModel extends EntityModel<EchidnaRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("mzcheckpoint", "echidna"), "main");
    static final int TEX_W = 128, TEX_H = 128, FACES = 5;

    private final ModelPart skirt, body, head, hairLow, armR, armL, legR, legL, cup, pot;
    private final ModelPart[] faces = new ModelPart[FACES];

    public EchidnaModel(ModelPart root) {
        super(root);
        body = root.getChild("body"); head = body.getChild("head"); hairLow = body.getChild("hair_low");
        armR = body.getChild("arm_r"); armL = body.getChild("arm_l");
        legR = root.getChild("leg_r"); legL = root.getChild("leg_l");
        cup = armR.getChild("cup"); pot = armR.getChild("pot");
        skirt = body.getChild("x_skirt");
        for (int i = 0; i < FACES; i++) faces[i] = head.getChild("face" + i);
    }

    private static final CubeDeformation OUT = new CubeDeformation(0.25F);

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(16, 16).addBox(-4F, -12F, -2F, 8F, 12F, 4F)
            .texOffs(16, 32).addBox(-4F, -12F, -2F, 8F, 12F, 4F, OUT), PartPose.offset(0F, 12F, 0F));         // pivot = hips
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F)
            .texOffs(32, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.5F)), PartPose.offset(0F, -12F, 0F));
        for (int i = 0; i < FACES; i++)                                                                        // flat 8x8 tile just in front of the face
            head.addOrReplaceChild("face" + i, CubeListBuilder.create().texOffs(8 * i, 64).addBox(-4F, -8F, -4F, 8F, 8F, 0F, new CubeDeformation(0.01F)), PartPose.ZERO);
        // Back hair in two pieces (it used to be ONE 8x12 panel child of the head that hung 6 px below the neck pivot: when the head turned it swung out under the chin like a second head).
        head.addOrReplaceChild("hair_top", CubeListBuilder.create().texOffs(0, 80).addBox(-4F, -6F, 4.6F, 8F, 6F, 1F), PartPose.ZERO);              // above the neck: rigid with the head
        body.addOrReplaceChild("hair_low", CubeListBuilder.create().texOffs(0, 86).addBox(-4F, 0F, 2.4F, 8F, 6F, 1F), PartPose.offset(0F, -12F, 0F)); // below the neck: hangs behind the torso, follows the head only partly
        PartDefinition ar = body.addOrReplaceChild("arm_r", CubeListBuilder.create()
            .texOffs(40, 16).addBox(-2F, -2F, -2F, 3F, 12F, 4F)
            .texOffs(40, 32).addBox(-2F, -2F, -2F, 3F, 12F, 4F, OUT), PartPose.offset(-5F, -9.5F, 0F));
        PartDefinition al = body.addOrReplaceChild("arm_l", CubeListBuilder.create()
            .texOffs(32, 48).addBox(-1F, -2F, -2F, 3F, 12F, 4F)
            .texOffs(48, 48).addBox(-1F, -2F, -2F, 3F, 12F, 4F, OUT), PartPose.offset(5F, -9.5F, 0F));
        ar.addOrReplaceChild("cup", CubeListBuilder.create().texOffs(40, 64).addBox(-1.5F, -1.5F, -1.5F, 3F, 3F, 3F), PartPose.offset(-0.5F, 10F, 0F));
        ar.addOrReplaceChild("pot", CubeListBuilder.create().texOffs(40, 72).addBox(-2F, -2F, -1.5F, 4F, 4F, 3F), PartPose.offset(-0.5F, 10F, 0F));
        root.addOrReplaceChild("leg_r", CubeListBuilder.create()
            .texOffs(0, 16).addBox(-2F, 0F, -2F, 4F, 12F, 4F)
            .texOffs(0, 32).addBox(-2F, 0F, -2F, 4F, 12F, 4F, OUT), PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("leg_l", CubeListBuilder.create()
            .texOffs(16, 48).addBox(-2F, 0F, -2F, 4F, 12F, 4F)
            .texOffs(0, 48).addBox(-2F, 0F, -2F, 4F, 12F, 4F, OUT), PartPose.offset(1.9F, 12F, 0F));
        EchidnaExtras.add(body, head, ar, al);   // volumen en 3D (tools/npc/chicas_3d.py)
        return LayerDefinition.create(mesh, TEX_W, TEX_H);
    }

    private static float env(float t, float len) { return Mth.sin((float) Math.PI * Mth.clamp(t / len, 0F, 1F)); }

    @Override
    public void setupAnim(EchidnaRenderer.State s) {
        super.setupAnim(s);
        resetPose();
        float age = s.ageInTicks, t = s.gestureTicks;
        boolean sit = s.sitting;
        skirt.visible = !sit;                                          // sentada, la falda rigida atravesaria las piernas
        for (int i = 0; i < FACES; i++) faces[i].visible = i == faceIndex(s);
        cup.visible = s.cup && s.gesture != EchidnaEntity.G_POUR;
        pot.visible = s.gesture == EchidnaEntity.G_POUR;

        float breath = Mth.sin(age * 0.07F);
        body.xRot = breath * 0.012F;
        head.yRot = Mth.clamp(s.yRot, -70F, 70F) * Mth.DEG_TO_RAD * 0.9F;
        head.xRot = Mth.clamp(s.xRot, -35F, 35F) * Mth.DEG_TO_RAD * 0.8F + breath * 0.01F;
        head.zRot = Mth.sin(age * 0.031F) * 0.025F;
        hairLow.yRot = head.yRot * 0.35F;                             // the lower hair trails the head turn instead of swinging with it                   // a barely-there tilt of curiosity

        if (sit) {                                                    // vanilla "riding" legs; hands forward, right one holding the cup
            legR.xRot = -1.4137F; legR.yRot = 0.314F; legR.zRot = 0.0785F;
            legL.xRot = -1.4137F; legL.yRot = -0.314F; legL.zRot = -0.0785F;
            armR.xRot = -0.95F; armR.yRot = -0.35F;
            armL.xRot = -0.85F; armL.yRot = 0.35F;
        } else {
            armR.zRot = 0.1F + breath * 0.02F; armL.zRot = -0.1F - breath * 0.02F;
        }
        float e;
        switch (s.gesture) {
            case EchidnaEntity.G_WAVE -> {
                e = env(t, 60);
                armR.xRot = Mth.lerp(e, armR.xRot, -0.3F); armR.yRot = Mth.lerp(e, armR.yRot, 0F);
                armR.zRot = Mth.lerp(e, armR.zRot, 2.3F) + e * Mth.sin(t * 0.55F) * 0.25F;
            }
            case EchidnaEntity.G_SIP -> {
                e = env(t, 50);
                armR.xRot = Mth.lerp(e, armR.xRot, -2.2F); armR.yRot = Mth.lerp(e, armR.yRot, -0.5F);
                head.xRot += 0.12F * e;
            }
            case EchidnaEntity.G_THINK -> {
                e = Mth.clamp(t / 12F, 0F, 1F) * (1F - Mth.clamp((t - 45F) / 12F, 0F, 1F));
                armR.xRot = Mth.lerp(e, armR.xRot, -2.0F); armR.yRot = Mth.lerp(e, armR.yRot, -0.6F);
                head.zRot += 0.09F * e; head.xRot += 0.05F * e;
            }
            case EchidnaEntity.G_LEAN -> { e = env(t, 40); body.xRot += 0.22F * e; head.xRot -= 0.1F * e; }
            case EchidnaEntity.G_NOD -> { e = env(t, 14); head.xRot += 0.35F * e; }
            case EchidnaEntity.G_REACH -> {                           // Garden exit: leans in over the table, right arm out toward the player's chest
                e = Mth.clamp(t / 16F, 0F, 1F) * (1F - Mth.clamp((t - 52F) / 16F, 0F, 1F));
                e = e * e * (3F - 2F * e);
                body.xRot += 0.34F * e; head.xRot -= 0.12F * e;
                armR.xRot = Mth.lerp(e, armR.xRot, -1.62F); armR.yRot = Mth.lerp(e, armR.yRot, -0.12F);
                armL.xRot = Mth.lerp(e, armL.xRot, -0.55F);
            }
            case EchidnaEntity.G_CURTSY -> {                          // seated: the torso bows, both hands lift as if holding a skirt
                e = env(t, 50);
                body.xRot += 0.55F * e; head.xRot += 0.18F * e;
                armR.zRot += 0.45F * e; armL.zRot -= 0.45F * e;
                armR.xRot = Mth.lerp(e, armR.xRot, -0.5F); armL.xRot = Mth.lerp(e, armL.xRot, -0.5F);
            }
            case EchidnaEntity.G_POUR -> {
                e = env(t, 60);
                armR.xRot = Mth.lerp(e, armR.xRot, -1.35F);
                body.xRot += 0.08F * e; head.xRot += 0.15F * e;
            }
            default -> { }
        }
        // the cup / teapot stay upright whatever the arm does (the teapot tips while pouring)
        cup.xRot = -armR.xRot;
        pot.xRot = -armR.xRot + (s.gesture == EchidnaEntity.G_POUR ? 0.5F * Mth.sin(Mth.clamp((t - 15F) / 30F, 0F, 1F) * (float) Math.PI) : 0F);
    }

    /** Expression = face tile (0 smile, 1 open, 2 content/closed, 3 curious, 4 enigmatic); she blinks every ~4 s with the closed-eyes tile. */
    static int faceIndex(EchidnaRenderer.State s) {
        int cycle = (int) (s.ageInTicks + s.entityId * 37) % 90;
        return cycle < 4 && s.expr != EchidnaEntity.EXPR_CONTENT ? EchidnaEntity.EXPR_CONTENT : s.expr;
    }
}
