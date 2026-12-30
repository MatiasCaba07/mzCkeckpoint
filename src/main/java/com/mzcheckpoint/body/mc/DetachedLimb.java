package com.mzcheckpoint.body.mc;

import com.mzcheckpoint.body.BodyPart;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * A limb that came off a player: a purely visual, unsaved, non-colliding entity that falls and lies where it landed. Being a normal tracked entity every
 * player who can see the spot sees it (multiplayer). It is NEVER saved ({@code shouldBeSaved() = false}, the type is also {@code noSave}), so a world load can
 * not bring it back; the only persistent truth is the owner's body state. While the owner is online it removes itself as soon as the part is no longer lost
 * (Return by Death restored the body, treatment, admin command) and in any case after {@link #LIFE} ticks. Same entity pattern as WhaleRay. UNVERIFIED APIs: same as WhaleRay plus Entity#move(MoverType, Vec3).
 */
public final class DetachedLimb extends Entity {
    private static final EntityDataAccessor<Integer> PART = SynchedEntityData.defineId(DetachedLimb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(DetachedLimb.class, EntityDataSerializers.INT);
    // Cosmetic copies of what the owner wore on that limb when it came off (NOT items: they are never given, dropped or saved):
    // arm = chestplate; leg = leggings + boots; foot = boots. Drawn by LimbRenderer so the limb carries its equipment.
    private static final EntityDataAccessor<ItemStack> ARMOR_A = SynchedEntityData.defineId(DetachedLimb.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> ARMOR_B = SynchedEntityData.defineId(DetachedLimb.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(DetachedLimb.class, EntityDataSerializers.FLOAT);   // owner's Attributes.SCALE at the time
    public static final int LIFE = 20 * 60 * 5;
    private UUID owner;
    private int life = LIFE;

    public DetachedLimb(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;   // the hit box (0.5) is smaller than the drawn piece: never let the frustum test make it blink at the edge of the screen
    }

    public BodyPart part() { BodyPart[] v = BodyPart.values(); return v[Math.floorMod(entityData.get(PART), v.length)]; }
    public float scale() { return entityData.get(SCALE); }
    public ItemStack armorA() { return entityData.get(ARMOR_A); }
    public ItemStack armorB() { return entityData.get(ARMOR_B); }
    public int ownerId() { return entityData.get(OWNER_ID); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(PART, 0); b.define(OWNER_ID, -1); b.define(SCALE, 1.0F); b.define(ARMOR_A, ItemStack.EMPTY); b.define(ARMOR_B, ItemStack.EMPTY); }

    /** Spawns the limb of {@code p} where the part was, thrown a little outwards. Server only. */
    public static void spawn(ServerPlayer p, BodyPart part) {
        if (LimbEntities.LIMB == null || !(p.level() instanceof ServerLevel sl)) return;
        DetachedLimb e = new DetachedLimb(LimbEntities.LIMB, sl);
        e.owner = p.getUUID();
        e.entityData.set(PART, part.ordinal());
        e.entityData.set(OWNER_ID, p.getId());
        e.entityData.set(SCALE, (float) Math.max(0.25, Math.min(4.0, p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE))));
        if (part.isArm()) e.entityData.set(ARMOR_A, p.getItemBySlot(EquipmentSlot.CHEST).copy());
        else if (part.isLeg()) { e.entityData.set(ARMOR_A, p.getItemBySlot(EquipmentSlot.LEGS).copy()); e.entityData.set(ARMOR_B, p.getItemBySlot(EquipmentSlot.FEET).copy()); }
        else e.entityData.set(ARMOR_A, p.getItemBySlot(EquipmentSlot.FEET).copy());
        double yaw = Math.toRadians(p.getYRot());
        double side = part.side();                                    // right = +1, left = -1 (player's frame)
        double rx = -Math.cos(yaw) * side, rz = -Math.sin(yaw) * side;
        double h = part.isArm() ? 1.2 : part.isLeg() ? 0.6 : 0.1;
        e.setPos(p.getX() + rx * 0.4, p.getY() + h, p.getZ() + rz * 0.4);
        e.setDeltaMovement(rx * 0.14, 0.2, rz * 0.14);
        sl.addFreshEntity(e);
    }

    @Override
    public void tick() {
        super.tick();
        // the same physics runs on the client: between the server's position updates the limb keeps falling smoothly (and "on the ground" is known without waiting for a packet)
        Vec3 v = getDeltaMovement();
        if (!onGround()) v = v.add(0, -0.04, 0);
        setDeltaMovement(v);
        move(MoverType.SELF, v);
        Vec3 a = getDeltaMovement();
        double f = onGround() ? 0.5 : 0.98;
        setDeltaMovement(a.x * f, onGround() ? 0 : a.y * 0.98, a.z * f);
        if (level().isClientSide()) return;
        if (--life <= 0) { discard(); return; }
        if (tickCount % 20 == 0 && owner != null && level() instanceof ServerLevel sl) {
            Player o = sl.getPlayerByUUID(owner);
            if (o instanceof ServerPlayer sp && !BodyService.isPartLost(sp, part())) discard();   // body restored: the limb is whole again
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput in) { }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
}
