package com.mzcheckpoint.body.mc;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.body.*;
import com.mzcheckpoint.map.RezeroMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Localized damage, server side (DANO_LOCALIZADO_ETAPA1.md; implementation notes in DANO_LOCALIZADO_IMPLEMENTACION.md).
 * The rules live in the pure package {@code com.mzcheckpoint.body} (tested with tools/*Sim); this class only connects them
 * to Minecraft. NOT COMPILED OR RUN in the authoring environment: UNVERIFIED APIs are listed in the implementation notes.
 */
public final class BodyService implements ModInitializer {
    private static final String TAG = "[mzcheckpoint/cuerpo] ";

    private static AttachmentType<String> BODY_RAW;   // BodyState.encode(); not copied on death (a new body starts healthy unless Return by Death restores one)
    private static AttachmentType<String> BAG_RAW;    // Bag.encode(); copied on death: the bag is never lost by itself

    private static BodyBalance balance = BodyBalance.defaults();
    private static SimulatedPlayers.Config simConfig = SimulatedPlayers.parse(null);
    private static SuspensionStore store;
    private static Path configDir;

    /** Live state per player object (a respawn is a new object, so it starts from its own attachment). */
    private static final Map<ServerPlayer, Holder> HOLDERS = new WeakHashMap<>();
    /** Players excluded from counting (identity, because a FakePlayer may share its owner's UUID). */
    private static final Set<ServerPlayer> EXCLUDED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Set<UUID> BODY_RESTORED = new HashSet<>();
    /** Players in crawl (both feet lost). Read by PlayerPoseMixin. */
    private static final Set<ServerPlayer> CRAWLING = Collections.newSetFromMap(new IdentityHashMap<>());

    public static boolean isCrawling(ServerPlayer p) { return CRAWLING.contains(p); }
    private static final Set<UUID> WARNED_UNREADABLE = new HashSet<>();

    private static final class Holder {
        BodyState state;         // null = the stored text could not be read: kept untouched, nothing is applied
        String written;          // last text written to the attachment
        int sentMask;            // lost-parts mask last sent to the clients
    }

    private static final Identifier MOVE_ID = Identifier.fromNamespaceAndPath("mzcheckpoint", "body_move");
    private static final Identifier JUMP_ID = Identifier.fromNamespaceAndPath("mzcheckpoint", "body_jump");

    // ------------------------------------------------------------------ init

    @Override
    public void onInitialize() {
        BODY_RAW = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_state"), b -> b.persistent(Codec.STRING));
        BAG_RAW = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "body_bag"), b -> b.persistent(Codec.STRING).copyOnDeath());
        configDir = FabricLoader.getInstance().getConfigDir();
        PayloadTypeRegistry.playS2C().register(BodySyncPayload.TYPE, BodySyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(LimbLossPayload.TYPE, LimbLossPayload.CODEC);
        // a player that starts to be tracked (comes into view, or joins) gets the current lost parts of the tracked player
        EntityTrackingEvents.START_TRACKING.register((tracked, observer) -> {
            if (tracked instanceof ServerPlayer tp && !isSimulated(tp)) {
                Holder h = HOLDERS.get(tp);
                if (h != null && h.state != null && ServerPlayNetworking.canSend(observer, BodySyncPayload.TYPE)) {
                    int m = BodyMask.lost(h.state);
                    if (m != 0) ServerPlayNetworking.send(observer, new BodySyncPayload(tp.getId(), m));
                }
            }
        });

        // Return by Death: the body and the bag are part of the snapshot
        Rewind.PLAYER_STATE.register("body", BodyService::captureBody, BodyService::restoreBodyText);
        Rewind.PLAYER_STATE.register("bolsa", p -> p.getAttachedOrElse(BAG_RAW, ""), (p, s) -> { p.setAttached(BAG_RAW, s); });

        ServerLifecycleEvents.SERVER_STARTING.register(server -> reset());
        ServerLifecycleEvents.SERVER_STARTED.register(BodyService::loadConfig);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(server, handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> { HOLDERS.remove(handler.getPlayer()); EXCLUDED.remove(handler.getPlayer()); CRAWLING.remove(handler.getPlayer()); });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> { if (e instanceof ServerPlayer p) onDeath(p); });
        // Fires only for damage that was really applied; damageTaken is what vanilla actually took off (after armor and effects),
        // so the body and vanilla health always move together.
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, taken, blocked) -> {
            if (e instanceof ServerPlayer p && !blocked && taken > 0) { try { onDamage(p, src, taken); } catch (Throwable t) { log("daño localizado: " + t); } }
        });
        ServerTickEvents.END_SERVER_TICK.register(BodyService::onTick);
        registerHandLocks();
        registerCommand();
    }

    private static void reset() { CRAWLING.clear(); HOLDERS.clear(); EXCLUDED.clear(); BODY_RESTORED.clear(); WARNED_UNREADABLE.clear(); }

    private static void log(String s) { System.out.println(TAG + s); }

    private static void loadConfig(MinecraftServer server) {
        try {
            store = new SuspensionStore(server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("suspendidos"));
            Path bf = configDir.resolve("mzcheckpoint-cuerpo.properties");
            if (!Files.exists(bf)) Files.writeString(bf, BodyBalance.defaultFileText());
            Properties pr = new Properties();
            try (var in = Files.newBufferedReader(bf)) { pr.load(in); }
            BodyBalance.Loaded l = BodyBalance.load(pr);
            balance = l.balance();
            for (String s : l.problems()) log("balance: " + s);
            Path sf = configDir.resolve("mzcheckpoint-simulados.txt");
            if (!Files.exists(sf)) Files.writeString(sf, "# Jugadores simulados que NO cuentan (bots). Coincidencia exacta, una por linea:\n# uuid:<UUID>\n# name:<nombre>\n");
            simConfig = SimulatedPlayers.parse(Files.readAllLines(sf));
            for (String s : simConfig.problems()) log("simulados: " + s);
        } catch (IOException | RuntimeException e) {
            log("no se pudo leer la configuración (se usan los valores por defecto): " + e);
        }
    }

    // ------------------------------------------------------------------ state access

    private static Holder holder(ServerPlayer p) {
        Holder h = HOLDERS.get(p);
        if (h != null) return h;
        h = new Holder();
        String raw = p.getAttached(BODY_RAW);
        if (raw == null || raw.isEmpty()) h.state = new BodyState(balance);
        else {
            h.state = BodyState.decode(raw, balance);
            if (h.state == null && WARNED_UNREADABLE.add(p.getUUID())) log("estado corporal ilegible de " + p.getName().getString() + ": se conserva sin tocar");
        }
        h.written = raw;
        HOLDERS.put(p, h);
        return h;
    }

    private static void persist(ServerPlayer p, Holder h) {
        if (h.state == null) return;
        String t = h.state.encode();
        if (!t.equals(h.written)) { p.setAttached(BODY_RAW, t); h.written = t; }
    }

    // ------------------------------------------------------------------ Return by Death participants

    private static String captureBody(ServerPlayer p) {
        Holder h = holder(p);
        if (h.state == null) return p.getAttached(BODY_RAW);   // unreadable: carry the original text
        return h.state.encode();
    }

    private static void restoreBodyText(ServerPlayer p, String text) {
        BodyState s = BodyState.decode(text, balance);
        if (s == null) throw new IllegalStateException("snapshot corporal ilegible");   // reported by the registry; current state untouched
        Holder old = HOLDERS.get(p);
        Holder h = new Holder(); h.state = s; h.sentMask = old == null ? 0 : old.sentMask;
        HOLDERS.put(p, h);
        persist(p, h);
        BODY_RESTORED.add(p.getUUID());
        applyDerived(p, s);
    }

    /** Shared / personal return: restore only the body from a stored text. */
    public static boolean restoreBodyFrom(ServerPlayer p, String text) {
        try { restoreBodyText(p, text); return true; } catch (Throwable t) { log("no se pudo restaurar el cuerpo: " + t); return false; }
    }

    public static String bodyText(ServerPlayer p) { try { return captureBody(p); } catch (Throwable t) { return null; } }

    // ------------------------------------------------------------------ simulated players

    public static boolean isSimulated(ServerPlayer p) { return p instanceof FakePlayer || EXCLUDED.contains(p); }

    /** Players that count for the shared-world switch (D1). */
    public static int countedPlayers(MinecraftServer server, ServerPlayer joining) {
        List<ServerPlayer> all = new ArrayList<>(server.getPlayerList().getPlayers());
        if (joining != null && !all.contains(joining)) all.add(joining);
        int n = 0;
        for (ServerPlayer p : all) if (!isSimulated(p) && !(p instanceof FakePlayer)) n++;
        return n;
    }

    private static void recomputeExclusions(MinecraftServer server) {
        List<ServerPlayer> online = server.getPlayerList().getPlayers();
        List<SimulatedPlayers.Candidate> cs = new ArrayList<>();
        for (ServerPlayer p : online) cs.add(new SimulatedPlayers.Candidate(p.getUUID(), p.getName().getString(), p instanceof FakePlayer));
        List<String> notes = new ArrayList<>();
        List<SimulatedPlayers.Decision> ds = SimulatedPlayers.decide(simConfig, cs, notes);
        Set<ServerPlayer> now = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < ds.size(); i++) {
            SimulatedPlayers.Decision d = ds.get(i);
            if (!d.excluded()) continue;
            ServerPlayer p = online.get(i);
            now.add(p);
            if (!EXCLUDED.contains(p)) {
                log("excluido del conteo: " + d.who().name() + " (" + d.why() + ")");
                if (d.warnRealPlayer()) p.sendSystemMessage(Component.translatableWithFallback("mzcheckpoint.simulados.aviso",
                        "Tu cuenta figura como jugador simulado en la configuración del servidor y no cuenta como jugador. Si es un error, avisa a la administración."));
            }
        }
        for (String s : notes) if (s.contains("TODOS") && WARNED_UNREADABLE.add(new UUID(0, 1))) log(s);
        EXCLUDED.clear(); EXCLUDED.addAll(now);
    }

    // ------------------------------------------------------------------ gate for checkpoints

    public static BodyGate.Reason gateReason(ServerPlayer p) {
        Holder h = holder(p);
        if (h.state == null) return BodyGate.Reason.SUSPENDED;   // unreadable body: closed, nothing is guessed
        boolean suspended = store != null && store.read(p.getUUID()).status() != SuspensionStore.ReadStatus.AUSENTE;
        return BodyGate.check(h.state, suspended);
    }

    public static boolean mayCheckpoint(ServerPlayer p) { return gateReason(p) == BodyGate.Reason.OK; }

    public static Component gateMessage(BodyGate.Reason r) {
        String key = "mzcheckpoint.cuerpo.sin_punto." + r.name().toLowerCase(Locale.ROOT);
        String fb = switch (r) {
            case LOST_LIMB -> "No puedes guardar un punto de control con un miembro perdido.";
            case CRITICAL_WINDOW -> "No puedes guardar un punto de control en medio de una herida crítica.";
            case SUSPENDED -> "Tu último punto de control válido se conserva hasta que el cuerpo se restaure.";
            case LOW_BLOOD -> "Pierdes demasiada sangre para guardar un punto de control.";
            case SEVERE_BLEEDING -> "No puedes guardar un punto de control mientras sangras gravemente.";
            default -> "";
        };
        return Component.translatableWithFallback(key, fb);
    }

    // ------------------------------------------------------------------ damage

    private static DamageLocalizer.Kind kindOf(DamageSource s) {
        if (s.is(DamageTypes.GENERIC_KILL)) return null;
        if (s.is(DamageTypeTags.IS_FALL)) return DamageLocalizer.Kind.FALL;
        if (s.is(DamageTypeTags.IS_EXPLOSION)) return DamageLocalizer.Kind.EXPLOSION;
        if (s.is(DamageTypeTags.IS_FIRE)) return DamageLocalizer.Kind.FIRE;
        if (s.is(DamageTypeTags.IS_DROWNING)) return DamageLocalizer.Kind.DROWN;
        if (s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC)) return DamageLocalizer.Kind.MAGIC;
        if (s.is(DamageTypeTags.IS_PROJECTILE)) return DamageLocalizer.Kind.PROJECTILE;
        if (s.getEntity() != null || s.getDirectEntity() != null) return DamageLocalizer.Kind.MELEE;
        return DamageLocalizer.Kind.OTHER;
    }

    private static void onDamage(ServerPlayer p, DamageSource src, float amount) {
        if (isSimulated(p) || p.isCreative() || p.isSpectator() || !(amount > 0)) return;
        DamageLocalizer.Kind k = kindOf(src);
        if (k == null) return;
        Holder h = holder(p);
        if (h.state == null || h.state.isDead()) return;
        double height = 0.5, lateral = 0;
        Entity hitter = src.getDirectEntity() != null ? src.getDirectEntity() : src.getEntity();
        if (hitter != null && (k == DamageLocalizer.Kind.MELEE || k == DamageLocalizer.Kind.PROJECTILE)) {
            AABB box = p.getBoundingBox();
            Vec3 from = k == DamageLocalizer.Kind.MELEE ? hitter.getEyePosition() : hitter.position();
            Vec3 dir = k == DamageLocalizer.Kind.MELEE ? hitter.getLookAngle() : hitter.getDeltaMovement();
            Vec3 hit = null;
            if (dir.lengthSqr() > 1e-8) hit = box.clip(from, from.add(dir.normalize().scale(8))).orElse(null);
            if (hit == null) hit = box.getCenter();
            height = (hit.y - p.getY()) / Math.max(0.1, p.getBbHeight());
            double yaw = Math.toRadians(p.getYRot());
            Vec3 c = box.getCenter();
            lateral = ((hit.x - c.x) * -Math.cos(yaw) + (hit.z - c.z) * -Math.sin(yaw)) / Math.max(0.1, p.getBbWidth() / 2.0);
        }
        boolean[] exposed = null;   // explosions: every part counts as exposed (line-of-sight attenuation not implemented)
        List<BodyEvent> ev = new ArrayList<>();
        for (DamageLocalizer.Hit hit : DamageLocalizer.localize(balance, k, amount, height, lateral, exposed)) ev.addAll(h.state.damage(hit.part(), hit.amount()));
        handle(p, h, ev);
        persist(p, h);
    }

    // ------------------------------------------------------------------ events -> consequences

    private static void handle(ServerPlayer p, Holder h, List<BodyEvent> events) {
        for (BodyEvent e : events) {
            switch (e.type()) {
                case WINDOW_OPENED -> {
                    ensureRecord(p, h);
                    p.sendSystemMessage(Component.translatableWithFallback("mzcheckpoint.cuerpo.ventana", "¡Herida crítica! Necesitas tratamiento de emergencia."));
                }
                case LOSS_CONFIRMED -> {
                    p.sendSystemMessage(Component.translatableWithFallback("mzcheckpoint.cuerpo.perdida." + e.part().key(), "Has perdido: " + e.part().key()));
                    applyDerived(p, h.state);
                    limbLost(p, e.part());
                }
                case EMERGENCY_TREATED -> applyDerived(p, h.state);
                case FATAL -> {
                    log(p.getName().getString() + " muere por el cuerpo: " + e.cause() + " (" + e.part() + ")");
                    p.kill((ServerLevel) p.level());
                }
            }
        }
    }

    /** True while the body state of this player says the part is lost (used by detached limbs to know when to disappear). */
    public static boolean isPartLost(ServerPlayer p, BodyPart part) {
        Holder h = HOLDERS.get(p);
        return h == null || h.state == null || h.state.isLost(part);   // unknown state: keep the limb (it times out by itself)
    }

    /** A limb came off: the visual limb falls to the ground, everybody nearby hears it and the owner's client may play the loss scene. Never changes the body state. */
    private static void limbLost(ServerPlayer p, BodyPart part) {
        if (!(part.isArm() || part.isLeg() || part.isFoot())) return;
        try {
            DetachedLimb.spawn(p, part);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.BONE_BLOCK_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1.2F, 0.7F);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.PLAYER_HURT, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.6F);
            LimbLossPayload pl = new LimbLossPayload(p.getId(), part.ordinal(), p.getX(), p.getY() + (part.isArm() ? 1.2 : 0.5), p.getZ());
            if (ServerPlayNetworking.canSend(p, LimbLossPayload.TYPE)) ServerPlayNetworking.send(p, pl);
            for (ServerPlayer o : PlayerLookup.tracking(p)) if (ServerPlayNetworking.canSend(o, LimbLossPayload.TYPE)) ServerPlayNetworking.send(o, pl);
        } catch (Throwable t) { log("pérdida de miembro: efecto visual falló: " + t); }
    }

    /** The record is written when the window opens, i.e. BEFORE any loss can be confirmed. */
    private static boolean ensureRecord(ServerPlayer p, Holder h) {
        if (store == null) return false;
        UUID id = p.getUUID();
        if (store.read(id).status() != SuspensionStore.ReadStatus.AUSENTE) return true;   // never overwritten
        String[] pt = ZeroCheckpoint.lastPoint(p);
        if (pt == null) { log("sin punto de retorno para " + p.getName().getString() + ": no se crea registro de suspensión"); return false; }
        // Scope PERSONAL: only position + body + bag are persisted (see notes: the full Checkpoint is not serialized yet)
        SuspensionRecord r = new SuspensionRecord(SuspensionRecord.Phase.SUSPENDIDO, RestoreOutcome.Scope.PERSONAL, pt[1], p.getAttachedOrElse(BAG_RAW, ""), pt[0]);
        SuspensionStore.Write w = store.create(id, r);
        if (w == SuspensionStore.Write.ERROR) log("ERROR al escribir el registro de suspensión de " + p.getName().getString());
        return w != SuspensionStore.Write.ERROR;
    }

    // ------------------------------------------------------------------ tick

    private static int slow;

    private static void onTick(MinecraftServer server) {
        recomputeExclusions(server);
        slow++;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try { tickPlayer(server, p); } catch (Throwable t) { if (slow % 200 == 0) log("tick de " + p.getName().getString() + ": " + t); }
        }
    }

    private static void tickPlayer(MinecraftServer server, ServerPlayer p) {
        if (isSimulated(p) || !p.isAlive() || p.isCreative() || p.isSpectator()) return;
        Holder h = holder(p);
        BodyState s = h.state;
        if (s == null || s.isDead()) return;
        // if the record could not be written, a window must not end in a loss (the loss would be unrecoverable)
        for (BodyPart part : BodyPart.all()) {
            if (s.windowTicksLeft(part) == 1 && !ensureRecordOrNoPoint(p, h)) {
                log("registro de suspensión no disponible: se evita la pérdida de " + part.key() + " (tratamiento de emergencia automático)");
                handle(p, h, s.emergencyTreatment(part));
            }
        }
        List<BodyEvent> ev = s.tick();
        handle(p, h, ev);
        persist(p, h);
        if (s.isDead()) return;
        boolean limping = !MovementRules.of(s).crawl() && (s.isLost(BodyPart.FOOT_L) || s.isLost(BodyPart.FOOT_R));
        if (limping ? slow % 3 == 0 : slow % 5 == 0) applyDerived(p, s);
        if (CRAWLING.contains(p)) p.setPose(Pose.SWIMMING);   // fallback for the pose mixin (PlayerPoseMixin)
        if (slow % 20 == 0) syncVanillaHealth(p, s);
        if (slow % 8 == 0) bloodParticles(p, s);
        if (slow % 10 == 0) bagMaintenance(p, s);
        if (slow % 40 == 0) { statusLine(p, s); housekeeping(p, h); }
    }

    /** true when there is a record, or when there is no return point at all (nothing to protect then). */
    private static boolean ensureRecordOrNoPoint(ServerPlayer p, Holder h) {
        if (store == null) return false;
        if (store.read(p.getUUID()).status() != SuspensionStore.ReadStatus.AUSENTE) return true;
        if (ZeroCheckpoint.lastPoint(p) == null) return true;
        return ensureRecord(p, h);
    }

    private static void housekeeping(ServerPlayer p, Holder h) {
        if (store == null) return;
        store.deleteIfHealed(p.getUUID(), h.state);   // window ended in emergency treatment and the body is whole again
    }

    private static void statusLine(ServerPlayer p, BodyState s) {
        boolean any = s.anyLost() || s.anyWindow() || s.blood() < 100 || s.bleedingLevel() != BodyState.Bleeding.NINGUNO;
        if (!any) return;
        StringBuilder b = new StringBuilder();
        for (BodyPart part : BodyPart.all()) {
            BodyState.PartState ps = s.partState(part);
            if (ps != BodyState.PartState.SANA) b.append(part.key()).append(':').append(ps.name().toLowerCase(Locale.ROOT)).append(' ');
        }
        b.append("| sangre ").append((int) s.blood()).append('%');
        if (s.bleedingLevel() != BodyState.Bleeding.NINGUNO) b.append(" | sangrado ").append(s.bleedingLevel().name().toLowerCase(Locale.ROOT));
        p.displayClientMessage(Component.literal(b.toString()), true);
    }

    // ------------------------------------------------------------------ derived effects

    private static void applyDerived(ServerPlayer p, BodyState s) {
        MovementRules.Result m = MovementRules.of(s);
        if (m.crawl()) CRAWLING.add(p); else CRAWLING.remove(p);
        double walk = m.walkMultiplier() * (p.isSprinting() ? m.sprintMultiplier() : 1.0);
        // limp: with a lost foot or leg the speed swings around its average in a slow rhythm, which shows as a hitching gait to everybody
        if (!m.crawl() && (s.isLost(BodyPart.FOOT_L) || s.isLost(BodyPart.FOOT_R))) walk *= 1.0 + 0.22 * Math.sin(p.tickCount * (2 * Math.PI / 24.0));
        if (!m.sprintAllowed() && p.isSprinting()) p.setSprinting(false);
        modifier(p.getAttribute(Attributes.MOVEMENT_SPEED), MOVE_ID, walk);
        modifier(p.getAttribute(Attributes.JUMP_STRENGTH), JUMP_ID, m.jumpMultiplier());
        syncVisual(p, s);
    }

    /** Tells every client that can receive it (the player and those tracking him) which parts are lost, whenever that changes. */
    private static void syncVisual(ServerPlayer p, BodyState s) {
        Holder h = HOLDERS.get(p);
        if (h == null) return;
        int mask = BodyMask.lost(s);
        if (mask == h.sentMask) return;
        h.sentMask = mask;
        BodySyncPayload pl = new BodySyncPayload(p.getId(), mask);
        if (ServerPlayNetworking.canSend(p, BodySyncPayload.TYPE)) ServerPlayNetworking.send(p, pl);
        for (ServerPlayer o : PlayerLookup.tracking(p)) if (ServerPlayNetworking.canSend(o, BodySyncPayload.TYPE)) ServerPlayNetworking.send(o, pl);
    }

    private static void modifier(AttributeInstance a, Identifier id, double mult) {
        if (a == null) return;
        if (Math.abs(mult - 1.0) < 1e-6) { a.removeModifier(id); return; }
        a.addOrReplacePermanentModifier(new AttributeModifier(id, mult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /**
     * Vanilla health follows the body: it can never be above the share of the body that is still whole (it is only ever lowered here;
     * healing the body, by bandage or by Return by Death, raises the cap and vanilla regeneration fills it again).
     */
    private static void syncVanillaHealth(ServerPlayer p, BodyState s) {
        float cap = Math.max(1.0F, (float) (p.getMaxHealth() * s.healthFraction()));
        if (p.getHealth() > cap + 0.01F) p.setHealth(cap);
    }

    /** Cubic red particles where the body bleeds, visible to every player (and to clients without the mod). */
    private static void bloodParticles(ServerPlayer p, BodyState s) {
        if (!(p.level() instanceof ServerLevel sl)) return;
        BodyState.Bleeding b = s.bleedingLevel();
        double yaw = Math.toRadians(p.getYRot());
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);   // the player's right
        BlockParticleOption red = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (BodyPart part : BodyPart.all()) {
            boolean show = (s.isLost(part) && !s.isSutured(part) && b != BodyState.Bleeding.NINGUNO) || (!s.isLost(part) && s.partState(part) == BodyState.PartState.CRITICA);
            if (!show) continue;
            double h = switch (part) { case HEAD -> 1.55; case TORSO -> 1.1; case ARM_L, ARM_R -> 1.1; case LEG_L, LEG_R -> 0.55; default -> 0.1; };
            double side = part.side() * (part.isArm() ? 0.4 : part.isLeg() || part.isFoot() ? 0.15 : 0);
            int n = b == BodyState.Bleeding.CRITICO ? 4 : b == BodyState.Bleeding.GRAVE ? 2 : 1;
            sl.sendParticles(red, p.getX() + rx * side, p.getY() + h, p.getZ() + rz * side, n, 0.05, 0.05, 0.05, 0.02);
        }
    }

    // ------------------------------------------------------------------ treatment items

    public enum Treatment { BANDAGE, TOURNIQUET, SUTURE, EMERGENCY, BLOOD }

    /** Applies a treatment item's effect. Returns true when something was done (the item is then consumed). Server side only. */
    public static boolean treat(ServerPlayer p, Treatment kind) {
        Holder h = holder(p);
        if (h.state == null || h.state.isDead()) return false;
        BodyState s = h.state;
        List<BodyEvent> ev = new ArrayList<>();
        boolean done = false;
        switch (kind) {
            case BANDAGE -> done = s.applyBandage();
            case TOURNIQUET -> done = s.applyTourniquet();
            case BLOOD -> done = s.replenishBlood(30);
            case SUTURE -> { for (BodyPart part : BodyPart.all()) if (!done && s.isLost(part) && !s.isSutured(part) && (part.isArm() || part.isLeg() || part.isFoot())) done = s.applySuture(part); }
            case EMERGENCY -> { for (BodyPart part : BodyPart.all()) if (!done && s.inWindow(part)) { List<BodyEvent> e2 = s.emergencyTreatment(part); ev.addAll(e2); done = !e2.isEmpty(); } }
        }
        handle(p, h, ev);
        persist(p, h);
        applyDerived(p, s);
        String key = done ? "mzcheckpoint.tratamiento.ok" : "mzcheckpoint.tratamiento.sin_efecto";
        p.displayClientMessage(Component.translatableWithFallback(key, done ? "Tratamiento aplicado." : "No hay nada que tratar con esto."), true);
        return done;
    }

    // ------------------------------------------------------------------ bag (A11) and hand locks

    /** The arm that holds the main hand: the player's own setting (left-handed players have it on the left). LivingEntity#getMainArm is already used by WhipWorld. */
    static BodyPart mainArm(ServerPlayer p) { return p.getMainArm() == HumanoidArm.LEFT ? BodyPart.ARM_L : BodyPart.ARM_R; }

    static BodyPart offhandArm(ServerPlayer p) { return mainArm(p).opposite(); }

    private static void bagMaintenance(ServerPlayer p, BodyState s) {
        String raw = p.getAttachedOrElse(BAG_RAW, "");
        List<String> notes = new ArrayList<>();
        Bag<ItemStack> bag = Bag.decode(raw, new McItemCodec(p.registryAccess()), notes::add);
        for (String n : notes) if (WARNED_UNREADABLE.add(UUID.nameUUIDFromBytes((p.getUUID() + n).getBytes()))) log("bolsa de " + p.getName().getString() + ": " + n);
        if (bag.isUnreadable()) return;
        ArmorPolicy.Locked locked = ArmorPolicy.locked(s, offhandArm(p));
        boolean changed = false;
        EquipmentSlot[] slots = {EquipmentSlot.OFFHAND, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        BagSource[] sources = {BagSource.OFFHAND_ARM_LOSS, BagSource.ARMOR_LEGGINGS, BagSource.ARMOR_BOOTS};
        for (int i = 0; i < 3; i++) {
            if (!locked.has(sources[i])) continue;
            ItemStack worn = p.getItemBySlot(slots[i]);
            if (worn.isEmpty()) continue;
            // the item leaves the slot only after the bag accepted it; if not, it stays where it is
            if (bag.deposit(sources[i], worn.copy())) { p.setItemSlot(slots[i], ItemStack.EMPTY); changed = true; }
        }
        Bag.Delivery d = bag.deliver(src -> ArmorPolicy.releasable(src, locked), stack -> {
            if (p.getInventory().getFreeSlot() < 0) return false;
            ItemStack c = stack.copy();
            return p.getInventory().add(c) && c.isEmpty();
        }, n -> log("bolsa de " + p.getName().getString() + ": " + n));
        if (d.delivered() > 0) changed = true;
        if (changed) { p.setAttached(BAG_RAW, bag.encode()); p.inventoryMenu.broadcastChanges(); }
    }

    private static boolean handLost(ServerPlayer p, InteractionHand hand) {
        Holder h = holder(p);
        if (h.state == null) return false;
        return h.state.isLost(hand == InteractionHand.MAIN_HAND ? mainArm(p) : offhandArm(p));
    }

    private static void registerHandLocks() {
        UseItemCallback.EVENT.register((pl, w, hand) -> pl instanceof ServerPlayer p && handLost(p, hand) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((pl, w, hand, hit) -> pl instanceof ServerPlayer p && handLost(p, hand) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((pl, w, hand, ent, hit) -> pl instanceof ServerPlayer p && handLost(p, hand) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((pl, w, hand, pos, dir) -> pl instanceof ServerPlayer p && handLost(p, InteractionHand.MAIN_HAND) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((pl, w, hand, ent, hit) -> pl instanceof ServerPlayer p && handLost(p, InteractionHand.MAIN_HAND) ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    // ------------------------------------------------------------------ death / join / restore verification

    private static void onDeath(ServerPlayer p) {
        if (store == null || isSimulated(p)) return;
        BODY_RESTORED.remove(p.getUUID());
        SuspensionStore.ReadResult r = store.read(p.getUUID());
        if (r.status() == SuspensionStore.ReadStatus.LEGIBLE && r.record().phase == SuspensionRecord.Phase.SUSPENDIDO) {
            if (!store.markRestoring(p.getUUID())) log("no se pudo escribir RESTAURANDO para " + p.getName().getString());
        }
    }

    private static void onJoin(MinecraftServer server, ServerPlayer p) {
        if (store == null || isSimulated(p)) return;
        SuspensionStore.ReadResult r = store.read(p.getUUID());
        if (r.status() == SuspensionStore.ReadStatus.ILEGIBLE) { log("registro de suspensión ilegible de " + p.getName().getString() + ": se conserva, el guardado sigue cerrado"); return; }
        if (r.status() == SuspensionStore.ReadStatus.AUSENTE) return;
        SuspensionRecord rec = r.record();
        Holder h = holder(p);
        if (rec.phase == SuspensionRecord.Phase.SUSPENDIDO && h.state != null && store.deleteIfHealed(p.getUUID(), h.state)) { log("registro obsoleto borrado (cuerpo sano)"); return; }
        ZeroCheckpoint.rehydratePersonal(p, rec.checkpoint, rec.body);
        if (rec.phase == SuspensionRecord.Phase.RESTAURANDO) server.execute(() -> ZeroCheckpoint.resumeRestore(server, p));   // interrupted restoration: resumed
    }

    /**
     * Called by ZeroCheckpoint when a restore ends. Verifies it, classifies it and applies the effect on the record.
     * Returns the success flag that may be sent to the client (never true when the server could not verify).
     */
    public static boolean onRestoreDone(ServerPlayer p, boolean success, boolean sharedMode, boolean personal) {
        if (store == null) return success;
        UUID id = p.getUUID();
        SuspensionStore.ReadResult r = store.read(id);
        if (r.status() == SuspensionStore.ReadStatus.AUSENTE) { BODY_RESTORED.remove(id); return success; }   // normal return, no record
        if (r.status() == SuspensionStore.ReadStatus.ILEGIBLE) return false;
        Holder h = holder(p);
        boolean started = r.record().phase == SuspensionRecord.Phase.RESTAURANDO;
        boolean bodyOk = BODY_RESTORED.contains(id);
        RestoreOutcome.Scope scope = personal || sharedMode ? RestoreOutcome.Scope.PERSONAL : RestoreOutcome.Scope.COMPLETO;
        RestoreOutcome.Plan plan = RestoreOutcome.plan(scope, sharedMode, !sharedMode, true, true, false);
        Map<RestoreOutcome.Layer, RestoreOutcome.Status> rep = new EnumMap<>(RestoreOutcome.Layer.class);
        // Layers that Rewind does not report (time/weather, blocks, extra state) are taken as restored when the restore did not fail:
        // a degradation of those layers is NOT detectable yet (see notes).
        for (RestoreOutcome.Layer l : RestoreOutcome.Layer.values()) rep.put(l, success ? RestoreOutcome.Status.RESTAURADA : RestoreOutcome.Status.FALLIDA);
        rep.put(RestoreOutcome.Layer.CUERPO, bodyOk ? RestoreOutcome.Status.RESTAURADA : RestoreOutcome.Status.FALLIDA);
        boolean noLost = h.state != null && !h.state.anyLost() && !h.state.anyWindow();
        RestoreOutcome.Verification v = new RestoreOutcome.Verification(bodyOk, noLost, p.isAlive());
        RestoreOutcome.Classified c = RestoreOutcome.classify(plan, started, rep, v, false);
        log("restauración de " + p.getName().getString() + ": " + c.result() + " " + c.notes());
        BODY_RESTORED.remove(id);
        if (c.recordEffect() == RestoreOutcome.RecordEffect.BORRAR) {
            if (store.deleteVerified(id, c)) ZeroCheckpoint.clearPersonal(id);
            else log("no se pudo borrar el registro verificado de " + p.getName().getString());
        }
        if (c.result() == RestoreOutcome.Result.DEGRADADA) p.sendSystemMessage(Component.translatableWithFallback("mzcheckpoint.retorno.degradada", "El retorno se completó solo en parte."));
        if (c.result() == RestoreOutcome.Result.FALLIDA) p.sendSystemMessage(Component.translatableWithFallback("mzcheckpoint.retorno.fallida", "No se pudo completar el retorno."));
        return c.result() != RestoreOutcome.Result.FALLIDA && success;
    }

    // ------------------------------------------------------------------ /cuerpo

    private static void registerCommand() {
        CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(
            Commands.literal("cuerpo")
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Holder h = holder(p);
                    if (h.state == null) { c.getSource().sendFailure(Component.literal("Tu estado corporal no se pudo leer; se conserva sin cambios.")); return 0; }
                    c.getSource().sendSuccess(() -> Component.literal(describe(h.state)), false);
                    return 1;
                })
                .then(Commands.literal("admin").requires(RezeroMap::admin)
                    .then(Commands.literal("dano")
                        .then(Commands.argument("parte", StringArgumentType.word())
                            .then(Commands.argument("n", DoubleArgumentType.doubleArg(0.1, 1000)).executes(c -> admin(c, "dano")))))
                    .then(Commands.literal("tratar")
                        .then(Commands.argument("tipo", StringArgumentType.word()).executes(c -> admin(c, "tratar"))
                            .then(Commands.argument("parte", StringArgumentType.word()).executes(c -> admin(c, "tratar")))))
                    .then(Commands.literal("sangre")
                        .then(Commands.argument("n", DoubleArgumentType.doubleArg(1, 100)).executes(c -> admin(c, "sangre")))))));
    }

    private static int admin(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c, String what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Holder h = holder(p);
        if (h.state == null) { c.getSource().sendFailure(Component.literal("Estado ilegible: no se modifica.")); return 0; }
        List<BodyEvent> ev = new ArrayList<>();
        String msg = "ok";
        try {
            switch (what) {
                case "dano" -> {
                    BodyPart part = BodyPart.fromKey(StringArgumentType.getString(c, "parte"));
                    if (part == null) { c.getSource().sendFailure(Component.literal("Parte desconocida. Usa: head torso arm_l arm_r leg_l leg_r foot_l foot_r")); return 0; }
                    ev.addAll(h.state.damage(part, DoubleArgumentType.getDouble(c, "n")));
                }
                case "tratar" -> {
                    String t = StringArgumentType.getString(c, "tipo");
                    BodyPart part = null;
                    try { part = BodyPart.fromKey(StringArgumentType.getString(c, "parte")); } catch (IllegalArgumentException ignored) { }
                    boolean done = switch (t) {
                        case "vendaje" -> h.state.applyBandage();
                        case "torniquete" -> h.state.applyTourniquet();
                        case "sutura" -> part != null && h.state.applySuture(part);
                        case "emergencia" -> { if (part == null) yield false; List<BodyEvent> e2 = h.state.emergencyTreatment(part); ev.addAll(e2); yield !e2.isEmpty(); }
                        default -> false;
                    };
                    msg = done ? "tratamiento aplicado" : "no se pudo aplicar (tipo: vendaje|torniquete|sutura|emergencia; sutura/emergencia piden parte)";
                }
                case "sangre" -> msg = h.state.replenishBlood(DoubleArgumentType.getDouble(c, "n")) ? "sangre repuesta" : "sin efecto";
            }
        } finally {
            handle(p, h, ev);
            persist(p, h);
            applyDerived(p, h.state);
        }
        String out = msg;
        c.getSource().sendSuccess(() -> Component.literal(out), false);
        return 1;
    }

    private static String describe(BodyState s) {
        StringBuilder b = new StringBuilder();
        for (BodyPart p : BodyPart.all()) {
            b.append(p.key()).append(": ").append(String.format(Locale.ROOT, "%.1f", s.health(p))).append('/').append((int) balance.maxHealth(p))
             .append(" ").append(s.partState(p).name().toLowerCase(Locale.ROOT)).append('\n');
        }
        b.append("sangre ").append(String.format(Locale.ROOT, "%.1f", s.blood())).append("% | sangrado ").append(s.bleedingLevel().name().toLowerCase(Locale.ROOT));
        return b.toString();
    }
}
