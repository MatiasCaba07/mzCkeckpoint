package com.mzcheckpoint.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mzcheckpoint.body.mc.DetachedLimb;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;

/**
 * Draws a {@link DetachedLimb} with the skin of the player it came from (same texture as his model, so it matches his skin; his armor and held items are NOT drawn on it).
 * Falls tumbling and lies flat once on the ground. Call shapes copied from LeviathanGlowLayer / WhaleRayRenderer (submitModel 10 args, submit(State, PoseStack, SubmitNodeCollector, CameraRenderState));
 * UNVERIFIED: RenderTypes.entityCutoutNoCull / armorCutoutNoCull(Identifier) with a model submit, EntityRenderState#lightCoords / outlineColor, PlayerSkin#body().texturePath() / #model().
 */
public final class LimbRenderer extends EntityRenderer<DetachedLimb, LimbRenderer.State> {
    public static final class State extends EntityRenderState { public int part; public boolean ground; public float spin, rest; public Identifier skin = FALLBACK; public Identifier armorA, armorB; public boolean leggingsA, slim; public float scale = 1f; }
    private static final Identifier FALLBACK = Identifier.parse("minecraft:textures/entity/player/wide/steve.png");
    private static final java.util.Map<Integer, Identifier> SKINS = new java.util.HashMap<>();   // client thread only; tiny (one entry per owner id seen)
    private final LimbModel model;
    private final LimbArmorModel armor;

    public LimbRenderer(EntityRendererProvider.Context ctx) { super(ctx); model = new LimbModel(ctx.bakeLayer(LimbModel.LAYER)); armor = new LimbArmorModel(ctx.bakeLayer(LimbArmorModel.LAYER)); }
    @Override public State createRenderState() { return new State(); }
    /** The hit box (0.5) is smaller than the drawn piece: never let the frustum test make it blink at the edge of the screen. */
    @Override public boolean shouldRender(DetachedLimb e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return true; }

    @Override
    public void extractRenderState(DetachedLimb e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.part = e.part().ordinal();
        s.ground = e.onGround();
        s.spin = (e.tickCount + partialTick) * 27f;
        s.rest = (e.getId() * 53 % 360);
        s.skin = skinOf(e);
        s.slim = slimOf(e);
        s.scale = e.scale();
        s.leggingsA = e.part().isLeg();                                          // slot A: chestplate (arm) / leggings (leg) / boots (foot)
        s.armorA = LimbArmorTextures.of(e.armorA(), s.leggingsA);
        s.armorB = LimbArmorTextures.of(e.armorB(), false);                       // slot B: boots on a leg
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector c, CameraRenderState cam) {
        super.submit(s, ps, c, cam);
        ps.pushPose();
        ps.translate(0.0F, 0.25F * s.scale, 0.0F);
        ps.scale(s.scale, s.scale, s.scale);                                               // same size as the owner (Attributes.SCALE)
        float yaw = (float) Math.toRadians(s.ground ? s.rest : s.spin);
        Quaternionf q = new Quaternionf().rotationY(yaw);
        q.rotateX((float) (s.ground ? Math.PI / 2 : Math.toRadians(s.spin * 1.3f)));        // lying flat when it landed, tumbling while it falls
        ps.mulPose(q);
        ps.scale(-1.0F, -1.0F, 1.0F);                                                       // entity models are drawn upside down
        c.order(1).submitModel(model, s, ps, RenderTypes.entityCutoutNoCull(s.skin), s.lightCoords, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, s.outlineColor, null);
        // equipment the limb carried: a fresh state per piece, because the model may be posed later than this call
        if (s.armorA != null) submitArmor(s, ps, c, s.armorA, s.leggingsA ? 1 : (s.part >= com.mzcheckpoint.body.BodyPart.FOOT_L.ordinal() ? 3 : 0));
        if (s.armorB != null) submitArmor(s, ps, c, s.armorB, 2);
        ps.popPose();
    }

    private void submitArmor(State s, PoseStack ps, SubmitNodeCollector c, Identifier tex, int kind) {
        LimbArmorModel.State as = new LimbArmorModel.State();
        as.kind = kind; as.part = s.part; as.lightCoords = s.lightCoords; as.outlineColor = s.outlineColor;
        c.order(2).submitModel(armor, as, ps, RenderTypes.armorCutoutNoCull(tex), s.lightCoords, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, s.outlineColor, null);
    }

    private static final java.util.Map<Integer, Boolean> SLIMS = new java.util.HashMap<>();

    /** Forgets the remembered skins (called when leaving a world: entity ids are only meaningful inside one connection). */
    public static void clearCaches() { SKINS.clear(); SLIMS.clear(); }

    /**
     * The owner's skin, read with the game's own classes (NOT by reflection: reflection by Mojang names fails in a normal launcher, where the game
     * runs with intermediary names, and that made every limb use the Steve skin). Remembered per owner so that the limb keeps the skin when the owner leaves or respawns.
     */
    private static net.minecraft.world.entity.player.PlayerSkin ownerSkin(DetachedLimb e) {
        Minecraft mc = Minecraft.getInstance();
        Entity o = mc.level == null ? null : mc.level.getEntity(e.ownerId());
        return o instanceof net.minecraft.client.player.AbstractClientPlayer p ? p.getSkin() : null;
    }

    /** True when the owner uses the slim (3-wide arm) skin model; remembered per owner id. */
    private static boolean slimOf(DetachedLimb e) {
        try {
            net.minecraft.world.entity.player.PlayerSkin sk = ownerSkin(e);
            if (sk == null) return SLIMS.getOrDefault(e.ownerId(), false);
            boolean slim = String.valueOf(sk.model()).toUpperCase(java.util.Locale.ROOT).contains("SLIM");
            SLIMS.put(e.ownerId(), slim);
            return slim;
        } catch (Throwable t) { return SLIMS.getOrDefault(e.ownerId(), false); }
    }

    /** Skin texture of the owner; the last one seen when the owner is not around, the default skin only if it was never seen. */
    private static Identifier skinOf(DetachedLimb e) {
        try {
            net.minecraft.world.entity.player.PlayerSkin sk = ownerSkin(e);
            if (sk == null) return SKINS.getOrDefault(e.ownerId(), FALLBACK);
            Identifier id = sk.body().texturePath();
            if (id == null) return SKINS.getOrDefault(e.ownerId(), FALLBACK);
            SKINS.put(e.ownerId(), id);
            return id;
        } catch (Throwable t) { return SKINS.getOrDefault(e.ownerId(), FALLBACK); }
    }
}
