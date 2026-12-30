package com.mzcheckpoint.petelgeuse;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Una Mano Invisible. La controla el servidor (Petelgeuse); no se guarda nunca, asi que no puede quedar huerfana tras recargar. */
public final class HandEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEQ = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> REACH = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BEND = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SAG = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BACK_YAW = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> CURVED = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(HandEntity.class, EntityDataSerializers.BOOLEAN);
    /** Abanico tomado de la imagen de referencia, visto de frente: {x, y (bloques desde la espalda), arco del brazo, quiebre de muneca en grados}. */
    private static final double[][] FAN = {{-2.57, -.89, .5, 14}, {-2.05, 1.44, 0, 45}, {-1.39, 2.22, -.1, 2}, {.37, 2.74, 0, -3}, {.66, 2.45, 0, -5}, {1.83, 1.81, -.75, -43}, {2.54, -.56, .2, -4}};
    private static final int INTERRUPT_TICKS = 70, IMMUNE_TICKS = 260;
    private int stunTicks = INTERRUPT_TICKS;

    private enum State { REST, WINDUP, ACTIVE, RECOVER, INTERRUPTED }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final InterpolationHandler interpolation = new InterpolationHandler(this);
    private int clientSeq = -1;
    private boolean posing;       // con una postura coordinada puesta: al terminar vuelve a reposo

    private Petelgeuse owner;
    private Vec3 root;          // != null: sale de una pared (fase III) y no de la espalda; se deshace al terminar
    private int index;
    private State state = State.REST;
    private int t, immune;
    private Move move;
    private UUID targetId;
    private Vec3 from = Vec3.ZERO, start = Vec3.ZERO, end = Vec3.ZERO;
    private final Set<UUID> hit = new HashSet<>();
    private UUID held;

    public HandEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void bind(Petelgeuse boss, int slot) {
        owner = boss;
        index = slot;
        entityData.set(SLOT, slot);
        entityData.set(SAG, (float) FAN[slot][2]);
        play(HandAnim.APPEAR);
    }

    void root(Vec3 r) { root = r; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(ANIM, 0);
        b.define(SEQ, 0);
        b.define(REACH, 2f);
        b.define(ROLL, 0f);
        b.define(BEND, 0f);
        b.define(SAG, 0f);
        b.define(SLOT, 0);
        b.define(BACK_YAW, 0f);
        b.define(CURVED, false);
        b.define(OPEN, false);
    }

    void play(HandAnim a) {
        entityData.set(ANIM, a.ordinal());
        entityData.set(SEQ, entityData.get(SEQ) + 1);
    }

    public float reach() { return entityData.get(REACH); }
    public float roll() { return entityData.get(ROLL); }
    public float bend() { return entityData.get(BEND); }
    public float sag() { return entityData.get(SAG); }
    public int handSlot() { return entityData.get(SLOT); }
    /** Hacia donde mira el cuerpo del jefe: con eso el cliente curva el brazo por detras de el. */
    public float backYaw() { return entityData.get(BACK_YAW); }
    public boolean curved() { return entityData.get(CURVED); }
    public boolean isBusy() { return state != State.REST; }

    /** Acepta una orden solo si esta libre (una mano interrumpida no responde: el jefe usa las otras). */
    boolean order(Move m, ServerPlayer target) {
        if (state != State.REST && state != State.RECOVER) return false;
        move = m;
        targetId = target.getUUID();
        state = State.WINDUP;
        t = 0;
        from = position();
        hit.clear();
        aim(target);
        play(m.kind().wind);
        return true;
    }

    /** Corta cualquier orden (cambio de fase, fin del combate). */
    void cancel() {
        state = State.REST;
        t = 0;
        held = null;
        move = null;
        if (root != null) discard();
    }

    /** Las manos caen sin fuerza mientras Petelgeuse esta agotado. */
    void droop(int ticks) {
        state = State.INTERRUPTED;
        stunTicks = ticks;
        t = 0;
        held = null;
        play(HandAnim.INTERRUPTED);
    }

    /** Calcula salida y llegada del golpe. Se fija unos ticks antes de golpear: ahi nace la ventana de esquiva. */
    private void aim(ServerPlayer p) {
        Vec3 flat = new Vec3(p.getX() - owner.getX(), 0, p.getZ() - owner.getZ());
        Vec3 dir = flat.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = dir.yRot(move.angle() * Mth.DEG_TO_RAD);
        Vec3 feet = p.position();
        Vec3 chest = feet.add(0, 0.7, 0);
        switch (move.kind()) {
            case SWEEP, CROSS -> { start = chest.add(side.scale(5)); end = chest.subtract(side.scale(4)); }
            case SLAM, CRUSH -> { Vec3 at = feet.add(dir.yRot(move.angle() * Mth.DEG_TO_RAD).scale(move.spread())); start = at.add(0, 5.5, 0); end = at.add(0, -0.1, 0); }
            case THRUST, PUSH, GRAB -> { start = chest.subtract(side.scale(5)).add(0, 0.8, 0); end = chest.add(side.scale(1.2)); }
            case AMBUSH -> { start = feet.subtract(side.scale(3.5)).add(0, -0.4, 0); end = chest.add(0, 0.4, 0); }
            case CHASE -> { start = chest.subtract(side.scale(6)).add(0, 1.5, 0); end = chest; }
            case ENCIRCLE -> { start = feet.add(side.scale(move.spread())).add(0, 0.6, 0); end = start; }
        }
        start = clip(p.position().add(0, 1, 0), start);
    }

    /** Ningun golpe atraviesa paredes: el punto se recorta contra los bloques. */
    private Vec3 clip(Vec3 a, Vec3 b) {
        HitResult r = level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return r.getType() == HitResult.Type.MISS ? b : r.getLocation().add(a.subtract(b).normalize().scale(0.4));
    }

    /** Punto de la espalda de Petelgeuse del que salen los brazos. */
    private Vec3 anchor() {
        if (root != null) return root;
        double yaw = owner.yBodyRot * Mth.DEG_TO_RAD;
        double back = owner.isSpider() ? 0.8 : 0.2;
        return owner.position().add(Math.sin(yaw) * back, owner.isSpider() ? 3.2 : 1.1, -Math.cos(yaw) * back);
    }

    private Vec3 slot() {
        if (root != null) return root.add(0, 0.5, 0);
        double yaw = owner.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        double age = owner.tickCount * 0.055 + index * 1.7, size = owner.handSpread(), wild = owner.frenzied() ? 3.0 : 1.0;
        Vec3 anchor = anchor();
        Vec3 at = anchor.add(right.scale(-FAN[index][0] * size + Math.sin(age * 1.3 * wild) * 0.12 * wild))
            .add(0, FAN[index][1] * size + Math.sin(age * wild) * 0.15 * wild, 0)
            .add(back.scale(0.3 + Math.cos(age * 0.7 * wild) * 0.1 * wild));
        return clip(anchor, gesture(at, anchor, back)).subtract(0, 0.5, 0);      // nunca dentro de paredes ni techo de la cueva
    }

    /**
     * Las manos en reposo actuan juntas: una ola, un escudo delante de el, todas hacia el jugador o abiertas de par en par.
     * Sin gesto, una de ellas (que va rotando) se asoma hacia el jugador mas cercano, como si lo observara.
     */
    private Vec3 gesture(Vec3 at, Vec3 anchor, Vec3 back) {
        double t = owner.tickCount;
        return switch (owner.gesture()) {
            case WAVE -> at.add(0, Math.sin(t * 0.35 - index * 0.9) * 0.9, 0);
            case SHIELD -> anchor.add(at.subtract(anchor).scale(0.45)).subtract(back.scale(1.8)).add(0, 0.4, 0);
            case SPREAD -> anchor.add(at.subtract(anchor).scale(1.45));
            case REACH_OUT -> lean(at, 2.5 + Math.sin(t * 0.2 + index) * 0.5);
            case NONE -> (owner.tickCount / 160) % Petelgeuse.HANDS == index ? lean(at, 3.5 * Math.sin((owner.tickCount % 160) / 160.0 * Math.PI)) : at;
        };
    }

    private Vec3 lean(Vec3 at, double distance) {
        ServerPlayer p = null;                                               // solo participantes: nunca un espectador
        for (ServerPlayer f : owner.fighters()) if (p == null || f.distanceToSqr(owner) < p.distanceToSqr(owner)) p = f;
        if (p == null || p.distanceToSqr(owner) > 32 * 32) return at;
        Vec3 to = p.getEyePosition().subtract(at);
        return to.lengthSqr() < 1 ? at : at.add(to.normalize().scale(Math.min(distance, to.length() - 1)));
    }

    /** Orienta el brazo hacia la espalda, gira la palma hacia el frente de Petelgeuse y ajusta arco y muneca. */
    private void pose(Vec3 pos) {
        Vec3 d = pos.add(0, 0.5, 0).subtract(anchor());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        setYRot(yaw);
        setXRot(pitch);
        entityData.set(REACH, (float) Mth.clamp(d.length(), 0.6, 24));
        boolean rest = state == State.REST;
        double psi = yaw * Mth.DEG_TO_RAD, e = -pitch * Mth.DEG_TO_RAD, beta = owner.yBodyRot * Mth.DEG_TO_RAD;
        double nx = -Math.sin(beta), nz = Math.cos(beta);
        double lx = -Math.cos(psi) * nx - Math.sin(psi) * nz, ly = Math.sin(psi) * Math.sin(e) * nx - Math.cos(psi) * Math.sin(e) * nz;
        float roll = rest && lx * lx + ly * ly > 0.01 ? (float) (Mth.atan2(lx, -ly) * Mth.RAD_TO_DEG) : 0f;
        entityData.set(ROLL, entityData.get(ROLL) + Mth.wrapDegrees(roll - entityData.get(ROLL)) * 0.25f);
        entityData.set(BEND, Mth.lerp(0.2f, entityData.get(BEND), rest ? (float) FAN[index][3] : 0f));
        entityData.set(SAG, Mth.lerp(0.15f, entityData.get(SAG), rest ? (float) FAN[index][2] : 0.35f));
    }

    @Override
    public InterpolationHandler getInterpolation() { return interpolation; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (interpolation.hasActiveInterpolation()) interpolation.interpolate();
            return;
        }
        if (owner == null || owner.isRemoved() || owner.hand(index) != this) {
            discard();
            return;
        }
        if (immune > 0) immune--;
        ServerPlayer target = targetId == null ? null : ((ServerLevel) level()).getServer().getPlayerList().getPlayer(targetId);
        if (target != null && (!target.isAlive() || target.level() != level())) target = null;
        if (target == null && (state == State.WINDUP || state == State.ACTIVE)) cancel();
        Vec3 pos = position();
        t++;
        switch (state) {
            case REST -> {
                pos = pos.lerp(slot(), 0.25);
                if (root != null && t > 40) { discard(); return; }
                Banter.Gesture g = owner.gesture();                          // una sola postura a la vez: el frenesi manda
                HandAnim pose = owner.frenzied() ? HandAnim.FRENZY : g == Banter.Gesture.REACH_OUT ? HandAnim.POINT : g == Banter.Gesture.SHIELD ? HandAnim.THREAT : null;
                if (pose != null) {
                    if (entityData.get(ANIM) != pose.ordinal()) play(pose);
                    posing = true;
                } else if (posing) {
                    posing = false;
                    play(HandAnim.IDLE);
                } else if (t % 90 == 45 + index * 6) play(HandAnim.values()[new int[] {1, 2, 3, 9, 10, 11}[random.nextInt(6)]]);
                else if (t % 90 == 80 + index) play(index % 2 == 0 ? HandAnim.IDLE : HandAnim.IDLE_ALT);
            }
            case WINDUP -> {
                if (t < move.windup() - 7) aim(target);
                float u = Math.min(1f, t / (float) Math.max(1, move.windup() - 4));
                pos = from.lerp(start, u * u * (3 - 2 * u));
                if (t % 3 == 0) telegraph();
                if (t >= move.windup()) {
                    state = State.ACTIVE;
                    t = 0;
                    play(move.kind().act);
                    sound(PetelSounds.WHOOSH, 1.4f, move.kind() == Move.Kind.GRAB ? 0.75f : 0.9f + random.nextFloat() * 0.2f);
                }
            }
            case ACTIVE -> {
                if (move.kind() == Move.Kind.CHASE) {
                    Vec3 to = target.position().add(0, 0.9, 0).subtract(pos);
                    pos = clip(pos, pos.add(to.normalize().scale(Math.min(0.17, to.length()))));
                } else if (move.kind() == Move.Kind.ENCIRCLE) {
                    pos = start.add(0, Math.sin((t + index * 5) * 0.2) * 0.3, 0);
                } else if (held == null) {
                    float u = Math.min(1f, t / (float) move.active());
                    pos = clip(pos, start.lerp(end, u));
                }
                strike(pos);
                if (held != null) hold(pos);
                if (t >= move.active() + (held != null ? 28 : 0)) {
                    if (move.kind() == Move.Kind.SLAM || move.kind() == Move.Kind.CRUSH) impact(pos);
                    boolean grabbed = held != null;
                    held = null;
                    state = State.RECOVER;
                    t = 0;
                    play(grabbed ? HandAnim.RELEASE : HandAnim.RETREAT);
                }
            }
            case RECOVER -> {
                pos = pos.lerp(slot(), 0.07);
                if (t >= move.recover()) { state = State.REST; t = 0; play(HandAnim.IDLE); if (root != null) { discard(); return; } }
            }
            case INTERRUPTED -> {
                pos = pos.add(0, t < 20 ? -0.06 : 0, 0);
                if (t == stunTicks - 24) play(HandAnim.RECOVER);
                if (t >= stunTicks) { state = State.REST; t = 0; play(HandAnim.IDLE); if (root != null) { discard(); return; } }
            }
        }
        if (root == null && state != State.ACTIVE) pos = outOfBody(pos);
        entityData.set(OPEN, state == State.WINDUP || state == State.RECOVER);
        entityData.set(BACK_YAW, owner.yBodyRot);
        entityData.set(CURVED, root == null);
        setPos(pos.x, pos.y, pos.z);
        pose(pos);
    }

    /** Fuera de los golpes, la mano nunca se mete en el cuerpo del jefe: se la empuja hacia un costado. */
    private Vec3 outOfBody(Vec3 pos) {
        double min = owner.getBbWidth() / 2 + 1.1, dx = pos.x - owner.getX(), dz = pos.z - owner.getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (d >= min || pos.y + 0.8 < owner.getY() || pos.y > owner.getY() + owner.getBbHeight() + 0.2) return pos;
        if (d < 0.05) {
            double yaw = owner.yBodyRot * Mth.DEG_TO_RAD, side = index < 3 ? 1 : -1;
            dx = -Math.cos(yaw) * side;
            dz = -Math.sin(yaw) * side;
            d = 1;
        }
        return new Vec3(owner.getX() + dx / d * min, pos.y, owner.getZ() + dz / d * min);
    }

    private void telegraph() {
        ServerLevel level = (ServerLevel) level();
        boolean down = move.kind() == Move.Kind.SLAM || move.kind() == Move.Kind.CRUSH;
        for (int i = 0; i <= 5; i++) {
            Vec3 q = down ? end.add(Math.cos(i * 1.25) * 1.3, 0.2, Math.sin(i * 1.25) * 1.3) : start.lerp(end, i / 5.0);
            level.sendParticles(ParticleTypes.WITCH, q.x, q.y + (down ? 0 : 0.4), q.z, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    private void strike(Vec3 pos) {
        double r = move.kind() == Move.Kind.CRUSH ? 1.3 : move.kind() == Move.Kind.SLAM ? 1.0 : 0.7;
        Vec3 c = pos.add(0, 0.5, 0);
        for (ServerPlayer p : owner.fighters()) {
            if (hit.contains(p.getUUID()) || !p.getBoundingBox().inflate(r - 0.3).contains(c) || !p.hasLineOfSight(this)) continue;
            hit.add(p.getUUID());
            if (!p.hurtServer((ServerLevel) level(), level().damageSources().mobAttack(owner), move.damage())) continue;
            Vec3 k = end.subtract(start);
            k = new Vec3(k.x, 0, k.z).lengthSqr() < 0.01 ? p.position().subtract(owner.position()) : new Vec3(k.x, 0, k.z);
            double force = move.kind() == Move.Kind.PUSH ? 1.5 : move.kind() == Move.Kind.GRAB ? 0 : 0.6;
            Vec3 push = k.normalize().scale(force);
            p.push(push.x, move.kind() == Move.Kind.AMBUSH ? 0.6 : 0.25, push.z);
            p.hurtMarked = true;
            if (move.kind() == Move.Kind.GRAB) { held = p.getUUID(); t = move.active(); play(HandAnim.HOLD); }
            owner.onHandStruck(p);
        }
    }

    /** Agarre breve: tira del jugador hacia la mano sin teletransportarlo (la colision sigue mandando). */
    private void hold(Vec3 pos) {
        for (ServerPlayer p : owner.fighters()) {
            if (!p.getUUID().equals(held)) continue;
            Vec3 pull = pos.add(0, 0.2, 0).subtract(p.position()).scale(0.35);
            p.setDeltaMovement(pull.x, pull.y + 0.08, pull.z);
            p.fallDistance = 0;
            p.hurtMarked = true;
        }
    }

    private void impact(Vec3 pos) {
        ((ServerLevel) level()).sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y + 0.3, pos.z, 24, 0.8, 0.1, 0.8, 0.05);
        sound(PetelSounds.SLAM, 1.3f, 0.9f + random.nextFloat() * 0.2f);
    }

    private void sound(net.minecraft.sounds.SoundEvent e, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), e, SoundSource.HOSTILE, volume, pitch);
    }

    /** Solo se puede apuntar a la mano cuando golpearla sirve; el resto del tiempo no le tapa al jugador los golpes al jefe. */
    @Override public boolean isPickable() { return !isRemoved() && entityData.get(OPEN); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128 * 128; }

    /** Golpear una mano durante la preparacion o la recuperacion la interrumpe; nunca la destruye. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof ServerPlayer attacker) || owner == null) return false;
        // en el ultimo instante de la preparacion, el golpe es un contraataque
        if (immune == 0 && state == State.WINDUP && move != null && t >= move.windup() - 12 && owner.counter(attacker)) {
            immune = IMMUNE_TICKS;
            sound(PetelSounds.BREAK, 2f, 1.4f);
            level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.5, getZ(), 40, 0.5, 0.5, 0.5, 0.4);
            return true;
        }
        boolean window = immune == 0 && (state == State.WINDUP || state == State.RECOVER) && owner.interruptedHands() < 2;
        if (window) {
            state = State.INTERRUPTED;
            stunTicks = INTERRUPT_TICKS;
            t = 0;
            immune = IMMUNE_TICKS;
            held = null;
            play(HandAnim.INTERRUPTED);
            sound(PetelSounds.BREAK, 1.6f, 1f);
            level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.5, getZ(), 20, 0.4, 0.4, 0.4, 0.2);
            owner.onHandInterrupted();
        } else if (state != State.INTERRUPTED) {
            play(HandAnim.HIT);
            sound(PetelSounds.BREAK, 0.5f, 0.6f);
        }
        return window;
    }

    boolean interrupted() { return state == State.INTERRUPTED; }

    @Override protected void readAdditionalSaveData(ValueInput in) { }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<HandEntity>("hand", 4, test -> {
            HandEntity h = test.animatable();
            HandAnim a = HandAnim.values()[Math.floorMod(h.entityData.get(ANIM), HandAnim.values().length)];
            int seq = h.entityData.get(SEQ);
            if (seq != h.clientSeq) {
                h.clientSeq = seq;
                test.controller().reset();
            }
            test.setControllerSpeed(a.loop ? 0.85f + (h.getId() % 7) * 0.06f : 1f);
            return test.setAndContinue(a.loop ? RawAnimation.begin().thenLoop(a.id) : RawAnimation.begin().thenPlayAndHold(a.id));
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
