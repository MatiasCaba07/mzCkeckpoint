package com.mzcheckpoint.cult;

import java.util.List;

import com.mzcheckpoint.cult.CultRules.Activity;
import com.mzcheckpoint.cult.CultRules.Rank;
import com.mzcheckpoint.cult.CultRules.State;
import com.mzcheckpoint.mabeast.MabeastGoals;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A follower of the Witch Cult. One class, three ranks ({@link Rank}); the rank comes from the entity type, so nothing needs saving to know it.
 *
 * The brain ({@link CultRules#next}, pure and tested) runs every 10 ticks inside {@link #tick()}: IDLE / PATROL / INVESTIGATE / ALERT / HOSTILE / RETURN.
 * Attacking is vanilla melee; everything else (posts, patrol routes, following the group) is done with navigation + look control, so there are no custom goals to conflict.
 * GROUPS ARE NOT STORED: the group of a cultist is "followers within {@link CultRules#GROUP_RADIUS} blocks"; its acting leader is the highest rank (then lowest UUID),
 * recomputed on demand. When a member dies, despawns or is re-created by Return by Death, the rest simply recompute: no invalid references can exist.
 * Nothing about the brain is saved: a reloaded cultist re-derives its home from the nearest known site (or its own position) and becomes IDLE/PATROL again.
 *
 * UNVERIFIED APIs (no Minecraft jars here): Monster#tick, Mob#getNavigation().moveTo(x,y,z,speed)/isDone/stop, Mob#getLookControl().setLookAt(x,y,z),
 * Mob#setItemSlot, Mob#setPersistenceRequired, Entity#hasLineOfSight (Mob), Level#getNearestPlayer(Entity,double), LivingEntity#getLastHurtByMob, Player#isShiftKeyDown,
 * ServerLevel#getHeight(Heightmap.Types,int,int), Level#getDayTime (see MabeastGoals for the ones already used by the Mabeasts).
 */
public class Cultist extends Monster {
    private final Rank rank;
    private final boolean female;
    // --- transient brain data (not saved) ---
    private State state = State.IDLE;
    private int ticksInState, ticksUnseen, thinkOffset;
    private BlockPos home;
    private BlockPos post, focus;
    private Activity activity = Activity.WANDER;
    private boolean carriesDocument;
    // patrol route
    private boolean patrolling;
    private int routeLeg;
    private double marchDx, marchDz;
    private boolean march;
    private long lifeStart = -1;
    private long groupAlertUntil;
    private BlockPos alertPos;
    private int lastOrder;

    public Cultist(EntityType<? extends Monster> type, Level level, Rank rank, boolean female) {
        super(type, level);
        this.rank = rank;
        this.female = female;
        this.thinkOffset = (int) (Math.abs(getUUID().getLeastSignificantBits()) % 10);
    }

    public static final class Common extends Cultist { public Common(EntityType<? extends Monster> t, Level l) { super(t, l, Rank.COMMON, false); } }
    public static final class Adept extends Cultist { public Adept(EntityType<? extends Monster> t, Level l) { super(t, l, Rank.ADEPT, false); } }
    public static final class Leader extends Cultist { public Leader(EntityType<? extends Monster> t, Level l) { super(t, l, Rank.LEADER, false); } }
    public static final class CommonF extends Cultist { public CommonF(EntityType<? extends Monster> t, Level l) { super(t, l, Rank.COMMON, true); } }
    public static final class AdeptF extends Cultist { public AdeptF(EntityType<? extends Monster> t, Level l) { super(t, l, Rank.ADEPT, true); } }
    public static final class LeaderF extends Cultist { public LeaderF(EntityType<? extends Monster> t, Level l) { super(t, l, Rank.LEADER, true); } }
    /** Rare six-armed champion (muscular, two greatswords). Hits hard, resists knockback, leads any group it is in. */
    public static final class Champion extends Cultist { public Champion(EntityType<? extends Monster> t, Level l) { super(t, l, Rank.CHAMPION, false); } }

    public Rank rank() { return rank; }
    public boolean female() { return female; }
    public CultRules.Weapon weapon() { return CultRules.weaponOf(rank, female, getUUID().getLeastSignificantBits()); }
    public State brainState() { return state; }
    public boolean carriesDocument() { return carriesDocument; }

    public static AttributeSupplier.Builder attributes(Rank r) {
        AttributeSupplier.Builder b = Monster.createMonsterAttributes().add(Attributes.FOLLOW_RANGE, 34.0);
        return switch (r) {
            case COMMON -> b.add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.ATTACK_DAMAGE, 4.0);
            case ADEPT -> b.add(Attributes.MAX_HEALTH, 32.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ARMOR, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
            case LEADER -> b.add(Attributes.MAX_HEALTH, 46.0).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
            case CHAMPION -> b.add(Attributes.MAX_HEALTH, 90.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 13.0)
                .add(Attributes.ARMOR, 9.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.75).add(Attributes.ATTACK_KNOCKBACK, 1.0);
        };
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    /** Weapon in hand = the one drawn on the model ({@link CultRules#weaponOf}): dagger (stone), sword (iron), greatsword (iron axe, for the champion). Never dropped (CultService decides drops). */
    public void equip() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(switch (weapon()) { case DAGGER -> Items.STONE_SWORD; case SWORD -> Items.IRON_SWORD; case GREATSWORD -> Items.IRON_AXE; }));
    }

    // ---- set-up by the service ------------------------------------------------------------------------------
    public void assignPost(BlockPos post, BlockPos focus, Activity act, BlockPos home) {
        this.post = post; this.focus = focus; this.activity = act; this.home = home; this.patrolling = false;
        this.state = act == Activity.WANDER ? State.PATROL : State.IDLE;
    }
    public void assignPatrol(BlockPos anchor, boolean march, double dx, double dz, boolean carrier) {
        this.home = anchor; this.patrolling = true; this.march = march; this.marchDx = dx; this.marchDz = dz; this.carriesDocument = carrier;
        this.activity = Activity.WANDER; this.state = State.PATROL;
    }

    // ---- brain -----------------------------------------------------------------------------------------------
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel sl)) return;
        if (lifeStart < 0) lifeStart = tickCount;
        if (home == null) { var s = CultService.siteNear(sl, blockPosition(), 40); home = s != null ? s : blockPosition(); }
        if ((tickCount + thinkOffset) % 10 != 0) return;
        try { think(sl); } catch (RuntimeException e) { state = State.IDLE; }
    }

    private Player nearestPlayer() {
        Player p = level().getNearestPlayer(this, 48);
        return p == null || p.isCreative() || p.isSpectator() || !p.isAlive() ? null : p;
    }

    private void setState(State s) { if (s != state) { state = s; ticksInState = 0; } }

    private void think(ServerLevel sl) {
        ticksInState += 10;
        Player p = nearestPlayer();
        int scent = p == null ? 0 : MabeastGoals.scentOf(p);
        boolean night = sl.getDayTime() % 24000L >= 13000L;
        double dist = p == null ? 999 : distanceTo(p);
        boolean seen = p != null && hasLineOfSight(p) && dist <= CultRules.detectRange(rank, scent, p.isShiftKeyDown(), night) + (state == State.HOSTILE ? 10 : 0);
        if (seen) ticksUnseen = 0; else ticksUnseen += 10;
        boolean hurt = getLastHurtByMob() instanceof Player && tickCount - getLastHurtByMobTimestamp() < 40;
        boolean groupAlert = sl.getGameTime() < groupAlertUntil;
        double hd = home == null ? 0 : Math.sqrt(distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5));
        boolean farFromHome = hd > CultRules.leash(rank, activity);
        boolean atHome = hd <= 3.5;
        CultRules.Senses sn = new CultRules.Senses(seen, dist, hurt, groupAlert, scent, getTarget() != null, farFromHome, atHome, ticksInState, ticksUnseen, rank, activity,
            p != null && p.isShiftKeyDown(), night);
        State next = CultRules.next(state, sn);
        if (next != state) {
            if (next == State.ALERT && p != null) { alertPos = p.blockPosition(); alertGroup(sl, p); }
            if (next == State.HOSTILE && p != null && getTarget() == null && (seen || hurt || groupAlert)) setTarget(p);
            if (next == State.RETURN || next == State.IDLE || next == State.PATROL) { setTarget(null); }
            setState(next);
        }
        switch (state) {
            case IDLE -> idle();
            case PATROL -> patrol(sl);
            case INVESTIGATE -> { BlockPos t = p != null && seen ? p.blockPosition() : alertPos; if (t != null) { getNavigation().moveTo(t.getX() + 0.5, t.getY(), t.getZ() + 0.5, 0.9); look(t); } }
            case ALERT -> { getNavigation().stop(); if (alertPos != null) look(alertPos); }
            case HOSTILE -> hostile(sl, p);
            case RETURN -> { if (home != null) getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0); }
        }
        // transient patrols leave after a while once nobody is around, so they never pile up
        if (patrolling && state != State.HOSTILE && tickCount - lifeStart > CultRules.PATROL_MAX_TICKS && (p == null || dist > 64)) discard();
    }

    private void look(BlockPos t) { getLookControl().setLookAt(t.getX() + 0.5, t.getY() + 1.0, t.getZ() + 0.5); }

    private void idle() {
        if (post != null && activity != Activity.WANDER) {
            double d2 = distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
            if (d2 > 2.25) { getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.8); return; }
            getNavigation().stop();
            if (focus != null) look(focus);
        }
    }

    private void patrol(ServerLevel sl) {
        List<Cultist> group = group(sl);
        Cultist lead = actingLeader(group);
        if (activity != Activity.WANDER && !patrolling) { idle(); return; }
        if (!patrolling) {                                    // camp wanderer: short strolls around home
            if (getNavigation().isDone() && home != null && random.nextInt(4) == 0) {
                int dx = random.nextInt(11) - 5, dz = random.nextInt(11) - 5;
                getNavigation().moveTo(home.getX() + 0.5 + dx, home.getY(), home.getZ() + 0.5 + dz, 0.7);
            }
            return;
        }
        if (lead != null && lead != this) {                   // follower: stay close to the acting leader and share its target
            if (distanceTo(lead) > 5.5) getNavigation().moveTo(lead, 1.0);
            else if (getNavigation().isDone()) getLookControl().setLookAt(lead.getX() + lead.getLookAngle().x * 4, lead.getEyeY(), lead.getZ() + lead.getLookAngle().z * 4);
            return;
        }
        if (!getNavigation().isDone()) return;                // leader: walk the route leg by leg
        Vec3 t = nextWaypoint(sl);
        if (t != null) getNavigation().moveTo(t.x, t.y, t.z, 0.75);
    }

    private Vec3 nextWaypoint(ServerLevel sl) {
        if (home == null) return null;
        double x, z;
        if (march && routeLeg < 6) { x = home.getX() + marchDx * 14 * (routeLeg + 1); z = home.getZ() + marchDz * 14 * (routeLeg + 1); }
        else { double a = (routeLeg % 4) * Math.PI / 2 + (getId() % 8) * 0.4; x = home.getX() + 18 * Math.cos(a); z = home.getZ() + 18 * Math.sin(a); }
        routeLeg++;
        BlockPos bp = BlockPos.containing(x, home.getY(), z);
        if (!sl.hasChunkAt(bp)) return null;
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
        return new Vec3(x, y, z);
    }

    private void hostile(ServerLevel sl, Player p) {
        if (getTarget() != null && (!getTarget().isAlive() || (getTarget() instanceof Player t && (t.isCreative() || t.isSpectator())))) setTarget(null);
        if (rank.ordinal() >= Rank.LEADER.ordinal() && p != null && tickCount - lastOrder > 40) { lastOrder = tickCount; alertGroup(sl, p); }   // the leader keeps the group on the target
    }

    // ---- group ---------------------------------------------------------------------------------------------
    private List<Cultist> group(ServerLevel sl) {
        return sl.getEntitiesOfClass(Cultist.class, getBoundingBox().inflate(CultRules.GROUP_RADIUS), c -> c.isAlive());
    }
    private Cultist actingLeader(List<Cultist> g) {
        if (g.isEmpty()) return this;
        Rank[] r = new Rank[g.size()]; java.util.UUID[] u = new java.util.UUID[g.size()];
        for (int i = 0; i < g.size(); i++) { r[i] = g.get(i).rank; u[i] = g.get(i).getUUID(); }
        int i = CultRules.leaderIndex(r, u);
        return i < 0 ? this : g.get(i);
    }
    /** Simple order: everyone nearby becomes ALERT for a few seconds and, if hostile, shares the target. */
    private void alertGroup(ServerLevel sl, Player p) {
        for (Cultist c : group(sl)) {
            if (c == this) continue;
            c.groupAlertUntil = sl.getGameTime() + 100;
            c.alertPos = p.blockPosition();
            if (state == State.HOSTILE && c.getTarget() == null && c.distanceTo(p) <= CultRules.loseRange(c.rank)) c.setTarget(p);
        }
    }

    @Override public boolean removeWhenFarAway(double distSq) { return !patrolling ? super.removeWhenFarAway(distSq) : true; }
}
