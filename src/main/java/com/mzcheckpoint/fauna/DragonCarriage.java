package com.mzcheckpoint.fauna;

import java.util.List;
import java.util.UUID;

import com.mzcheckpoint.RewindAware;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The dragon carriage: its own entity, hitched by a pole to a SADDLED land dragon of the same owner. Up to 5 occupants: the driver (coachman's box, in front)
 * and 4 passengers (cabin). Two ways to drive, chosen by where the owner sits:
 *  - on the dragon: the dragon is the vehicle and the carriage trails behind it (a rope constraint, {@link #HITCH} blocks between centres);
 *  - on the coachman's box: the carriage is the vehicle (W/S, A/D turn) and the server drags the dragon ahead of it ({@link FaunaEntity#pullTo}).
 * With nobody driving, it follows the dragon (which follows its owner by its own goals).
 * Known limitations: the hitch is a distance rule between two separate entities (the pole tip is not a physical joint); the model sticks out of the hitbox
 * (pole), so it can be culled when only the pole is on screen; seat heights are derived from the model and not tuned in game.
 * Verified against the Yarn 1.21.11 javadocs (names mapped to Mojang's: getPassengerAttachmentPos = getPassengerAttachmentPoint, getControlledMovementInput = getRiddenInput, getSaddledSpeed = getRiddenSpeed, tickControlled = tickRidden): signatures of those four, canAddPassenger, getControllingPassenger.
 * Not verifiable here (existing repo usage or memory): Mob#mobInteract, Entity#hurtServer, Entity#ejectPassengers, Entity#setPos, ServerLevel#getEntity(UUID).
 */
public final class DragonCarriage extends Mob implements GeoEntity, RewindAware {
    /** Distance between the dragon's centre and the carriage's centre: the dragon's tail (~2 blocks) fits between them; the pole tip is 2.7 blocks ahead of the carriage centre. */
    static final double HITCH = 5.0;
    static final int MAX_OCCUPANTS = 5;
    /** Seats in the carriage's frame: x = right, y = seat surface height, z = forward (the model's -z). Measured on dragon_carriage.geo.json: box cushion top 20 px, front bench cushion (top 14 px) centred at model z=4 px, rear bench at z=17 px; the cabin has open windows so seated passengers are visible. */
    private static final Vec3 BOX_SEAT = new Vec3(0.0, 1.25, 0.62);
    private static final Vec3[] CABIN_SEATS = { new Vec3(-0.33, 0.875, -0.25), new Vec3(0.33, 0.875, -0.25), new Vec3(-0.33, 0.875, -1.06), new Vec3(0.33, 0.875, -1.06) };

    private UUID owner, dragonId, driverId;
    private boolean hitched;
    private int stuck;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public record State(UUID owner, UUID dragonId, boolean hitched, UUID driverId) {}

    public DragonCarriage(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.STEP_HEIGHT, 1.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public void setOwner(UUID u) { owner = u; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    // ---- who is who
    /** Horizontal unit vector the carriage faces (Minecraft convention: yaw 0 = +z, yaw 90 = -x). */
    private static Vec3 forward(float yawDeg) { float r = yawDeg * Mth.DEG_TO_RAD; return new Vec3(-Mth.sin(r), 0.0, Mth.cos(r)); }

    private boolean isOwner(Player p) { return owner != null && owner.equals(p.getUUID()); }
    private Entity driverEntity() { if (driverId == null) return null; for (Entity e : getPassengers()) if (e.getUUID().equals(driverId)) return e; return null; }

    @Override public LivingEntity getControllingPassenger() { return driverEntity() instanceof Player p ? p : null; }
    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < MAX_OCCUPANTS; }

    /** Seat position in the carriage's frame, rotated by the carriage's yaw. The driver takes the box; the others the cabin, in order. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dims, float scale) {
        Vec3 seat;
        if (passenger.getUUID().equals(driverId)) seat = BOX_SEAT;
        else {
            int i = 0;
            for (Entity e : getPassengers()) { if (e == passenger) break; if (!e.getUUID().equals(driverId)) i++; }
            seat = CABIN_SEATS[Math.min(i, CABIN_SEATS.length - 1)];
        }
        return seat.yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    // ---- driving it from the box
    @Override protected Vec3 getRiddenInput(Player p, Vec3 travel) { return new Vec3(0.0, 0.0, p.zza > 0.0F ? p.zza : p.zza * 0.4F); }
    @Override protected float getRiddenSpeed(Player p) { return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (p.isSprinting() ? 1.5F : 1.0F); }
    @Override
    protected void tickRidden(Player p, Vec3 travel) {
        super.tickRidden(p, travel);
        if (p.zza != 0.0F) setYRot(getYRot() - p.xxa * 4.0F);                 // turns only while moving, like a cart
        yRotO = getYRot(); yBodyRot = getYRot(); yHeadRot = getYRot();
    }

    // ---- interaction
    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (!st.isEmpty()) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (isOwner(p) && p.isShiftKeyDown()) { toggleHitch(p); return InteractionResult.SUCCESS; }
        if (getPassengers().size() >= MAX_OCCUPANTS) { p.displayClientMessage(Component.translatable("message.mzcheckpoint.carriage.full"), true); return InteractionResult.SUCCESS; }
        if (isOwner(p) && driverEntity() == null) driverId = p.getUUID();      // the owner takes the coachman's box if it is free (otherwise the cabin)
        p.startRiding(this);
        return InteractionResult.SUCCESS;
    }

    private void toggleHitch(Player p) {
        if (hitched) { hitched = false; dragonId = null; p.displayClientMessage(Component.translatable("message.mzcheckpoint.carriage.unhitched"), true); return; }
        FaunaEntity d = findDragon(10.0);
        if (d == null) { p.displayClientMessage(Component.translatable("message.mzcheckpoint.carriage.no_dragon"), true); return; }
        hitched = true; dragonId = d.getUUID();
        p.displayClientMessage(Component.translatable("message.mzcheckpoint.carriage.hitched"), true);
    }

    /** The nearest adult saddled dragon of this carriage's owner within r blocks (ids change after Return by Death, the owner does not). */
    private FaunaEntity findDragon(double r) {
        if (owner == null) return null;
        List<FaunaEntity> l = level().getEntitiesOfClass(FaunaEntity.class, getBoundingBox().inflate(r),
            f -> f.species == Species.LAND_DRAGON && f.saddled() && !f.isBaby() && owner.equals(f.owner()));
        FaunaEntity best = null;
        for (FaunaEntity f : l) if (best == null || f.distanceToSqr(this) < best.distanceToSqr(this)) best = f;
        return best;
    }

    private FaunaEntity dragon(ServerLevel sl) {
        if (!hitched) return null;
        if (dragonId != null && sl.getEntity(dragonId) instanceof FaunaEntity f && f.isAlive() && f.saddled()) return f;
        FaunaEntity f = tickCount % 20 == 0 ? findDragon(14.0) : null;
        dragonId = f == null ? null : f.getUUID();
        return f;
    }

    // ---- towing
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        if (tickCount % 20 == 0 && driverId != null && driverEntity() == null) driverId = null;      // the driver left (or was lost to Return by Death): the box is free again
        FaunaEntity d = dragon(sl);
        if (d == null) return;
        boolean driven = getControllingPassenger() != null;
        if (driven && !d.isVehicle()) {
            // mode B: the player drives the carriage; the dragon is placed ahead of it
            Vec3 f = forward(getYRot());
            d.pullTo(position().add(f.scale(HITCH)), getYRot());
            return;
        }
        // mode A / C: the carriage trails the dragon (rope constraint)
        double dx = d.getX() - getX(), dz = d.getZ() - getZ(), dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > 24.0) {                                                                 // lost behind (unloaded chunks, teleport): put it back behind the dragon
            Vec3 f = forward(d.getYRot());
            setPos(d.getX() - f.x * HITCH, d.getY(), d.getZ() - f.z * HITCH);
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        // The hitch: a rigid rod of length HITCH between the two centres, solved every tick with collision-checked movement (two entities, no physical joint). The pull is capped per tick so a lag spike cannot fling the carriage, and a bit of
        // downward movement is always sent so it settles on the ground and climbs steps through the step-height attribute.
        // rigid rod: it also backs off (up to 1.5 blocks per tick) when the dragon comes closer than HITCH - 0.3, so the pole never ends up inside the dragon
        double pull = dist > HITCH ? Math.min(dist - HITCH, 1.5) : dist < HITCH - 0.3 ? Math.max(dist - HITCH, -1.5) : 0.0;
        double nx = dist > 1.0E-4 ? dx / dist * pull : 0.0, nz = dist > 1.0E-4 ? dz / dist * pull : 0.0;
        double bx = getX(), bz = getZ();
        move(MoverType.SELF, new Vec3(nx, -0.3, nz));
        // stuck behind a wall while the dragon walks on: after 20 ticks over 8 blocks, put it back behind the dragon instead of leaving the rope stretched
        stuck = pull > 0.2 && Math.hypot(getX() - bx, getZ() - bz) < pull * 0.3 && dist > 8.0 ? stuck + 1 : 0;
        if (stuck > 20) { stuck = 0; Vec3 f = forward(d.getYRot()); setPos(d.getX() - f.x * HITCH, d.getY(), d.getZ() - f.z * HITCH); setDeltaMovement(Vec3.ZERO); return; }
        if (dist > 1.5) {
            float target = (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
            float diff = Mth.wrapDegrees(target - getYRot());
            setYRot(getYRot() + Mth.clamp(diff, -8.0F, 8.0F));
            yRotO = getYRot(); yBodyRot = getYRot(); yHeadRot = getYRot();
        }
    }

    // ---- damage: only a player can take it back (it returns as an item); nothing else hurts it except the void
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        if (source.getEntity() instanceof Player p && (owner == null || isOwner(p) || p.isCreative())) {
            ejectPassengers();
            spawnAtLocation(level, DragonGear.CARRIAGE_ITEM);
            discard();
            return true;
        }
        return false;
    }

    // ---- animation: the wheels roll at the real ground speed (0.13 blocks per tick = animation speed 1)
    private static final RawAnimation ROLL = RawAnimation.begin().thenLoop("animation.dragon_carriage.roll");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.dragon_carriage.idle");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<DragonCarriage>("wheels", 3, test -> {
            DragonCarriage c = test.animatable();
            double v = Math.hypot(c.getX() - c.xo, c.getZ() - c.zo);
            if (v < 0.01) return test.setAndContinue(IDLE);
            test.setControllerSpeed((float) Mth.clamp(v / 0.13, 0.2, 3.0));
            return test.setAndContinue(ROLL);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }

    // ---- persistence + Return by Death
    private static UUID uuid(String s) { try { return s == null || s.isEmpty() ? null : UUID.fromString(s); } catch (IllegalArgumentException e) { return null; } }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("Owner", owner == null ? "" : owner.toString());
        out.putString("Dragon", dragonId == null ? "" : dragonId.toString());
        out.putString("Driver", driverId == null ? "" : driverId.toString());
        out.putBoolean("Hitched", hitched);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        owner = uuid(in.getStringOr("Owner", "")); dragonId = uuid(in.getStringOr("Dragon", "")); driverId = uuid(in.getStringOr("Driver", ""));
        hitched = in.getBooleanOr("Hitched", false);
    }

    @Override public Object rewindState() { return new State(owner, dragonId, hitched, driverId); }

    @Override
    public void restoreRewind(Object o) {
        if (o instanceof State s) { owner = s.owner(); dragonId = s.dragonId(); hitched = s.hitched(); driverId = s.driverId(); }
    }
}
