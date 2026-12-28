package com.mzcheckpoint.petelgeuse;

import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.RewindAware;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.dialogue.DialogueNet;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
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
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * El jefe. Cuatro fases, siete manos propias, cinematicas sincronizadas. Nunca muere: a 1 de vida queda DOWNED, a la espera
 * del final narrativo (todavia sin decidir); no entrega recompensas.
 */
public final class Petelgeuse extends Monster implements GeoEntity, RewindAware {
    public static final int DORMANT = 0, INTRO = 1, FIGHT = 2, TRANSFORM = 3, DOWNED = 4;
    public static final int HANDS = 7, INTRO_TICKS = 220, SWAP_TICK = 180, TRANSFORM_TICKS = 285;
    public static final double ARENA_RADIUS = 27, FIGHT_RADIUS = 34;
    private static final String LOCK = "petelgeuse";

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Petelgeuse.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Petelgeuse.class, EntityDataSerializers.INT);

    private static final String[] TRIGGERS = {"point", "command", "prepare", "laugh_soft", "laugh_mad", "madness_dance", "rupture", "false_fall", "hurt", "recover", "posture", "talk",
        "charge_windup", "leap", "descend", "net"};

    private static final String[][] TAUNTS = {
        {"Ah... qué diligencia la tuya, venir hasta aquí.", "Obsérvalo bien. Mis manos no conocen la pereza.", "¿Por qué tiemblas? Apenas estoy saludando."},
        {"¡La pereza! ¡Qué imperdonable pereza!", "¡Amor! ¡Todo por amor! ¡Ja, ja, ja!", "¡Más! ¡Esfuérzate más! ¡Hazme creer en tu diligencia!"},
        {"Este cuerpo... cruje... y aun así obedece.", "Mis dedos... ¿o son los tuyos? No importa.", "¡No me mires así! ¡Yo sigo siendo yo!"},
        {"¡Diligencia! ¡Ocho veces diligencia!", "¡No hay rincón de esta cueva que no alcance!", "¡Corre! ¡Corre y no seas perezoso!"}};

    private static final Set<UUID> SEEN_INTRO = new HashSet<>();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Petelgeuse Romanée-Conti"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
    private final HandEntity[] hands = new HandEntity[HANDS];
    private final List<Pending> pending = new ArrayList<>();

    private BlockPos center;
    private int stateTicks, cooldown = 60, emptyTicks, rearm = 100, specialTicks, stuckTicks;
    private Attacks current;
    private String lastAttack = "";
    private Vec3 dash = Vec3.ZERO, climbTo;
    private boolean ending;
    private final Set<UUID> dashHit = new HashSet<>();

    private record Pending(int at, Move move) { }
    private record Saved(int state, int phase, BlockPos center) { }

    public Petelgeuse(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ARMOR, 4);
    }

    @Override
    protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STATE, DORMANT);
        b.define(PHASE, 1);
    }

    public int state() { return entityData.get(STATE); }
    public int phase() { return entityData.get(PHASE); }
    public boolean isSpider() { return phase() == 4; }
    public boolean frenzied() { return state() == TRANSFORM; }
    public HandEntity hand(int i) { return hands[i]; }

    public void setCenter(BlockPos c) { center = c.immutable(); }

    private void setState(int s) {
        entityData.set(STATE, s);
        stateTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return entityData.get(PHASE) == 4 ? EntityDimensions.scalable(4.5f, 4.2f) : super.getDefaultDimensions(pose);
    }

    /** Jugadores que participan: vivos, en supervivencia/aventura y dentro de la arena. */
    public List<ServerPlayer> fighters() {
        List<ServerPlayer> out = new ArrayList<>();
        if (!(level() instanceof ServerLevel sl) || center == null) return out;
        for (ServerPlayer p : sl.players()) {
            double dx = p.getX() - center.getX() - 0.5, dz = p.getZ() - center.getZ() - 0.5, dy = p.getY() - center.getY();
            if (p.isAlive() && !p.isCreative() && !p.isSpectator() && dx * dx + dz * dz < FIGHT_RADIUS * FIGHT_RADIUS && dy > -6 && dy < 28) out.add(p);
        }
        return out;
    }

    private ServerPlayer nearest(List<ServerPlayer> list) {
        ServerPlayer best = null;
        for (ServerPlayer p : list) if (best == null || distanceToSqr(p) < distanceToSqr(best)) best = p;
        return best;
    }

    // ------------------------------------------------------------------ bucle del servidor

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel level) || isRemoved() || !isAlive()) return;
        if (center == null) center = blockPosition();
        stateTicks++;
        List<ServerPlayer> fighters = fighters();
        updateBar(fighters);
        keepInside();
        switch (state()) {
            case DORMANT -> dormant(fighters);
            case INTRO -> intro(level);
            case FIGHT -> fight(level, fighters);
            case TRANSFORM -> transform(level);
            default -> ending(level);
        }
        if ((state() == INTRO || state() == FIGHT || state() == TRANSFORM)) {
            emptyTicks = fighters.isEmpty() ? emptyTicks + 1 : 0;
            if (emptyTicks > 200) reset();                                   // todos huyeron o murieron
        }
    }

    private void dormant(List<ServerPlayer> fighters) {
        if (rearm > 0) { rearm--; return; }
        ServerPlayer p = nearest(fighters);
        if (p == null || distanceToSqr(p) > 24 * 24 || !hasLineOfSight(p)) return;
        ZeroCheckpoint.anchorAndLock(p.level().getServer(), LOCK);           // checkpoint ANTES del combate y ninguno nuevo durante
        lookAt(p);
        boolean fresh = false;
        for (ServerPlayer f : fighters) fresh |= SEEN_INTRO.add(f.getUUID());
        setState(INTRO);
        if (fresh) cine(fighters, 0);
        else stateTicks = INTRO_TICKS - 40;                                  // ya la vieron: version corta
    }

    private void intro(ServerLevel level) {
        getNavigation().stop();
        if (stateTicks == 1) darken(70);
        if (stateTicks >= 70 && stateTicks < 200 && stateTicks % 10 == 0) ring(level, 3.5);
        if (stateTicks < 40 && stateTicks % 13 == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 2f, 0.7f);
        if (stateTicks < 70 && stateTicks % 4 == 0) level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1, getZ(), 20, 2, 1, 2, 0.1);
        if (stateTicks == 42) sound(PetelSounds.CRACK, 2f, 0.8f);
        if (stateTicks == 75) { ensureHands(level); sound(PetelSounds.APPEAR, 2f, 1f); }
        if (stateTicks == 76) say("Ah... una visita.", 40);
        if (stateTicks == 122) say("Soy el Arzobispo del Pecado de la Pereza...", 55);
        if (stateTicks == 180) say("...Petelgeuse... Romanée-Conti... ¡desu!", 45);
        if (stateTicks == 196) sound(PetelSounds.LAUGH, 2.5f, 1f);
        if (stateTicks >= INTRO_TICKS) { setState(FIGHT); cooldown = 30; ensureHands(level); }
    }

    private void fight(ServerLevel level, List<ServerPlayer> fighters) {
        ensureHands(level);
        ServerPlayer target = nearest(fighters);
        if (target == null) { getNavigation().stop(); pending.clear(); return; }
        for (int i = pending.size() - 1; i >= 0; i--) {
            if (pending.get(i).at() > stateTicks) continue;
            assign(pending.remove(i).move(), fighters.get(random.nextInt(fighters.size())));
        }
        getLookControl().setLookAt(target, 30, 30);
        if (specialTicks > 0) { special(level, target, fighters); return; }
        move(target);
        if (stateTicks % 160 == 80) {
            say(TAUNTS[phase() - 1][random.nextInt(3)], 60);
            if (!isSpider()) triggerAnim("action", "talk");
        }
        if (--cooldown > 0) return;
        if (phase() == 1 && random.nextInt(4) == 0) triggerAnim("action", random.nextBoolean() ? "laugh_soft" : "posture");
        List<Attacks> pool = new ArrayList<>();
        boolean finale = phase() == 4 && getHealth() <= getMaxHealth() * 0.1f;
        for (Attacks a : Attacks.ALL)
            if (phase() >= a.minPhase() && phase() <= a.maxPhase() && !a.name().equals(lastAttack) && (finale || a.special() != Attacks.Special.FINAL_CHARGE)) pool.add(a);
        start(pool.get(random.nextInt(pool.size())), target);
    }

    private void start(Attacks a, ServerPlayer target) {
        current = a;
        lastAttack = a.name();
        cooldown = a.duration() - (phase() - 1) * 6;
        if (!a.body().isEmpty()) triggerAnim("action", a.body());
        for (Move m : a.moves()) pending.add(new Pending(stateTicks + m.delay(), m));
        dashHit.clear();
        switch (a.special()) {
            case CHARGE, FINAL_CHARGE -> specialTicks = a.special() == Attacks.Special.CHARGE ? 45 : 100;
            case LEAP -> specialTicks = 50;
            case CLIMB -> { climbTo = wallAnchor(); specialTicks = climbTo == null ? 50 : 100; }
            case ZIGZAG, ADVANCE -> specialTicks = 70;
            default -> specialTicks = 0;
        }
        sound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.6f, 0.55f + phase() * 0.05f);
    }

    /** Elige la mano pedida o, si esta interrumpida u ocupada, otra libre (asi reorganiza el patron). */
    private void assign(Move m, ServerPlayer p) {
        for (int k = 0; k < HANDS; k++) {
            HandEntity h = hands[(m.hand() + k) % HANDS];
            if (h != null && h.order(m, p)) return;
        }
    }

    private void move(ServerPlayer target) {
        double d = distanceTo(target);
        double speed = phase() == 1 ? 0.85 : phase() == 2 ? 1.25 : phase() == 3 ? 1.05 : 1.4;
        if (phase() == 2 && stateTicks % 50 == 0) {                          // cambios de direccion repentinos
            getNavigation().moveTo(center.getX() + random.nextInt(21) - 10, center.getY(), center.getZ() + random.nextInt(21) - 10, speed);
        } else if (d > (isSpider() ? 8 : 12)) {
            if (stateTicks % 10 == 0) getNavigation().moveTo(target, speed);
        } else if (d < 5 && !isSpider()) {
            getNavigation().stop();
        }
    }

    private void special(ServerLevel level, ServerPlayer target, List<ServerPlayer> fighters) {
        int left = --specialTicks;
        cooldown--;
        Vec3 to = target.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        flat = flat.lengthSqr() < 0.01 ? Vec3.ZERO : flat.normalize();
        switch (current.special()) {
            case ZIGZAG -> {
                if (left % 12 == 0) {
                    Vec3 side = new Vec3(-flat.z, 0, flat.x).scale((left / 12) % 2 == 0 ? 3 : -3);
                    getNavigation().moveTo(getX() + flat.x * 3 + side.x, getY(), getZ() + flat.z * 3 + side.z, 1.5);
                }
            }
            case ADVANCE -> { if (left % 8 == 0) getNavigation().moveTo(target, 1.1); }
            case CHARGE, FINAL_CHARGE -> {
                getNavigation().stop();
                int cycle = left % 45;
                if (cycle > 25) { dash = flat; faceVector(flat); level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.2, getZ(), 4, 0.8, 0.1, 0.8, 0.02); }
                else if (cycle > 3) {
                    setDeltaMovement(dash.x * 0.75, getDeltaMovement().y, dash.z * 0.75);
                    areaDamage(level, fighters, isSpider() ? 3.8 : 2.0, 10f, 1.4, dashHit);
                    if (horizontalCollision) specialTicks -= cycle - 3;       // choca con la roca y se detiene
                } else if (cycle == 3) dashHit.clear();
            }
            case LEAP -> {
                getNavigation().stop();
                if (left == 40) { setDeltaMovement(flat.x * Math.min(1.3, to.horizontalDistance() / 14), 0.95, flat.z * Math.min(1.3, to.horizontalDistance() / 14)); sound(PetelSounds.ROAR, 2f, 1.3f); }
                if (left < 34 && left > 0 && onGround()) { land(level, fighters); specialTicks = 0; }
            }
            case CLIMB -> {
                getNavigation().stop();
                if (climbTo == null) { specialTicks = 0; break; }
                if (left > 40) {
                    setNoGravity(true);
                    faceVector(climbTo.subtract(position()));                // de cara a la roca mientras sube
                    Vec3 step = climbTo.subtract(position());
                    setDeltaMovement(step.lengthSqr() > 0.2 ? step.normalize().scale(0.45) : Vec3.ZERO);
                } else if (left == 40) {
                    setNoGravity(false);
                    triggerAnim("action", "descend");
                    setDeltaMovement(flat.x * Math.min(1.5, to.horizontalDistance() / 16), 0.45, flat.z * Math.min(1.5, to.horizontalDistance() / 16));
                } else if (left < 34 && onGround()) { land(level, fighters); specialTicks = 0; }
            }
            default -> specialTicks = 0;
        }
        if (specialTicks <= 0) { specialTicks = 0; setNoGravity(false); }
    }

    private void land(ServerLevel level, List<ServerPlayer> fighters) {
        level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.3, getZ(), 60, 2.5, 0.1, 2.5, 0.1);
        sound(PetelSounds.SLAM, 2.5f, 0.6f);
        areaDamage(level, fighters, isSpider() ? 5.5 : 3.2, 11f, 1.2, new HashSet<>());
        triggerAnim("action", "hurt");
    }

    private void areaDamage(ServerLevel level, List<ServerPlayer> fighters, double radius, float damage, double force, Set<UUID> done) {
        for (ServerPlayer p : fighters) {
            if (done.contains(p.getUUID()) || distanceToSqr(p) > radius * radius || !hasLineOfSight(p)) continue;
            done.add(p.getUUID());
            if (!p.hurtServer(level, damageSources().mobAttack(this), damage)) continue;
            Vec3 k = p.position().subtract(position()).normalize().scale(force);
            p.push(k.x, 0.45, k.z);
            p.hurtMarked = true;
        }
    }

    /** Punto de pared real al que trepar: rayo horizontal desde el jefe; null si no hay pared alcanzable. */
    private Vec3 wallAnchor() {
        double a = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 8; i++, a += Math.PI / 4) {
            Vec3 from = position().add(0, 1.5, 0), dir = new Vec3(Math.cos(a), 0, Math.sin(a));
            HitResult hit = level().clip(new ClipContext(from, from.add(dir.scale(28)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(from) < 8) continue;
            Vec3 foot = hit.getLocation().subtract(dir.scale(3.5));
            Vec3 top = foot.add(0, 6, 0);
            if (level().clip(new ClipContext(foot, top, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) return top;
        }
        return null;
    }

    private void transform(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (stateTicks == 1) { say("¿Qué... es esto? Mi diligencia... ¡no cabe en este cuerpo!", 60); sound(SoundEvents.WARDEN_HEARTBEAT, 3f, 0.6f); darken(60); }
        if (stateTicks % 16 == 0 && stateTicks < SWAP_TICK) sound(PetelSounds.CRACK, 2f, 0.6f + stateTicks / 400f);
        if (stateTicks % 10 == 0) ring(level, 4.5 - stateTicks / 70.0);
        if (stateTicks % 4 == 0) level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 3 + stateTicks / 12, 0.6 + stateTicks / 160.0, 0.8, 0.6 + stateTicks / 160.0, 0.03);
        if (stateTicks == 80) { say("¡Mis manos! ¡Mis dedos! ¡Más! ¡MÁS!", 50); sound(PetelSounds.SCREAM, 3f, 1f); }
        if (stateTicks == SWAP_TICK) {
            entityData.set(PHASE, 4);
            refreshDimensions();
            getAttribute(Attributes.STEP_HEIGHT).setBaseValue(2.0);         // patas largas: pasa escalones de la cueva
            if (center != null && !level.noCollision(this)) setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);   // no cabe junto a la pared
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.5, getZ(), 160, 1.8, 1.4, 1.8, 0.15);
            sound(PetelSounds.ROAR, 3f, 0.85f);
        }
        if (stateTicks == 232) { say("¡Contempla! ¡La forma de la diligencia!", 50); sound(PetelSounds.ROAR, 3f, 1.15f); }
        if (stateTicks >= TRANSFORM_TICKS) { setState(FIGHT); cooldown = 20; for (HandEntity h : hands) if (h != null) h.play(HandAnim.THREAT); }
    }

    // ------------------------------------------------------------------ vida y fases

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        if (state() != FIGHT || !(source.getEntity() instanceof ServerPlayer)) return false;
        float floor = phase() == 4 ? 1f : getMaxHealth() * (1f - 0.25f * phase());
        float real = Math.min(Math.min(amount, 20f), getHealth() - floor);
        if (real <= 0) return false;
        boolean did = super.hurtServer(level, source, real);
        if (!did) return false;
        if (current == null || specialTicks == 0) triggerAnim("action", phase() == 3 && random.nextInt(3) == 0 ? "recover" : "hurt");
        if (getHealth() <= floor + 0.5f) nextPhase(floor);
        return true;
    }

    private void nextPhase(float floor) {
        setHealth(floor);
        pending.clear();
        specialTicks = 0;
        setNoGravity(false);
        for (HandEntity h : hands) if (h != null) h.cancel();
        if (phase() == 1) {
            entityData.set(PHASE, 2);
            triggerAnim("action", "laugh_mad");
            say("¡Ah! ¡Ahhh! ¡Mi cerebro... TIEMBLA!", 60);
            sound(PetelSounds.SCREAM, 3f, 0.85f);
            cooldown = 45;
        } else if (phase() == 2) {
            entityData.set(PHASE, 3);
            triggerAnim("action", "rupture");
            say("Este recipiente... se está quebrando... ¡qué maravilla!", 60);
            sound(PetelSounds.CRACK, 3f, 0.55f);
            cooldown = 45;
        } else if (phase() == 3) {
            setState(TRANSFORM);
            cine(fighters(), 1);
        } else {
            setState(DOWNED);                                                // final abierto: no muere ni entrega recompensas
            ending = true;
            for (HandEntity h : hands) if (h != null) h.play(HandAnim.RETREAT);
            CheckpointLock.unlock(LOCK);
            cine(fighters(), 2);
            say("Todavía... no... esto no... ha terminado...", 45);
        }
    }

    /** Final narrativo de 7,5 s: las manos se desvanecen y queda la amenaza en el aire. El desenlace definitivo no esta decidido. */
    private void ending(ServerLevel level) {
        getNavigation().stop();
        if (!ending) return;
        if (stateTicks < 50 && stateTicks % 5 == 0) for (HandEntity h : hands) if (h != null && !h.isRemoved()) level.sendParticles(ParticleTypes.SQUID_INK, h.getX(), h.getY() + 0.5, h.getZ(), 3, 0.2, 0.2, 0.2, 0.01);
        if (stateTicks == 50) { for (HandEntity h : hands) if (h != null) h.discard(); sound(PetelSounds.BREAK, 2f, 0.5f); }
        if (stateTicks == 55) say("Mis dedos... ¿por qué no me responden?", 45);
        if (stateTicks == 105) { say("La diligencia... no conoce final. Volveremos a vernos... ¡desu!", 45); sound(PetelSounds.LAUGH, 1.5f, 0.7f); }
        if (stateTicks >= 150) ending = false;
    }

    private void darken(int ticks) {
        for (ServerPlayer p : fighters()) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ticks, 0, false, false));
    }

    /** Anillo de llamas de alma: luz fria alrededor del jefe en las cinematicas. */
    private void ring(ServerLevel level, double radius) {
        for (int i = 0; i < 12; i++) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(i * Math.PI / 6) * radius, getY() + 0.1, getZ() + Math.sin(i * Math.PI / 6) * radius, 2, 0.05, 0.2, 0.05, 0.005);
    }

    /** Vuelve al estado inicial: sin manos, vida completa, checkpoints libres. */
    public void reset() {
        pending.clear();
        specialTicks = 0;
        emptyTicks = 0;
        rearm = 200;
        current = null;
        ending = false;
        setNoGravity(false);
        for (int i = 0; i < HANDS; i++) { if (hands[i] != null) hands[i].discard(); hands[i] = null; }
        entityData.set(PHASE, 1);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1);
        refreshDimensions();
        setState(DORMANT);
        setHealth(getMaxHealth());
        getNavigation().stop();
        if (center != null) setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
        bar.removeAllPlayers();
        CheckpointLock.unlock(LOCK);
    }

    /** Solo para pruebas (/zeropetel fase n). */
    public void debugPhase(int n) {
        if (state() != FIGHT || n <= phase()) return;
        while (state() == FIGHT && phase() < n) nextPhase(getMaxHealth() * (1f - 0.25f * phase()));
    }

    void onHandInterrupted() {
        cooldown = Math.min(cooldown, 30);                                   // reorganiza: nuevo patron antes
        if (specialTicks == 0) triggerAnim("action", "hurt");
    }

    int interruptedHands() {
        int n = 0;
        for (HandEntity h : hands) if (h != null && h.interrupted()) n++;
        return n;
    }

    private void ensureHands(ServerLevel level) {
        for (int i = 0; i < HANDS; i++) {
            if (hands[i] != null && !hands[i].isRemoved()) continue;
            HandEntity h = PetelEntities.HAND.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
            if (h == null) continue;
            h.setPos(getX(), getY() + 1, getZ());
            h.bind(this, i);
            hands[i] = h;
            level.addFreshEntity(h);
        }
    }

    private void keepInside() {
        if (center == null || state() == DOWNED) return;
        double dx = getX() - center.getX() - 0.5, dz = getZ() - center.getZ() - 0.5;
        stuckTicks = isInWall() ? stuckTicks + 1 : 0;
        if (dx * dx + dz * dz > ARENA_RADIUS * ARENA_RADIUS || getY() < center.getY() - 6 || getY() > center.getY() + 24 || stuckTicks > 20) {
            setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
            setDeltaMovement(Vec3.ZERO);
            setNoGravity(false);
            specialTicks = 0;
            getNavigation().stop();
        }
    }

    private void updateBar(List<ServerPlayer> fighters) {
        boolean show = state() == FIGHT || state() == TRANSFORM;
        bar.setProgress(Math.max(0f, getHealth() / getMaxHealth()));
        for (ServerPlayer p : new ArrayList<>(bar.getPlayers())) if (!show || !fighters.contains(p)) bar.removePlayer(p);
        if (show) for (ServerPlayer p : fighters) bar.addPlayer(p);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            bar.removeAllPlayers();
            for (HandEntity h : hands) if (h != null) h.discard();
            if (state() != DORMANT && state() != DOWNED) CheckpointLock.unlock(LOCK);
        }
        super.remove(reason);
    }

    private void cine(List<ServerPlayer> players, int kind) {
        for (ServerPlayer p : players)
            if (ServerPlayNetworking.canSend(p, PetelCinePayload.TYPE)) ServerPlayNetworking.send(p, new PetelCinePayload(kind, getX(), getY(), getZ(), getYRot()));
    }

    /** Durante una cinematica los participantes no reciben dano (tienen los controles bloqueados). */
    public boolean inCinematic() { return state() == INTRO || state() == TRANSFORM || state() == DOWNED && ending; }

    private void say(String text, int ticks) {
        sound(PetelSounds.MURMUR, 2f, isSpider() ? 0.7f : 0.95f + random.nextFloat() * 0.15f);
        for (ServerPlayer p : fighters()) DialogueNet.subtitle(p, 2, "Petelgeuse", text, ticks);
    }

    private void sound(SoundEvent e, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), e, SoundSource.HOSTILE, volume, pitch);
    }

    private void lookAt(ServerPlayer p) { faceVector(p.position().subtract(position())); }

    private void faceVector(Vec3 v) {
        if (v.horizontalDistanceSqr() < 0.001) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override public boolean removeWhenFarAway(double distSq) { return false; }
    @Override public boolean causeFallDamage(double distance, float multiplier, DamageSource source) { return false; }

    // ------------------------------------------------------------------ persistencia y Return by Death

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("PetelState", state());
        out.putInt("PetelPhase", phase());
        if (center != null) { out.putInt("CenterX", center.getX()); out.putInt("CenterY", center.getY()); out.putInt("CenterZ", center.getZ()); out.putBoolean("HasCenter", true); }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        if (in.getBooleanOr("HasCenter", false)) center = new BlockPos(in.getIntOr("CenterX", 0), in.getIntOr("CenterY", 0), in.getIntOr("CenterZ", 0));
        apply(in.getIntOr("PetelState", DORMANT), in.getIntOr("PetelPhase", 1));
    }

    /** Un combate a medias nunca se reanuda a medias: vuelve a empezar. Solo DOWNED se conserva. */
    private void apply(int state, int phase) {
        ending = false;
        if (state == DOWNED) { entityData.set(PHASE, phase); entityData.set(STATE, DOWNED); return; }
        entityData.set(PHASE, 1);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1);
        entityData.set(STATE, DORMANT);
        setHealth(getMaxHealth());
        rearm = 200;
    }

    @Override public Object rewindState() { return new Saved(state(), phase(), center); }

    @Override
    public void restoreRewind(Object o) {
        if (!(o instanceof Saved s)) return;
        center = s.center();
        apply(s.state(), s.phase());
    }

    // ------------------------------------------------------------------ animacion

    private static RawAnimation loop(String n) { return RawAnimation.begin().thenLoop(n); }
    private static RawAnimation hold(String n) { return RawAnimation.begin().thenPlayAndHold(n); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Petelgeuse>("base", 6, test -> {
            Petelgeuse p = test.animatable();
            boolean spider = p.isSpider();
            int s = p.state();
            if (s == INTRO) return test.setAndContinue(hold("intro"));
            if (s == TRANSFORM) return test.setAndContinue(hold(spider ? "reveal" : "transform"));
            if (s == DOWNED) return test.setAndContinue(hold("down"));
            if (s == DORMANT) return test.setAndContinue(spider ? loop("idle") : hold("intro_pose"));
            boolean moving = test.isMoving();
            String prefix = !spider && p.phase() == 2 ? "p2_" : !spider && p.phase() == 3 ? "p3_" : "";
            if (spider && p.getDeltaMovement().y > 0.05) return test.setAndContinue(loop("climb"));
            return test.setAndContinue(loop(prefix + (moving ? "walk" : "idle")));
        }));
        AnimationController<Petelgeuse> action = new AnimationController<Petelgeuse>("action", 3, test -> PlayState.STOP);
        for (String n : TRIGGERS) action.triggerableAnim(n, RawAnimation.begin().thenPlay(n));
        controllers.add(action);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
