package com.mzcheckpoint.client.leviathan;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.leviathan.LeviathanLayout;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renderer for {@link LeviathanEntity}: scales the model by {@link LeviathanLayout#SCALE} (units are 1/16 block), pitches/banks the whole body around its centre
 * (the vanilla renderer only pitches the head). UNVERIFIED APIs (1.21.11 render-state renderers): LivingEntityRenderer(Context,M,float), createRenderState(),
 * extractRenderState(T,S,float), getTextureLocation(S), scale(S,PoseStack), setupRotations(S,PoseStack,float,float), LivingEntityRenderState#xRot/ageInTicks.
 * The signs of the pitch and bank rotations are derived from the vanilla frame (elytra uses -90 - xRot) and MUST be checked in game (if the nose or the roll goes the wrong way, flip the sign).
 */
public final class LeviathanRenderer extends LivingEntityRenderer<LeviathanEntity, LeviathanRenderer.State, LeviathanModel> {
    /** The 40-block model is far larger than the hitbox: never frustum-cull it by the hitbox. */
    @Override
    public boolean shouldRender(LeviathanEntity e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return true; }

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/leviathan.png");

    public static final class State extends LivingEntityRenderState {
        public float mouth, bank, speed, hurt, reveal = 1F;
        public int wound;     // 0 = healthy texture, 1 = damaged texture (stage 4: 100-60% only; bloody/dying are reserved for stages 5+)
    }

    public LeviathanRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new LeviathanModel(ctx.bakeLayer(LeviathanModel.LAYER)), 0.0F);   // no blob shadow: it flies
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(LeviathanEntity e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.mouth = e.mouth();
        s.reveal = e.reveal();
        s.bank = Mth.lerp(partialTick, e.bankO, e.bank);
        s.speed = e.speedBpt;
        float hp = e.getHealth() / e.getMaxHealth();
        s.wound = hp <= 0.08F ? 3 : hp <= 0.305F ? 2 : hp <= 0.8F ? 1 : 0;      // 1 damaged, 2 bloody (30% and below: lost an eye), 3 dying (final phase)     // from synced health, so it persists across states/reloads
        s.hurt = e.hurtTime > 0 ? e.hurtTime / 10.0F : 0F;      // short flinch on each hit (hurtTime is replayed on the client by the hurt event)
    }

    @Override
    protected void scale(State s, PoseStack ps) { ps.scale(LeviathanLayout.SCALE, LeviathanLayout.SCALE, LeviathanLayout.SCALE); }

    @Override
    protected void setupRotations(State s, PoseStack ps, float bodyRot, float scale) {
        super.setupRotations(s, ps, bodyRot, scale);
        ps.translate(0.0F, -4.4F, 0.0F);                         // the model's belly is 4.4 blocks above its feet line: lower it so it sits on the bottom of the hitbox
        ps.translate(0.0F, LeviathanLayout.CENTER_BLOCKS, 0.0F);   // rotate around the body centre (half the model height above its lowest point), not around the feet
        ps.mulPose(Axis.XP.rotationDegrees(-s.xRot));             // body pitch: in this frame the front is -z, so a NEGATIVE x rotation drops the nose (entity pitch > 0 = looking down)
        ps.mulPose(Axis.ZP.rotationDegrees(-s.bank));             // banking: yaw increasing = right turn; right side (+x here) must go DOWN => negative z rotation
        ps.translate(0.0F, -LeviathanLayout.CENTER_BLOCKS, 0.0F);
    }

    private static final Identifier TEXTURE_BLOODY = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/leviathan_bloody.png"), TEXTURE_DYING = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/leviathan_dying.png");
    private static final Identifier TEXTURE_DAMAGED = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/leviathan_damaged.png");

    @Override public Identifier getTextureLocation(State s) { return s.wound >= 3 ? TEXTURE_DYING : s.wound == 2 ? TEXTURE_BLOODY : s.wound == 1 ? TEXTURE_DAMAGED : TEXTURE; }
}
