package com.mzcheckpoint.petelgeuse;

import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.RewindAware;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.soul.SoulService;
import com.mzcheckpoint.soul.SoulObservation;
import com.mzcheckpoint.soul.SoulModel;
import com.mzcheckpoint.soul.OdLagnaRecord;
import com.mzcheckpoint.encyclopedia.Encyclopedia;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import software.bernie.geckolib.animation.object.LoopType;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * El jefe, en tres fases muy distintas:
 *   1 (100-60 %) El Arzobispo de la Pereza: camina, la cueva responde y las Manos Invisibles atacan.
 *   2 (60-25 %)  La Posesion: manos por toda la sala, escombros, derrumbes, los Dedos y momentos suspendido.
 *   3 (25-0 %)   La Arana de la Locura: sin manos sueltas; golpea con sus propias patas, trepa y cae desde el techo.
 * Nunca muere: a 1 de vida queda derribado y hay un final; no entrega recompensas.
 */
public final class Petelgeuse extends Monster implements GeoEntity, RewindAware {
    public static final int DORMANT = 0, INTRO = 1, FIGHT = 2, TRANSFORM = 3, DOWNED = 4, ESCAPE = 5;
    /** Postura sostenida que el cliente debe animar. */
    private static final int ACT_NONE = 0, ACT_CEILING = 1, ACT_EXPOSED = 2, ACT_FLOAT = 3, ACT_WALL = 4, ACT_SHORT = 5;
    public static final int HANDS = 7, INTRO_TICKS = 220, POSSESSION_TICKS = 180, SWAP_TICK = 180, TRANSFORM_TICKS = 285, ENDING_TICKS = 60;
    public static final double ARENA_RADIUS = 27, FIGHT_RADIUS = 42;       // incluye los huecos que abre el derrumbe
    private static final String LOCK = "petelgeuse";

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Petelgeuse.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Petelgeuse.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Petelgeuse.class, EntityDataSerializers.INT);

    private static final String[] TRIGGERS = {"point", "command", "prepare", "laugh_soft", "laugh_mad", "madness_dance", "rupture", "false_fall", "hurt", "recover", "posture", "talk", "stare",
        "charge_windup", "leap", "descend", "net", "stab_r", "stab_l", "slam_front", "sweep_legs", "stomp", "combo",
        "bite_fingers", "neck_tilt", "contort"};

    private static final String[][] TAUNTS = {
        {"Ah... qué diligencia la tuya, venir hasta aquí.", "Obsérvalo bien. Mis manos no conocen la pereza.", "¿Por qué tiemblas? Apenas estoy saludando."},
        {"¡La pereza! ¡Qué imperdonable pereza!", "¡Mis Dedos! ¡Demuestren su diligencia!", "¡No hay rincón de esta cueva que no alcance!"},
        {"¡Diligencia! ¡Ocho veces diligencia!", "¡Este cuerpo ya no necesita manos prestadas!", "¡Corre! ¡Corre y no seas perezoso!"}};

    private static final Set<UUID> SEEN_INTRO = new HashSet<>();

    /** Quienes estan peleando ahora y cuantas veces cada uno volvio por Return by Death. Fuera del jefe: sobrevive al rebobinado. */
    private static final Set<UUID> ENGAGED = new HashSet<>();
    private static final java.util.Map<UUID, Integer> RETURNS = new java.util.HashMap<>();

    static void forgetIntros() {                                    // otro mundo, otra primera vez
        SEEN_INTRO.clear();
        ENGAGED.clear();
        RETURNS.clear();
    }

    /** Return by Death: si quien lo activo estaba peleando con el, lo va a notar en el proximo intento. */
    static void rememberReturn(UUID owner) {
        if (owner != null && ENGAGED.remove(owner)) RETURNS.merge(owner, 1, Integer::sum);
    }

    private int returnsOf(List<ServerPlayer> fighters) {
        int n = 0;
        for (ServerPlayer p : fighters) n = Math.max(n, RETURNS.getOrDefault(p.getUUID(), 0));
        return n;
    }

    /** Ataques de la forma aracnida: todos con sus propias patas. */
    private enum Spider { STAB, SLAM, SWEEP, STOMP, COMBO, CHARGE, LEAP, CEILING, QUAKE, WALL, HANDS }
    private enum Move3 { NONE, CHARGE, LEAP, CEILING, SUSPEND, WALL }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> barViewers = new HashSet<>();         // quienes tienen la barra propia (la dibuja PetelBarClient)
    private final HandEntity[] hands = new HandEntity[HANDS];
    private final List<Pending> pending = new ArrayList<>();
    private final Stage stage = new Stage(this);
    private final Banter banter = new Banter(this);
    private final Escape escape = new Escape(this, stage);

    private BlockPos center;
    private int stateTicks, cooldown = 60, emptyTicks, rearm = 100, specialTicks, busyTicks, exposedTicks, combo, stuckTicks;
    private Attacks current;
    private String lastAttack = "";
    private Spider lastSpider;
    private Move3 special = Move3.NONE;
    private int zigzag;                 // 0 nada, 1 zigzag, 2 avance (ataques de manos que ademas mueven al jefe)
    private Vec3 dash = Vec3.ZERO, ceiling;
    private final Set<UUID> dashHit = new HashSet<>();
    private boolean ending;
    private static final int FIRST_RAIN = 500, RAIN_EVERY = 700;
    private int nextRain = FIRST_RAIN;
    private boolean remembers;       // ya volvieron contra el: varia sus ataques

    private record Pending(int at, Move move) { }
    private record Saved(int state, int phase, BlockPos center) { }

    public Petelgeuse(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.MOVEMENT_SPEED, 0.22)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ARMOR, 4);
    }

    @Override
    protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STATE, DORMANT);
        b.define(PHASE, 1);
        b.define(ACT, ACT_NONE);
    }

    public int state() { return entityData.get(STATE); }
    public int phase() { return entityData.get(PHASE); }
    private int act() { return entityData.get(ACT); }
    /** Colgado de una pared o del techo, o en el aire: las patas no se ajustan al suelo (lo usa el renderizador). */
    public boolean clinging() { return act() == ACT_CEILING || act() == ACT_WALL || !onGround() && getDeltaMovement().y > 0.2; }
    Banter.Gesture gesture() { return banter.gesture(); }
    public boolean isSpider() { return phase() == 3; }
    public boolean frenzied() { return state() == TRANSFORM || special == Move3.SUSPEND; }
    public HandEntity hand(int i) { return hands[i]; }

    /** Cuanto se abren las manos en reposo: rodean al jefe al transformarse y ocupan la sala en la posesion. */
    double handSpread() {
        if (state() == TRANSFORM) return phase() == 2 ? 0.45 : stateTicks < 40 ? 1.0 : 2.7;
        return special == Move3.SUSPEND ? 2.7 : phase() == 2 ? 1.35 : 1.0;
    }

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
        return entityData.get(PHASE) == 3 ? EntityDimensions.scalable(4.5f, 4.2f) : super.getDefaultDimensions(pose);
    }

    /** Jugadores que participan: vivos, en supervivencia/aventura y dentro de la arena. */
    public List<ServerPlayer> fighters() {
        List<ServerPlayer> out = new ArrayList<>();
        if (!(level() instanceof ServerLevel sl) || center == null) return out;
        for (ServerPlayer p : sl.players()) {
            double dx = p.getX() - center.getX() - 0.5, dz = p.getZ() - center.getZ() - 0.5, dy = p.getY() - center.getY();
            if (p.isAlive() && !p.isSpectator() && dx * dx + dz * dz < FIGHT_RADIUS * FIGHT_RADIUS && dy > -6 && dy < 28) out.add(p);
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
            case DORMANT -> {
                stage.restore(level, center);                               // no hace nada si la cueva esta intacta
                if (tickCount == 20) stage.clearRubble(level);
                dormant(fighters);
            }
            case INTRO -> intro(level);
            case FIGHT -> fight(level, fighters);
            case TRANSFORM -> transform(level);
            case ESCAPE -> { if (!escape.tick(level)) finishEscape(level); }
            default -> ending(level);
        }
        stage.tickLights(level);
        if (state() != ESCAPE) stage.music(level, fighters, state() == FIGHT ? phase() : 0);
        if (state() == FIGHT) stage.update(level, fighters);
        if (state() == INTRO || state() == FIGHT || state() == TRANSFORM) {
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
        else {                                                               // ya la vieron: version corta, sin camara
            stateTicks = INTRO_TICKS - 40;
            entityData.set(ACT, ACT_SHORT);
        }
    }

    private void intro(ServerLevel level) {
        getNavigation().stop();
        if (stateTicks == 1) darken(70);
        if (stateTicks >= 70 && stateTicks < 200 && stateTicks % 10 == 0) ring(level, 3.5);
        if (stateTicks < 40 && stateTicks % 13 == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 2f, 0.7f);
        if (stateTicks < 70 && stateTicks % 4 == 0) level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1, getZ(), 20, 2, 1, 2, 0.1);
        if (stateTicks == 30 || stateTicks == 58 || stateTicks == 100) knock(level);          // la cueva responde
        if (stateTicks == 42) sound(PetelSounds.CRACK, 2f, 0.8f);
        if (stateTicks == 30 || stateTicks == 100) stage.flicker(level, center, 35);          // las antorchas tiemblan
        if (stateTicks == 75) { ensureHands(level); sound(PetelSounds.APPEAR, 2f, 1f); }
        if (stateTicks == 76) say("Ah... una visita.", 40);
        if (stateTicks == 122) say("Soy el Arzobispo del Pecado de la Pereza...", 55);
        if (stateTicks == 180) say("...Petelgeuse... Romanée-Conti... ¡desu!", 45);
        if (stateTicks == 196) sound(PetelSounds.LAUGH, 2.5f, 1f);
        if (stateTicks >= INTRO_TICKS) {
            setState(FIGHT);
            entityData.set(ACT, ACT_NONE);
            for (ServerPlayer p : fighters()) Encyclopedia.discover(p, "history/petelgeuse");
            cooldown = 50;
            combo = 0;
            ensureHands(level);
            stage.title(fighters(), "Fase I", "El Arzobispo de la Pereza");
            int returns = returnsOf(fighters());
            remembers = returns > 0;
            if (remembers) {
                say(returns == 1 ? "Ese hedor... ¡apestas a la Bruja! ¡Esto ya lo vivimos!" : "¡Otra vez tú! ¡El olor de la Bruja se vuelve insoportable!", 60);
                nextRain = FIRST_RAIN / 2;
            }
        }
    }

    // ------------------------------------------------------------------ combate

    private void fight(ServerLevel level, List<ServerPlayer> fighters) {
        if (!isSpider()) ensureHands(level);
        ServerPlayer target = nearest(fighters);
        if (target == null) { getNavigation().stop(); pending.clear(); return; }
        for (ServerPlayer p : fighters) ENGAGED.add(p.getUUID());
        for (int i = pending.size() - 1; i >= 0; i--) {
            if (pending.get(i).at() > stateTicks) continue;
            assign(pending.remove(i).move(), fighters.get(random.nextInt(fighters.size())));
        }
        ambience(level, fighters);
        banter.tick(fighters, target, exposedTicks > 0 || busyTicks > 0 || special != Move3.NONE || !pending.isEmpty());
        if (exposedTicks > 0) {                                              // ventana de contraataque
            getNavigation().stop();
            if (--exposedTicks == 0) {
                entityData.set(ACT, ACT_NONE);
                cooldown = 30;
                if (phase() == 2) takeRefuge(level);
            }
            else if (exposedTicks % 8 == 0) level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight(), getZ(), 6, 0.5, 0.2, 0.5, 0.05);
            return;
        }
        getLookControl().setLookAt(target, 30, 30);
        if (special != Move3.NONE) { special(level, target, fighters); return; }
        if (busyTicks > 0) { busyTicks--; getNavigation().stop(); return; }
        if (zigzag != 0) wander(target);
        move(target);
        if (stateTicks % 340 == 170 && banter.gesture() == Banter.Gesture.NONE && banter.silent()) {
            banter.gesture(Banter.Gesture.WAVE, 40);
            say(TAUNTS[phase() - 1][random.nextInt(3)], 60);
            if (!isSpider()) triggerAnim("action", "talk");
        }
        if (--cooldown > 0) return;
        zigzag = 0;
        if (isSpider()) spiderAttack(level, target, fighters);
        else if (stateTicks >= nextRain && pending.isEmpty()) handRain(target);
        else if (combo >= (phase() == 1 ? 3 : 4)) signature(level, target);
        else handAttack(target);
    }

    private void handAttack(ServerPlayer target) {
        List<Attacks> pool = new ArrayList<>();
        for (Attacks a : Attacks.ALL) if (phase() >= a.minPhase() && phase() <= a.maxPhase() && !a.name().equals(lastAttack)) pool.add(a);
        Attacks a = pool.get(random.nextInt(pool.size()));
        current = a;
        lastAttack = a.name();
        combo++;
        // ritmo propio: en la I hace pausas teatrales; en la II a veces encadena sin respiro
        cooldown = a.duration() + (phase() == 1 ? 55 : random.nextInt(3) == 0 ? 18 : 45);
        if (!a.body().isEmpty()) triggerAnim("action", a.body());
        boolean mirrored = remembers && random.nextBoolean();                // no se puede memorizar: entra por el otro lado
        for (Move m : a.moves()) {
            Move used = mirrored ? new Move(m.delay(), m.hand(), m.kind(), m.windup(), m.active(), m.recover(), m.damage(), -m.angle(), m.spread()) : m;
            pending.add(new Pending(stateTicks + used.delay() * 6 / 5, used));
        }
        zigzag = a.special() == Attacks.Special.ZIGZAG ? 1 : a.special() == Attacks.Special.ADVANCE ? 2 : 0;
        sound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.6f, 0.55f + phase() * 0.05f);
        if (phase() == 2 && combo == 2) {                                    // dominio invisible: las manos mueven la sala
            triggerAnim("action", "command");
            ServerLevel level = (ServerLevel) level();
            stage.clearRubble(level);
            stage.raiseRubble(level, center, fighters(), 4, random.nextDouble() * Math.PI);
        }
    }

    /** El remate de cada tanda: la escena propia de la fase, seguida de una apertura. */
    private void signature(ServerLevel level, ServerPlayer target) {
        combo = 0;
        for (HandEntity h : hands) if (h != null) h.cancel();
        getNavigation().stop();
        if (phase() == 1) {                                                  // se queda quieto, te mira... y la mano aparece detras
            lookAt(target);
            triggerAnim("action", "stare");
            say("...¿Por qué no miras detrás de ti?", 50);
            darken(45);
            pending.add(new Pending(stateTicks + 35, new Move(0, 6, Move.Kind.AMBUSH, 42, 12, 30, 9f, 180, 0)));
            busyTicks = 100;
            cooldown = 0;
            exposeAfter = stateTicks + 100;
        } else {                                                             // queda suspendido y las manos ocupan toda la sala
            special = Move3.SUSPEND;
            specialTicks = 150;
            entityData.set(ACT, ACT_FLOAT);
            say("¡Contempla una Autoridad sin límites!", 60);
            sound(PetelSounds.SCREAM, 3f, 0.9f);
            stage.title(fighters(), "", "La sala entera le pertenece");
        }
    }

    /** Las siete manos se juntan en lo alto y caen una tras otra sobre zonas marcadas; despues queda agotado. */
    private void handRain(ServerPlayer target) {
        nextRain = stateTicks + RAIN_EVERY;
        combo = 0;
        zigzag = 0;
        for (HandEntity h : hands) if (h != null) h.cancel();
        for (int i = 0; i < HANDS; i++)
            pending.add(new Pending(stateTicks + 12 + i * 6, new Move(0, i, Move.Kind.CRUSH, 46, 16, 30, 7f, i * 360f / HANDS, i == 0 ? 0f : 4f)));
        busyTicks = 140;
        cooldown = 20;
        exposeAfter = stateTicks + 150;
        getNavigation().stop();
        lookAt(target);
        triggerAnim("action", "command");
        say("¡Siete manos! ¡Siete veces mi diligencia!", 50);
        sound(PetelSounds.SCREAM, 3f, 0.7f);
        stage.title(fighters(), "", "¡Sal de las marcas!");
    }

    /** Golpe justo antes del impacto: la mano se enrosca y lo arrastra hasta quien la golpeo. */
    boolean counter(ServerPlayer p) {
        if (state() != FIGHT || exposedTicks > 0 || special != Move3.NONE || isSpider() || !(level() instanceof ServerLevel level)) return false;
        Vec3 from = position(), flat = new Vec3(getX() - p.getX(), 0, getZ() - p.getZ());
        Vec3 to = flat.length() > 2.5 ? p.position().add(flat.normalize().scale(2.5)) : from;
        if (fits(level, to)) {
            for (int i = 1; i <= 12; i++) {
                Vec3 q = from.lerp(to, i / 12.0);
                level.sendParticles(ParticleTypes.SQUID_INK, q.x, q.y + 1, q.z, 4, 0.2, 0.2, 0.2, 0.01);
            }
            setPos(to.x, to.y, to.z);
        }
        exposeAfter = 0;
        expose(80);
        stage.title(fighters(), "", "¡Contraataque!");
        say("¿¡Mi propia mano!? ¡Suéltame!", 40);
        return true;
    }

    private boolean fits(ServerLevel level, Vec3 at) {
        return Math.hypot(at.x - center.getX() - 0.5, at.z - center.getZ() - 0.5) < ARENA_RADIUS - 2
            && level.noCollision(this, getBoundingBox().move(at.subtract(position())));
    }

    /** Fase II: tras quedar expuesto salta al cuerpo de un Dedo vivo y recupera algo. Sin Dedos no tiene a donde ir. */
    private void takeRefuge(ServerLevel level) {
        Vec3 at = stage.takeFinger(level, a -> fits(level, a));
        if (at == null) return;
        level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 60, 0.5, 0.8, 0.5, 0.08);
        setPos(at.x, at.y, at.z);
        setHealth(Math.min(getHealth() + 25, getMaxHealth() * 0.6f));
        level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 1, at.z, 60, 0.5, 0.8, 0.5, 0.08);
        sound(PetelSounds.LAUGH, 2.5f, 0.9f);
        say(stage.hasFingers() ? "¡Este cuerpo ya no me sirve! ¡Dedo mío, recíbeme!" : "Mi último Dedo... ¡no importa! ¡Seré diligente!", 55);
    }

    private int exposeAfter;

    private void expose(int ticks) {
        if (phase() == 2 && !stage.hasFingers()) ticks += 40;                // sin refugios tarda mas en reponerse
        exposeAfter = 0;
        exposedTicks = ticks;
        special = Move3.NONE;
        specialTicks = 0;
        busyTicks = 0;
        pending.clear();
        setNoGravity(false);
        entityData.set(ACT, ACT_EXPOSED);
        for (HandEntity h : hands) if (h != null) h.droop(ticks);
        sound(SoundEvents.WARDEN_HEARTBEAT, 2f, 1.2f);
        for (ServerPlayer p : fighters()) p.displayClientMessage(Component.literal("¡Está expuesto! ¡Ataca!"), true);
        banter.exposed();
    }

    /** La cueva responde: golpes en las paredes, penumbra y, en la posesion, piedras que caen. */
    private void ambience(ServerLevel level, List<ServerPlayer> fighters) {
        if (exposeAfter > 0 && stateTicks >= exposeAfter) { exposeAfter = 0; expose(90); }
        if (phase() == 1 && stateTicks % 130 == 60) { knock(level); stage.flicker(level, center, 30); }
        if (phase() == 1 && stateTicks % 480 == 300) darken(50);
        if (!isSpider() && special == Move3.NONE && busyTicks == 0 && stateTicks % 130 == 100) hurlRock(level, fighters);
        atmosphere(level, fighters);
        if (phase() == 2) {
            stage.driveFingers(fighters);
            if (stateTicks % 190 == 95) rocks(fighters, 3);
        }
    }

    /** Manos libres arrancan roca del suelo y la arrojan: una en la fase I, dos en la II. */
    private void hurlRock(ServerLevel level, List<ServerPlayer> fighters) {
        int left = phase() == 2 ? 2 : 1;
        for (HandEntity h : hands) {
            if (left == 0) return;
            if (h == null || h.isRemoved() || h.isBusy()) continue;
            h.play(HandAnim.PUSH);
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.COBBLED_DEEPSLATE.defaultBlockState()),
                h.getX(), center.getY() + 0.3, h.getZ(), 40, 0.7, 0.2, 0.7, 0.15);
            stage.throwRock(level, h.position().add(0, 0.5, 0), fighters.get(random.nextInt(fighters.size())).position(), 30 + (2 - left) * 10);
            left--;
        }
    }

    /** El ambiente crece con las fases: niebla violeta, luces que fallan y, con la arana, el suelo que tiembla. */
    private void atmosphere(ServerLevel level, List<ServerPlayer> fighters) {
        if (phase() >= 2) {
            if (stateTicks % 8 == 0) for (ServerPlayer p : fighters) {
                level.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 0.5, p.getZ(), 14, 7, 0.8, 7, 0.1);
                level.sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 0.3, p.getZ(), 5, 8, 0.3, 8, 0);
            }
            if (stateTicks % 300 == 150) stage.flicker(level, center, 60);
        }
        if (isSpider() && onGround() && getDeltaMovement().horizontalDistanceSqr() > 0.002 && stateTicks % 12 == 0) {
            sound(PetelSounds.SLAM, 1.2f, 0.45f);
            for (ServerPlayer p : fighters)
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.COBBLED_DEEPSLATE.defaultBlockState()),
                    p.getX(), p.getY() + 0.1, p.getZ(), 10, 2.5, 0.05, 2.5, 0.05);
        }
    }

    /** Fase III: manos que salen de las paredes (no de su espalda), cierran el paso y lo dejan listo para embestir. */
    private void cornerWithHands(ServerLevel level, ServerPlayer target, List<ServerPlayer> fighters) {
        discardHands();
        stage.clearRubble(level);
        stage.raiseRubble(level, center, fighters, 4, random.nextDouble() * Math.PI);
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) {
            Vec3 from = target.position().add(0, 1.5, 0), dir = new Vec3(Math.cos(turn + i * 2.1), 0, Math.sin(turn + i * 2.1));
            HitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(20)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            Vec3 root = hit.getLocation().subtract(dir.scale(0.6));
            HandEntity h = PetelEntities.HAND.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
            if (h == null) continue;
            h.setPos(root.x, root.y, root.z);
            h.bind(this, i);
            h.root(root);
            hands[i] = h;
            level.addFreshEntity(h);
            h.order(new Move(0, i, i == 2 ? Move.Kind.GRAB : Move.Kind.THRUST, 30 + i * 12, 14, 20, 7f, i * 120f, 0), target);
        }
        say("¡No hay salida! ¡Mis manos cierran cada camino!", 50);
    }

    /** Trepa a una pared real, se agarra y se lanza desde ahi. */
    private void startWall(ServerLevel level) {
        double a = random.nextDouble() * Math.PI * 2;
        Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a)), from = new Vec3(center.getX() + 0.5, center.getY() + 7, center.getZ() + 0.5);
        HitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(34)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double reach = Math.min(24, Math.max(6, hit.getLocation().distanceTo(from) - 3.5));
        ceiling = from.add(dir.scale(reach));
        special = Move3.WALL;
        specialTicks = 130;
        setNoGravity(true);
        getNavigation().stop();
        stage.title(fighters(), "", "Trepa por la pared");
    }

    /** Un golpe en una pared real, con polvo: algo invisible anda cerca. */
    private void knock(ServerLevel level) {
        double a = random.nextDouble() * Math.PI * 2;
        Vec3 from = new Vec3(center.getX() + 0.5, center.getY() + 2 + random.nextInt(5), center.getZ() + 0.5);
        HitResult hit = level.clip(new ClipContext(from, from.add(Math.cos(a) * 34, 0, Math.sin(a) * 34), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 at = hit.getLocation();
        level.playSound(null, at.x, at.y, at.z, PetelSounds.SLAM, SoundSource.HOSTILE, 2.2f, 0.5f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 30, 0.6, 0.6, 0.6, 0.02);
    }

    private void rocks(List<ServerPlayer> fighters, int extra) {
        for (ServerPlayer p : fighters) stage.fallingRock(p.position(), 45, 7f);
        for (int i = 0; i < extra; i++) stage.fallingRock(new Vec3(center.getX() + random.nextInt(31) - 15, center.getY(), center.getZ() + random.nextInt(31) - 15), 45 + i * 7, 7f);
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
        double speed = phase() == 1 ? 0.7 : phase() == 2 ? 0.85 : 0.9;
        if (d > (isSpider() ? 7 : 12)) {
            if (stateTicks % 10 == 0) getNavigation().moveTo(target, speed);
        } else if (d < 6) {
            getNavigation().stop();
        }
    }

    private void wander(ServerPlayer target) {
        if (stateTicks % 16 != 0) return;
        Vec3 to = target.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        flat = flat.lengthSqr() < 0.01 ? Vec3.ZERO : flat.normalize();
        Vec3 side = zigzag == 1 ? new Vec3(-flat.z, 0, flat.x).scale((stateTicks / 16) % 2 == 0 ? 3 : -3) : Vec3.ZERO;
        getNavigation().moveTo(getX() + flat.x * 3 + side.x, getY(), getZ() + flat.z * 3 + side.z, 1.0);
    }

    // ------------------------------------------------------------------ forma aracnida

    private void spiderAttack(ServerLevel level, ServerPlayer target, List<ServerPlayer> fighters) {
        if (combo >= 3) { startCeiling(level, target); return; }             // cada tres golpes sube al techo y queda expuesto al caer
        double d = Math.hypot(target.getX() - getX(), target.getZ() - getZ());
        Spider[] options = d > 11 ? new Spider[] {Spider.CHARGE, Spider.LEAP, Spider.QUAKE, Spider.STOMP, Spider.WALL, Spider.HANDS}
            : new Spider[] {Spider.STAB, Spider.SLAM, Spider.SWEEP, Spider.STOMP, Spider.COMBO, Spider.WALL, Spider.HANDS};
        Spider s = options[random.nextInt(options.length)];
        if (s == lastSpider) s = options[(java.util.Arrays.asList(options).indexOf(s) + 1) % options.length];
        lastSpider = s;
        combo++;
        lookAt(target);
        getNavigation().stop();
        Vec3 dir = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
        dir = dir.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 feet = position();
        sound(PetelSounds.ROAR, 1.4f, 1.3f + random.nextFloat() * 0.3f);
        switch (s) {
            case STAB -> {
                triggerAnim("action", random.nextBoolean() ? "stab_r" : "stab_l");
                Vec3 at = d > 9 ? feet.add(dir.scale(9)) : new Vec3(target.getX(), feet.y, target.getZ());
                stage.circle(at, 2.6, 26, 11f);
                busy(48);
            }
            case SLAM -> { triggerAnim("action", "slam_front"); stage.circle(feet.add(dir.scale(5)), 4.2, 30, 13f); busy(52); }
            case SWEEP -> { triggerAnim("action", "sweep_legs"); stage.arc(feet, 9, dir, 28, 10f); busy(52); }
            case STOMP -> { triggerAnim("action", "stomp"); stage.wave(feet, 30, 9f); busy(56); }
            case COMBO -> {
                triggerAnim("action", "combo");
                Vec3 side = new Vec3(-dir.z, 0, dir.x);
                stage.circle(feet.add(dir.scale(5)).add(side.scale(2.5)), 2.6, 24, 8f);
                stage.circle(feet.add(dir.scale(5)).add(side.scale(-2.5)), 2.6, 42, 8f);
                stage.circle(feet.add(dir.scale(5)), 4.2, 66, 12f);
                busy(84);
            }
            case QUAKE -> { triggerAnim("action", "net"); rocks(fighters, 8); busy(60); }
            case CHARGE -> { triggerAnim("action", "charge_windup"); special = Move3.CHARGE; specialTicks = 70; dashHit.clear(); }
            case LEAP -> { triggerAnim("action", "leap"); special = Move3.LEAP; specialTicks = 70; }
            case CEILING -> startCeiling(level, target);
            case WALL -> startWall(level);
            case HANDS -> { cornerWithHands(level, target, fighters); triggerAnim("action", "charge_windup"); special = Move3.CHARGE; specialTicks = 90; dashHit.clear(); }
        }
    }

    private void busy(int ticks) {
        busyTicks = ticks;
        cooldown = 24 + random.nextInt(20);                             // la arana ataca sin ritmo fijo
    }

    /** Busca el techo real sobre el jugador y sube a colgarse de el. */
    private void startCeiling(ServerLevel level, ServerPlayer target) {
        combo = 0;
        Vec3 from = new Vec3(target.getX(), center.getY() + 2, target.getZ());
        HitResult hit = level.clip(new ClipContext(from, from.add(0, 30, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double y = hit.getType() == HitResult.Type.MISS ? center.getY() + 14 : hit.getLocation().y - 5.6;
        ceiling = new Vec3(target.getX(), Math.max(center.getY() + 5, y), target.getZ());
        special = Move3.CEILING;
        specialTicks = 170;
        setNoGravity(true);
        getNavigation().stop();
        entityData.set(ACT, ACT_CEILING);
        say("¡Desde arriba! ¡No mires abajo!", 40);
        stage.title(fighters(), "", "Se cuelga del techo");
    }

    private void special(ServerLevel level, ServerPlayer target, List<ServerPlayer> fighters) {
        int left = --specialTicks;
        Vec3 to = target.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        flat = flat.lengthSqr() < 0.01 ? Vec3.ZERO : flat.normalize();
        getNavigation().stop();
        switch (special) {
            case CHARGE -> {                                                 // 30 ticks de aviso, luego carrera en linea recta
                if (left > 40) { dash = flat; faceVector(flat); level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.2, getZ(), 6, 1.5, 0.1, 1.5, 0.02); }
                else if (left > 8) {
                    setDeltaMovement(dash.x * 0.62, getDeltaMovement().y, dash.z * 0.62);
                    areaDamage(level, fighters, 4.0, 11f, 1.4, dashHit);
                    if (horizontalCollision) { specialTicks = 0; expose(60); return; }         // se estrella contra la roca
                }
            }
            case LEAP -> {
                if (left == 40) {
                    double reach = Math.min(1.2, to.horizontalDistance() / 14);
                    setDeltaMovement(flat.x * reach, 1.0, flat.z * reach);
                    stage.circle(new Vec3(target.getX(), target.getY(), target.getZ()), 5.0, 24, 12f);
                    sound(PetelSounds.ROAR, 2f, 1.3f);
                }
                if (left < 30 && onGround()) { specialTicks = 0; triggerAnim("action", "hurt"); }
            }
            case CEILING -> {
                if (left > 120) {                                            // sube
                    Vec3 step = ceiling.subtract(position());
                    setDeltaMovement(step.lengthSqr() > 0.3 ? step.normalize().scale(0.55) : Vec3.ZERO);
                } else if (left > 55) {                                      // acecha colgado
                    Vec3 follow = new Vec3(flat.x * 0.16, Math.max(-0.1, Math.min(0.1, ceiling.y - getY())), flat.z * 0.16);
                    setDeltaMovement(to.horizontalDistance() > 0.5 ? follow : Vec3.ZERO);
                    if (left % 20 == 0) rocks(fighters, 2);
                } else if (left > 35) {                                      // marca donde va a caer
                    setDeltaMovement(Vec3.ZERO);
                    if (left == 55) { stage.circle(new Vec3(getX(), center.getY(), getZ()), 5.5, 34, 14f); sound(PetelSounds.SCREAM, 2.5f, 0.8f); }
                } else {
                    if (left == 35) { entityData.set(ACT, ACT_NONE); setNoGravity(false); triggerAnim("action", "descend"); }
                    setDeltaMovement(0, -1.2, 0);
                    if (onGround() || left <= 0) { stage.wave(position(), 0, 8f); sound(PetelSounds.SLAM, 3f, 0.5f); expose(90); }
                }
            }
            case WALL -> {
                Vec3 step = ceiling.subtract(position());
                if (left > 80) setDeltaMovement(step.lengthSqr() > 0.3 ? step.normalize().scale(0.6) : Vec3.ZERO);
                else if (left > 40) {                                        // agarrado, mirando hacia dentro
                    entityData.set(ACT, ACT_WALL);
                    setDeltaMovement(Vec3.ZERO);
                    faceVector(new Vec3(center.getX() + 0.5 - getX(), 0, center.getZ() + 0.5 - getZ()));
                    if (left == 60) { sound(PetelSounds.SCREAM, 2.5f, 1.1f); rocks(fighters, 2); }
                } else if (left == 40) {
                    entityData.set(ACT, ACT_NONE);
                    setNoGravity(false);
                    faceVector(flat);
                    triggerAnim("action", "leap");
                    double v = Math.min(1.5, to.horizontalDistance() / 14);
                    setDeltaMovement(flat.x * v, 0.4, flat.z * v);
                    stage.circle(target.position(), 5.0, 24, 12f);
                } else if (left < 30 && onGround()) { specialTicks = 0; stage.wave(position(), 0, 8f); }
            }
            case SUSPEND -> {
                if (left > 30) {
                    setNoGravity(true);
                    setDeltaMovement(0, Math.max(-0.12, Math.min(0.12, center.getY() + 6 - getY())), 0);
                    if (left % 22 == 0 && left < 125) {
                        assign(new Move(0, random.nextInt(HANDS), Move.Kind.CRUSH, 34, 16, 30, 8f, random.nextFloat() * 360, random.nextFloat() * 4), fighters.get(random.nextInt(fighters.size())));
                        rocks(fighters, 2);
                    }
                } else {
                    setNoGravity(false);
                    setDeltaMovement(0, -0.35, 0);
                    if (onGround() || left <= 0) expose(90);
                }
            }
            default -> specialTicks = 0;
        }
        if (specialTicks <= 0 && special != Move3.NONE) {
            special = Move3.NONE;
            setNoGravity(false);
            entityData.set(ACT, ACT_NONE);
            cooldown = 35;
        }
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

    // ------------------------------------------------------------------ transformaciones

    private void transform(ServerLevel level) {
        getNavigation().stop();
        if (phase() == 1) possession(level); else becomeSpider(level);
    }

    /** Fase I -> II: pierde el control, flota, las manos rodean la arena y la cueva se derrumba. */
    private void possession(ServerLevel level) {
        int t = stateTicks;
        if (t == 1) { say("¿Qué... es esta pereza en mi cuerpo...?", 50); darken(60); }
        setNoGravity(t > 20 && t < 160);
        setDeltaMovement(0, t > 20 && t < 70 ? 0.09 : t >= 160 ? -0.3 : 0, 0);
        if (t == 35) { sound(PetelSounds.MURMUR, 3f, 0.6f); say("«No es tuyo...» «Devuélvelo...» «¡Es MÍO!»", 50); }
        if (t == 60) { sound(PetelSounds.MURMUR, 3f, 1.5f); sound(PetelSounds.LAUGH, 2f, 0.6f); }
        if (t == 90) { say("¡Dedos míos! ¡Recíbanme!", 45); sound(PetelSounds.SCREAM, 3f, 1f); }
        if (t % 6 == 0) { level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 12, 1.5, 1, 1.5, 0.05); ring(level, 2 + t / 20.0); }
        if (t == 20 || t == 70) stage.flicker(level, center, 45);
        if (t == 80 || t == 105 || t == 125) {                               // partes de la cueva se derrumban y abren huecos
            knock(level);
            rocks(fighters(), 5);
            stage.collapse(level, center, t == 80 ? 0.5 : t == 105 ? 2.6 : 4.7);
        }
        if (t == 110) stage.raiseRubble(level, center, fighters(), 6, 0.4);
        if (t == 140) stage.summonFingers(level, center);
        if (t >= 80) stage.update(level, List.of());                         // derrumbe de la escena: solo efectos
        if (t >= POSSESSION_TICKS) {
            setNoGravity(false);
            entityData.set(PHASE, 2);
            setState(FIGHT);
            cooldown = 40;
            combo = 0;
            stage.title(fighters(), "Fase II", "La Posesión de la Pereza");
            say("¡La cueva se abre! ¡Todo se rinde ante mi diligencia!", 50);
        }
    }

    /** Fase II -> III: las manos lo rodean y su cuerpo se convierte en la arana. */
    private void becomeSpider(ServerLevel level) {
        int t = stateTicks;
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (t == 1) { say("¿Qué... es esto? Mi diligencia... ¡no cabe en este cuerpo!", 60); sound(SoundEvents.WARDEN_HEARTBEAT, 3f, 0.6f); darken(60); stage.dismissFingers(); }
        if (t % 16 == 0 && t < SWAP_TICK) sound(PetelSounds.CRACK, 2f, 0.6f + t / 400f);
        if (t % 10 == 0) ring(level, 4.5 - Math.min(3, t / 70.0));
        if (t % 4 == 0) level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 3 + t / 12, 0.6 + t / 160.0, 0.8, 0.6 + t / 160.0, 0.03);
        if (t == 80) { say("¡Mis manos! ¡Mis dedos! ¡Ahora son MI CUERPO!", 50); sound(PetelSounds.SCREAM, 3f, 1f); }
        if (t == SWAP_TICK) {
            discardHands();                                                  // las manos pasan a ser sus patas
            entityData.set(PHASE, 3);
            refreshDimensions();
            getAttribute(Attributes.STEP_HEIGHT).setBaseValue(2.0);
            stage.clearRubble(level);                                        // la sala queda despejada para la persecucion
            if (!level.noCollision(this)) setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 2.5, getZ(), 220, 3, 2, 3, 0.15);
            sound(PetelSounds.ROAR, 3f, 0.85f);
        }
        if (t == 232) { say("¡Contempla! ¡La forma de la diligencia!", 50); sound(PetelSounds.ROAR, 3f, 1.15f); }
        if (t >= TRANSFORM_TICKS) {
            setState(FIGHT);
            cooldown = 30;
            combo = 0;
            stage.title(fighters(), "Fase III", "La Araña de la Locura");
        }
    }

    // ------------------------------------------------------------------ vida y fases

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        if (state() != FIGHT || !(source.getEntity() instanceof ServerPlayer)) return false;
        float floor = phase() == 1 ? getMaxHealth() * 0.6f : phase() == 2 ? getMaxHealth() * 0.25f : 1f;
        float taken = exposedTicks > 0 ? Math.min(amount * 1.6f, 30f) : Math.min(amount * 0.75f, 16f);
        float real = Math.min(taken, getHealth() - floor);
        if (real <= 0) return false;
        boolean did = super.hurtServer(level, source, real);
        if (!did) return false;
        sendBar(fighters(), true, false);                                    // el golpe se ve al instante
        if (exposedTicks == 0 && special == Move3.NONE && busyTicks == 0) triggerAnim("action", "hurt");
        if (real >= 12f && getHealth() > floor + 0.5f) banter.heavyHit();
        if (getHealth() <= floor + 0.5f) nextPhase(floor);
        return true;
    }

    private void clearAttacks() {
        pending.clear();
        banter.gesture(Banter.Gesture.NONE, 0);
        specialTicks = 0;
        busyTicks = 0;
        exposedTicks = 0;
        exposeAfter = 0;
        combo = 0;
        zigzag = 0;
        special = Move3.NONE;
        current = null;
        nextRain = FIRST_RAIN;
        setNoGravity(false);
        entityData.set(ACT, ACT_NONE);
        for (HandEntity h : hands) if (h != null) h.cancel();
    }

    private void nextPhase(float floor) {
        setHealth(floor);
        clearAttacks();
        stage.clearHazards();
        if (phase() < 3) {
            setState(TRANSFORM);
            cine(fighters(), phase() == 1 ? 3 : 1);
        } else {
            startEscape();                                                   // final abierto: no muere; queda la huida
        }
    }

    private void startEscape() {
        if (!(level() instanceof ServerLevel level) || center == null) return;
        List<ServerPlayer> fighters = fighters();
        discardHands();
        stage.endFight(level);
        setState(ESCAPE);
        entityData.set(ACT, ACT_NONE);
        getNavigation().stop();
        escape.start(level, new Escape.BlockCenter(center.getX(), center.getY(), center.getZ()), fighters);
    }

    /** La huida termino (o no queda nadie que huya): el jefe vuelve a la arena, derribado; sin nadie, el combate se reinicia. */
    private void finishEscape(ServerLevel level) {
        List<ServerPlayer> runners = escape.runners(level);
        escape.cancel(level);
        if (runners.isEmpty()) { reset(); return; }
        setState(DOWNED);
        ending = true;
        setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
        SoulService.record(this, getUUID(), SoulModel.Nature.FACTOR_BEARER, OdLagnaRecord.Kind.ANOMALY, null);
        for (ServerPlayer p : runners) SoulService.observe(p, SoulObservation.PETEL_FALL);
        CheckpointLock.unlock(LOCK);
        stage.title(runners, "Pereza", "Derrotado... por ahora");
    }

    void onChasePress(ServerPlayer p, int id, int kind) { if (state() == ESCAPE) escape.press(p, id, kind); }
    boolean escaping(ServerPlayer p) { return state() == ESCAPE && escape.includes(p); }

    /** El jefe ya derribado: solo se apaga la proteccion de la cinematica. */
    private void ending(ServerLevel level) {
        getNavigation().stop();
        if (ending && stateTicks >= ENDING_TICKS) ending = false;
    }

    private void darken(int ticks) {
        for (ServerPlayer p : fighters()) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ticks, 0, false, false));
    }

    /** Anillo de llamas de alma: luz fria alrededor del jefe en las cinematicas. */
    private void ring(ServerLevel level, double radius) {
        for (int i = 0; i < 12; i++) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(i * Math.PI / 6) * radius, getY() + 0.1, getZ() + Math.sin(i * Math.PI / 6) * radius, 2, 0.05, 0.2, 0.05, 0.005);
    }

    private void discardHands() {
        for (int i = 0; i < HANDS; i++) { if (hands[i] != null) hands[i].discard(); hands[i] = null; }
    }

    /** Vuelve al estado inicial: sin manos, vida completa, cueva como estaba, checkpoints libres. */
    public void reset() {
        clearAttacks();
        banter.reset();
        emptyTicks = 0;
        rearm = 200;
        ending = false;
        discardHands();
        if (level() instanceof ServerLevel level) { escape.cancel(level); stage.reset(level, center); }
        entityData.set(PHASE, 1);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1);
        refreshDimensions();
        setState(DORMANT);
        setHealth(getMaxHealth());
        getNavigation().stop();
        if (center != null) setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
        sendBar(List.of(), false, false);
        CheckpointLock.unlock(LOCK);
    }

    /** Solo para pruebas (/zeropetel huida). */
    public void debugEscape() { if (state() == FIGHT) { clearAttacks(); stage.clearHazards(); startEscape(); } }

    /** Solo para pruebas (/zeropetel fase n). */
    public void debugPhase(int n) {
        if (state() != FIGHT || n <= phase()) return;
        nextPhase(getMaxHealth() * (phase() == 1 ? 0.6f : 0.25f));         // una transicion por comando
    }

    void onHandInterrupted() {
        cooldown = Math.min(cooldown, 40);                                   // reorganiza: nuevo patron antes
        if (special == Move3.NONE && exposedTicks == 0 && busyTicks == 0) triggerAnim("action", "hurt");
        banter.handBroken();
    }

    /** Una mano alcanzo a alguien: el lo celebra y el alma del golpeado lo nota (Od Lagna). */
    void onHandStruck(ServerPlayer p) {
        banter.playerStruck();
        SoulService.disturb(p, 4);
        SoulService.observe(p, SoulObservation.PETEL_TOUCH);
    }

    /** Frase con gesto; loud = se rie. Solo gesticula si el cuerpo esta libre. */
    void perform(String line, String anim, boolean loud) {
        say(line, 55);
        if (loud) sound(PetelSounds.LAUGH, 1.6f, isSpider() ? 0.7f : 1.1f);
        if (!anim.isEmpty() && busyTicks == 0 && special == Move3.NONE && exposedTicks == 0 && state() == FIGHT) triggerAnim("action", anim);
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
        if (center == null || state() == DOWNED || state() == ESCAPE) return;
        double dx = getX() - center.getX() - 0.5, dz = getZ() - center.getZ() - 0.5;
        stuckTicks = isInWall() && special != Move3.CEILING && special != Move3.WALL ? stuckTicks + 1 : 0;
        if (dx * dx + dz * dz > ARENA_RADIUS * ARENA_RADIUS || getY() < center.getY() - 6 || getY() > center.getY() + 26 || stuckTicks > 20) {
            setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
            setDeltaMovement(Vec3.ZERO);
            setNoGravity(false);
            specialTicks = 0;
            special = Move3.NONE;
            entityData.set(ACT, ACT_NONE);
            getNavigation().stop();
        }
    }

    /** Cada 4 ticks (y enseguida tras un golpe): vida real, fase y estado a cada participante; a quien deja de serlo, se la quita. */
    private void updateBar(List<ServerPlayer> fighters) {
        if (tickCount % 4 != 0) return;
        boolean defeated = state() == DOWNED && ending;
        boolean show = state() == FIGHT || state() == TRANSFORM || defeated;
        if (show) {
            for (ServerPlayer p : fighters) barViewers.add(p.getUUID());
        }
        sendBar(fighters, show, defeated);
    }

    private void sendBar(List<ServerPlayer> fighters, boolean show, boolean defeated) {
        if (!(level() instanceof ServerLevel level)) return;
        Set<UUID> present = new HashSet<>();
        for (ServerPlayer p : fighters) present.add(p.getUUID());
        int flags = (exposedTicks > 0 ? PetelBarPayload.EXPOSED : 0) | (defeated ? PetelBarPayload.DEFEATED : 0);
        float life = Math.max(0f, Math.min(1f, getHealth() / getMaxHealth()));
        for (UUID id : new ArrayList<>(barViewers)) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            boolean visible = show && p != null && present.contains(id);
            if (p != null && ServerPlayNetworking.canSend(p, PetelBarPayload.TYPE))
                ServerPlayNetworking.send(p, new PetelBarPayload(life, phase(), flags, visible));
            if (!visible) barViewers.remove(id);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            sendBar(List.of(), false, false);
            escape.cancel(level);
            discardHands();
            stage.dismissFingers();
            stage.music(level, List.of(), 0);
            if (reason.shouldDestroy()) {                                    // al descargar el chunk se guardan y se quitan despues
                stage.clearRubble(level);
                if (state() != DOWNED && center != null) stage.restore(level, center);
            }
            if (state() != DORMANT && state() != DOWNED) CheckpointLock.unlock(LOCK);
        }
        super.remove(reason);
    }

    private void cine(List<ServerPlayer> players, int kind) {
        for (ServerPlayer p : players)
            if (ServerPlayNetworking.canSend(p, PetelCinePayload.TYPE)) ServerPlayNetworking.send(p, new PetelCinePayload(kind, getX(), getY(), getZ(), getYRot()));
    }

    /** Durante una cinematica los participantes no reciben dano (tienen los controles bloqueados). */
    public boolean inCinematic() { return state() == INTRO || state() == TRANSFORM || state() == ESCAPE || state() == DOWNED && ending; }

    private void say(String text, int ticks) {
        banter.hush(ticks + 40);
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
        out.putString("PetelRubble", stage.saveRubble());
        out.store("PetelChanged", Stage.Changed.CODEC.listOf(), stage.saveChanges());
        if (center != null) { out.putInt("CenterX", center.getX()); out.putInt("CenterY", center.getY()); out.putInt("CenterZ", center.getZ()); out.putBoolean("HasCenter", true); }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        if (in.getBooleanOr("HasCenter", false)) center = new BlockPos(in.getIntOr("CenterX", 0), in.getIntOr("CenterY", 0), in.getIntOr("CenterZ", 0));
        stage.loadRubble(in.getStringOr("PetelRubble", ""));
        stage.loadChanges(in.read("PetelChanged", Stage.Changed.CODEC.listOf()).orElse(List.of()));
        apply(in.getIntOr("PetelState", DORMANT), in.getIntOr("PetelPhase", 1));
        if (in.getIntOr("PetelState", DORMANT) == ESCAPE && center != null) setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
    }

    /** Un combate a medias nunca se reanuda a medias: vuelve a empezar. Solo DOWNED se conserva. */
    private void apply(int state, int phase) {
        ending = false;
        entityData.set(ACT, ACT_NONE);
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
        controllers.add(new AnimationController<Petelgeuse>("base", 8, test -> {
            Petelgeuse p = test.animatable();
            boolean spider = p.isSpider();
            int s = p.state();
            test.setControllerSpeed(s == FIGHT ? 0.85f : 1f);
            if (s == INTRO) return test.setAndContinue(hold(p.act() == ACT_SHORT ? "intro_short" : "intro"));
            if (s == TRANSFORM) return test.setAndContinue(hold(spider ? "reveal" : p.phase() == 1 ? "possession" : "transform"));
            if (s == DOWNED) return test.setAndContinue(spider ? RawAnimation.begin().thenPlay("last_stand").thenPlayAndHold("down") : hold("down"));
            if (s == DORMANT) return test.setAndContinue(spider ? loop("idle") : hold("intro_pose"));
            int act = p.act();
            if (act == ACT_EXPOSED) return test.setAndContinue(loop("exposed"));
            if (act == ACT_CEILING) return test.setAndContinue(loop(spider ? "ceiling" : "float"));
            if (act == ACT_WALL) return test.setAndContinue(loop(spider ? "wall" : "float"));
            if (act == ACT_FLOAT) return test.setAndContinue(loop(spider ? "idle" : "float"));
            boolean moving = test.isMoving();
            String prefix = !spider && p.phase() == 2 ? "p2_" : "";
            if (spider && p.getDeltaMovement().y > 0.05) return test.setAndContinue(loop("climb"));
            return test.setAndContinue(loop(prefix + (moving ? "walk" : "idle")));
        }));
        AnimationController<Petelgeuse> action = new AnimationController<Petelgeuse>("action", 6, test -> PlayState.STOP);
        for (String n : TRIGGERS) action.triggerableAnim(n, RawAnimation.begin().then(n, LoopType.PLAY_ONCE));   // talk y laugh_mad son ciclicas
        controllers.add(action);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
