package com.mzcheckpoint.npc;

import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Un vecino. Una sola clase para todos; cada personaje es un tipo de entidad con su NpcProfile. El servidor decide todo; el
 * cliente solo recibe la expresión y la animación. No se puede matar ni desaparece.
 */
public final class NpcEntity extends PathfinderMob {
    private static final EntityDataAccessor<String> EXPRESSION = SynchedEntityData.defineId(NpcEntity.class, EntityDataSerializers.STRING);
    /** "nombre:secuencia", para poder repetir el mismo gesto. */
    private static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(NpcEntity.class, EntityDataSerializers.STRING);

    private final String npcId;
    /** Jugadores conversando con este vecino. Puede haber varios a la vez. */
    final Set<UUID> talkers = new HashSet<>();
    /** Ticks desde que empezó el gesto actual (servidor y cliente). */
    public int animationTicks;
    private int sequence, gestureLeft;
    /** Cliente: gesto anterior, desde cuándo duraba y ticks desde el cambio. */
    public String previousAnimation = "", currentAnimation = "";
    public int previousTicks, blendTicks = 100;
    public float turnAmount, turnAmountO;
    private final Map<UUID, Long> greeted = new HashMap<>(), warned = new HashMap<>();

    public NpcEntity(EntityType<? extends PathfinderMob> type, Level level, String npcId) {
        super(type, level);
        this.npcId = npcId;
        setInvulnerable(true);
        setPersistenceRequired();
        setSilent(true);
        getNavigation().getNodeEvaluator().setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 48.0);
    }

    public String npcId() { return npcId; }
    public NpcProfile profile() { return NpcProfiles.byId(npcId); }
    public String expression() { return entityData.get(EXPRESSION); }

    public String animation() {
        String v = entityData.get(ANIMATION);
        int i = v.indexOf(':');
        return i < 0 ? v : v.substring(0, i);
    }

    public void setExpression(String e) { entityData.set(EXPRESSION, e); }

    /** Gesto durante "ticks"; "" lo quita. */
    public void gesture(String name, int ticks) {
        gestureLeft = name.isEmpty() ? 0 : ticks;
        entityData.set(ANIMATION, name.isEmpty() ? "" : name + ":" + (++sequence));
        animationTicks = 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(EXPRESSION, "neutral");
        b.define(ANIMATION, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!ANIMATION.equals(key) || !level().isClientSide()) return;
        previousAnimation = currentAnimation;
        previousTicks = animationTicks;
        currentAnimation = animation();
        blendTicks = 0;
        animationTicks = 0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new TalkGoal());
        goalSelector.addGoal(2, new ThreatGoal());
        goalSelector.addGoal(3, new RoutineGoal());
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    public void tick() {
        super.tick();
        animationTicks++;
        if (level().isClientSide()) {
            clientTick();
            return;
        }
        if (gestureLeft > 0 && --gestureLeft == 0) {
            entityData.set(ANIMATION, "");
            if (talkers.isEmpty()) setExpression("neutral");
        }
        if (tickCount % 20 == 5 && NpcService.stale(this)) discard();
        if (tickCount % 10 == 3 && talkers.isEmpty()) notice((ServerLevel) level());
    }

    /** Solo cliente: con qué gesto venía, para fundirlo con el nuevo, y cuánto está girando el cuerpo. */
    private void clientTick() {
        blendTicks++;
        float spin = Math.abs(Mth.wrapDegrees(yBodyRot - yBodyRotO));
        turnAmountO = turnAmount;
        turnAmount += (Math.min(1.0F, spin / 4.0F) - turnAmount) * 0.3F;
    }

    /** Reacciona al jugador que se acerca: con sorpresa la primera vez en un rato, o con recelo si trae un arma. */
    private void notice(ServerLevel level) {
        NpcService.welcome(this);
        Player near = level.getNearestPlayer(this, 4.5);
        if (near == null || near.isSpectator() || !hasLineOfSight(near)) return;
        boolean armed = NpcService.armed(near);
        Map<UUID, Long> memory = armed ? warned : greeted;
        Long last = memory.get(near.getUUID());
        long now = level.getGameTime();
        if (last != null && now - last < 2400) return;
        memory.put(near.getUUID(), now);
        getLookControl().setLookAt(near, 40.0F, 30.0F);
        setExpression(armed ? "worried" : "happy");
        gesture(armed ? "armed" : "react", armed ? 52 : 36);
    }

    /** Conversando: se queda quieto y mira a quien tenga más cerca. */
    private final class TalkGoal extends Goal {
        TalkGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return !talkers.isEmpty(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { getNavigation().stop(); }

        @Override
        public void tick() {
            Player nearest = null;
            for (UUID id : talkers) {
                Player p = level().getPlayerByUUID(id);
                if (p != null && (nearest == null || distanceToSqr(p) < distanceToSqr(nearest))) nearest = p;
            }
            if (nearest != null) face(nearest);
        }
    }

    /** Mira y gira el cuerpo poco a poco hacia alguien. */
    private void face(Entity target) {
        getLookControl().setLookAt(target, 30.0F, 30.0F);
        float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * (180.0 / Math.PI)) - 90.0F;
        if (Math.abs(Mth.wrapDegrees(yaw - getYRot())) > 25.0F) {
            setYRot(Mth.approachDegrees(getYRot(), yaw, 6.0F));
            setYBodyRot(getYRot());
        }
    }

    /** Solo quien vigila: ante una criatura hostil a la vista se planta, la encara y da la alarma. */
    private final class ThreatGoal extends Goal {
        private Mob threat;
        private int recheck;

        ThreatGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            NpcProfile profile = profile();
            if (profile == null || profile.vigilance() == 0 || !(level() instanceof ServerLevel level)) return false;
            if (--recheck > 0) return false;
            recheck = 10;
            threat = find(level, profile.vigilance());
            return threat != null;
        }

        private Mob find(ServerLevel level, int radius) {
            Mob best = null;
            for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(radius), m -> m instanceof Enemy && m.isAlive()))
                if (hasLineOfSight(m) && (best == null || distanceToSqr(m) < distanceToSqr(best))) best = m;
            return best;
        }

        @Override public boolean canContinueToUse() { return threat != null && threat.isAlive() && distanceToSqr(threat) < 400 && talkers.isEmpty(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            getNavigation().stop();
            setExpression("angry");
            NpcService.alarm(NpcEntity.this);
            NpcService.sighted(NpcEntity.this, threat);
        }

        @Override
        public void tick() {
            face(threat);
            if (!animation().equals("alert")) gesture("alert", 40);
            else gestureLeft = 40;
            if (tickCount % 100 == 0) NpcService.keepAlarm(NpcEntity.this);
        }

        @Override
        public void stop() {
            threat = null;
            gesture("", 0);
            setExpression("neutral");
        }
    }

    /** Va a los puestos del tramo actual y trabaja en cada uno. Con alarma, se refugia. */
    private final class RoutineGoal extends Goal {
        private int from = -1, index, dwell, pause = 40 + getRandom().nextInt(100), repath, stuck;
        /** La tarea en curso, que se corta al ponerse a caminar (las reacciones no). */
        private String task = "";

        RoutineGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() { return talkers.isEmpty() && level() instanceof ServerLevel; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); }

        @Override
        public void tick() {
            ServerLevel level = (ServerLevel) level();
            ValdoriaSite.Site site = ValdoriaSite.get(level.getServer());
            NpcProfile profile = profile();
            if (site == null || profile == null) return;
            NpcProfile.Spot spot;
            boolean hiding = profile.refuge() != null && NpcService.alarmed(level);
            if (hiding) spot = profile.refuge();
            else {
                NpcProfile.Stop stop = profile.stopAt(level.getDayTime());
                if (stop.from() != from) {
                    from = stop.from();
                    index = 0;
                    dwell = 0;
                }
                spot = stop.spots().get(index % stop.spots().size());
            }
            double x = site.x() + spot.x() + 0.5, y = site.y() + spot.y(), z = site.z() + spot.z() + 0.5;
            double d = distanceToSqr(x, y, z);
            if (d <= 1.5) {
                stuck = 0;
                getNavigation().stop();
                setYRot(Mth.approachDegrees(getYRot(), spot.yaw(), 8.0F));
                setYBodyRot(getYRot());
                if (dwell == 0) dwell = 500 + getRandom().nextInt(700);
                if (--pause <= 0 && animation().isEmpty() && !hiding && !spot.acts().isEmpty()) {
                    NpcProfile.Act act = spot.acts().get(getRandom().nextInt(spot.acts().size()));
                    gesture(act.animation(), act.ticks());
                    task = act.animation();
                    pause = act.ticks() + 40 + getRandom().nextInt(120);
                }
                if (!hiding && --dwell <= 0) {
                    dwell = 0;
                    index++;
                }
                return;
            }
            if (!task.isEmpty() && animation().equals(task)) gesture("", 0);
            task = "";
            if (--repath <= 0 || getNavigation().isDone()) {
                repath = 30;
                getNavigation().moveTo(x, y, z, profile.pace());
            }
            // muy lejos o sin camino durante un minuto: vuelve a su lugar, solo si nadie está cerca para verlo
            if ((++stuck > 1200 || d > 64 * 64) && level.getNearestPlayer(NpcEntity.this, 24.0) == null) {
                teleportTo(x, y, z);
                stuck = 0;
            }
        }
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed() { return false; }

    /** No recibe daño; un golpe de un jugador sí tiene consecuencias. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        if (source.getEntity() instanceof ServerPlayer p) NpcService.struck(p, this);
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND) NpcService.talk(p, this);
        return InteractionResult.SUCCESS;
    }
}
