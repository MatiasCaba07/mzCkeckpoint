package com.mzcheckpoint.soul;

import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.cult.Cultist;
import com.mzcheckpoint.encyclopedia.Encyclopedia;
import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.mabeast.CurseService;
import com.mzcheckpoint.mabeast.Wolgarm;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryKeys;
import com.mzcheckpoint.memory.MemoryService;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Server side of souls and Od Lagna, and the only door for other systems: {@link #natureOf}, {@link #isExceptional}, {@link #reading},
 * {@link #addSource}, {@link #disturb}, {@link #mark}, {@link #observe}, {@link #record}.
 *
 * It only LISTENS to Fabric events and registers as a participant of {@link Rewind}; it never changes checkpoints or Return by Death.
 * Nothing is sent to the client except messages, sounds, particles and the Encyclopedia discoveries (which already sync themselves).
 * Files: {@code <world>/mzcheckpoint/soul/od_lagna.txt}. Commands (admin): /zeroalma estado | protagonista | reiniciar.
 */
public final class SoulService implements ModInitializer {
    private static final String MOD_ID = "mzcheckpoint";
    private static final int TICKS = 40, PHENOMENA_TICKS = 100, SAVE_TICKS = 20 * 60;
    private static final double WITNESS_RANGE = 16.0;
    private static final int FACTOR_BLUR_RADIUS = 32;

    private static final List<SoulSource> SOURCES = new CopyOnWriteArrayList<>();
    private static AttachmentType<SoulProfile> PROFILE;
    private static SoulService instance;

    private final SoulSources builtIn = new SoulSources();
    private final OdLagnaPhenomena phenomena = new OdLagnaPhenomena();
    private final SoulAnomalies anomalies = new SoulAnomalies(() -> this.lagna);
    private OdLagnaRecord lagna = new OdLagnaRecord();
    private Path file;
    private long lastGreatFall = Long.MIN_VALUE / 2;

    // ------------------------------------------------------------------ API for other systems

    public static void addSource(SoulSource source) { SOURCES.add(source); }

    public static SoulModel.Nature natureOf(Entity e) {
        if (e instanceof ServerPlayer p) return isExceptional(p) ? SoulModel.Nature.SEALED : SoulModel.Nature.PERSON;
        Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return key == null || !MOD_ID.equals(key.getNamespace()) ? SoulModel.Nature.NONE : SoulModel.natureOf(key.getPath());
    }

    /** True for the protagonist of this world. Server only: never tell the client why. */
    public static boolean isExceptional(ServerPlayer p) {
        return instance != null && p.getUUID().equals(instance.lagna.protagonist());
    }

    public static SoulProfile profile(ServerPlayer p) { return p.getAttachedOrCreate(PROFILE); }

    public static Set<SoulModel.Bond> bonds(ServerPlayer p) {
        Set<SoulModel.Bond> out = EnumSet.noneOf(SoulModel.Bond.class);
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b != null && b.scent() > 0) out.add(SoulModel.Bond.ENVY_SCENT);
        if (CurseService.isCursed(p.getUUID())) out.add(SoulModel.Bond.WOLGARM_CURSE);
        if (isExceptional(p) && profile(p).returns() > 0) out.add(SoulModel.Bond.RETURN_AUTHORITY);
        return out;
    }

    public static SoulReading reading(ServerPlayer p) {
        SoulProfile s = profile(p);
        boolean cursed = CurseService.isCurseActive(p.getUUID());
        int residue = s.intensity(SoulModel.Alteration.FACTOR_RESIDUE);
        // whispers, echoes of a death and places where something remains all unsettle the soul the same way
        int disquiet = Math.max(s.intensity(SoulModel.Alteration.WHISPER),
                Math.max(s.intensity(SoulModel.Alteration.DEATH_ECHO), s.intensity(SoulModel.Alteration.PLACE_STIR)));
        int evidence = s.marks().size();
        for (String o : s.observed()) if (SoulObservation.isEvidence(o)) evidence++;

        int stage = 0, choice = 0, teas = 0, seenEvidence = 0;
        boolean looked = false;
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b != null) {
            for (String f : b.flags()) {
                if (f.startsWith("echidna_tea_")) teas++;
                else if (f.startsWith("echidna_soul_ev_")) seenEvidence = Math.max(seenEvidence, number(f));
            }
            for (int i = 1; i <= 3; i++) if (b.hasFlag("echidna_soul_" + i)) stage = i;
            if (b.hasFlag("echidna_soul_choice_1")) choice = 1; else if (b.hasFlag("echidna_soul_choice_2")) choice = 2;
            looked = b.hasFlag("echidna_soul_tea_" + teas);
        }
        return new SoulReading(evidence, isExceptional(p), s.returns(), SoulModel.integrity(residue, disquiet, cursed),
                SoulModel.odState(residue, disquiet, cursed), SoulModel.gate(residue, cursed), cursed, s.has(SoulModel.Mark.FACTOR_TOUCHED),
                Set.copyOf(s.marks()), stage, choice, evidence > seenEvidence, looked, instance == null ? 0 : instance.lagna.distortedCount());
    }

    private static int number(String flag) {
        try { return Integer.parseInt(flag.substring(flag.lastIndexOf('_') + 1)); } catch (NumberFormatException e) { return 0; }
    }

    /** A Witch Factor, or whatever uses one, disturbs this soul. It never gives the factor or its Authority to the player. */
    public static void disturb(ServerPlayer p, int amount) { profile(p).add(SoulModel.Alteration.FACTOR_RESIDUE, Math.max(0, amount)); }

    public static void mark(ServerPlayer p, SoulModel.Mark m) {
        if (profile(p).addMark(m)) Encyclopedia.discover(p, "magic/soul_marks");
    }

    /** Tells the player something the first time they notice it and opens the related Encyclopedia entry. */
    public static void observe(ServerPlayer p, SoulObservation o) {
        if (!profile(p).notice(o.name())) return;
        if (o.message != null) p.displayClientMessage(Component.literal(o.message), false);
        if (o.entry != null) Encyclopedia.discover(p, o.entry);
    }

    /** Writes an event in Od Lagna's record at the position of {@code at}; {@code distortion} may be null. */
    public static void record(Entity at, UUID soul, SoulModel.Nature nature, OdLagnaRecord.Kind kind, OdLagnaRecord.Distortion distortion) {
        if (instance == null || !(at.level() instanceof ServerLevel level)) return;
        long now = level.getServer().overworld().getGameTime();
        OdLagnaRecord.Entry e = new OdLagnaRecord.Entry(now, soul, nature, kind, MemoryKeys.cleanId(level.dimension().toString()),
                at.getBlockX(), at.getBlockY(), at.getBlockZ());
        if (distortion != null) e.distort(distortion, now);
        instance.lagna.receive(e);
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onInitialize() {
        instance = this;
        PROFILE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(MOD_ID, "soul"),
                b -> b.persistent(SoulProfile.CODEC).copyOnDeath().initializer(SoulProfile::new));
        builtIn.register();
        anomalies.register();
        SoulCharacters.register();

        ServerLifecycleEvents.SERVER_STARTED.register(s -> safe(() -> load(s)));
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> safe(this::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            lagna = new OdLagnaRecord(); file = null; lastGreatFall = Long.MIN_VALUE / 2; builtIn.clear(); phenomena.clear(); anomalies.clear(); SoulCharacters.clear();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> safe(() -> {
            // the first player to enter a world is its protagonist (an admin can move it with /zeroalma protagonista)
            if (lagna.protagonist() == null) lagna.setProtagonist(handler.getPlayer().getUUID());
        }));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> safe(() -> onDeath(entity, source)));
        ServerTickEvents.END_SERVER_TICK.register(s -> safe(() -> tick(s)));

        // body timeline: the alterations go back with the checkpoint; returns, marks and knowledge do not
        Rewind.PLAYER_STATE.<SoulProfile.Snapshot>register("soul", p -> profile(p).snapshot(), (p, s) -> profile(p).restore(s));
        Rewind.addListener((level, owner, checkpointAt) -> safe(() -> { lagna.rewind(checkpointAt); builtIn.reset(null); lastGreatFall = Long.MIN_VALUE / 2; }));   // a fall that was undone can be recorded again

        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(Commands.literal("zeroalma").requires(RezeroMap::admin)
            .then(Commands.literal("estado").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                SoulReading r = reading(p);
                SoulProfile s = profile(p);
                String msg = "Alma: " + natureOf(p) + " | integridad " + r.integrity() + " | Od " + r.od() + " | Puerta " + r.gate()
                        + " | regresos " + r.returns() + "\nAlteraciones " + s.snapshot().alterations() + " | marcas " + s.marks() + " | vínculos " + bonds(p)
                        + "\nObservaciones " + s.observed() + "\nInvestigación de Echidna: " + r.stage() + "/3, pruebas " + r.evidence()
                        + " | Od Lagna: " + lagna.size() + " registros (" + lagna.distortedCount() + " distorsionados)";
                ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                return 1;
            }))
            .then(Commands.literal("protagonista").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                lagna.setProtagonist(p.getUUID());
                ctx.getSource().sendSuccess(() -> Component.literal("Ahora eres el protagonista de este mundo."), false);
                return 1;
            }))
            .then(Commands.literal("reiniciar").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                profile(p).forget();
                builtIn.reset(p.getUUID());
                ctx.getSource().sendSuccess(() -> Component.literal("Tu alma quedó como al principio (solo para pruebas)."), false);
                return 1;
            }))));
    }

    // ------------------------------------------------------------------ events

    private void onDeath(LivingEntity e, DamageSource source) {
        if (!(e.level() instanceof ServerLevel level)) return;
        if (e instanceof ServerPlayer p) { onPlayerDeath(p, source); return; }
        SoulModel.Nature nature = natureOf(e);
        if (!nature.recorded) return;

        if (nature == SoulModel.Nature.GREAT_BEAST) {
            long now = level.getServer().getTickCount();
            if (!(e instanceof LeviathanEntity) || now - lastGreatFall < 20L * 600) return;
            lastGreatFall = now;
            record(e, e.getUUID(), nature, OdLagnaRecord.Kind.BEAST_FALL, null);
            for (ServerPlayer p : level.players()) observe(p, SoulObservation.GREAT_FALL);
            return;
        }
        boolean factor = nature == SoulModel.Nature.FACTOR_BEARER;
        if (factor) lagna.distort(MemoryKeys.cleanId(level.dimension().toString()), e.getX(), e.getY(), e.getZ(), FACTOR_BLUR_RADIUS,
                OdLagnaRecord.Distortion.BLURRED, level.getServer().overworld().getGameTime());
        record(e, e.getUUID(), nature, factor ? OdLagnaRecord.Kind.FACTOR_RELEASE : OdLagnaRecord.Kind.DEPARTURE, nature.clear ? null : OdLagnaRecord.Distortion.BLURRED);
        if (!factor) return;
        // the factor is not collected by anyone: those nearby only see the soul leave
        level.sendParticles(ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 1.0, e.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(e) <= WITNESS_RANGE * WITNESS_RANGE) observe(p, SoulObservation.SOUL_DEPARTS);
    }

    private void onPlayerDeath(ServerPlayer p, DamageSource source) {
        builtIn.reset(p.getUUID());
        SoulModel.Nature nature = natureOf(p);
        if (nature.recorded) record(p, p.getUUID(), nature, OdLagnaRecord.Kind.DEPARTURE, null);
        if (nature != SoulModel.Nature.SEALED) return;

        // only the holder of Return by Death carries his deaths with him
        SoulProfile s = profile(p);
        s.markReturn();
        mark(p, SoulModel.Mark.RETURNED);
        if (s.returns() >= SoulModel.OFTEN_RETURNED) mark(p, SoulModel.Mark.RETURNED_OFTEN);
        Entity killer = source.getEntity();
        if (killer instanceof Wolgarm) mark(p, SoulModel.Mark.DEVOURED);
        else if (killer instanceof Cultist) mark(p, SoulModel.Mark.CULT_WOUND);
        else if (killer instanceof LeviathanEntity) mark(p, SoulModel.Mark.WHALE_SHADOW);
    }

    private void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % SAVE_TICKS == 0) save();
        boolean sense = now % TICKS == 0, show = now % PHENOMENA_TICKS == 0;
        if (!sense && !show) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            ServerLevel level = (ServerLevel) p.level();
            SoulProfile s = profile(p);
            boolean exceptional = isExceptional(p);
            if (sense) {
                s.fade(SoulSources.soothed(p));
                if (s.returns() > 0) observe(p, SoulObservation.RETURN_STRAIN);
                if (s.has(SoulModel.Mark.RETURNED_OFTEN)) observe(p, SoulObservation.MANY_RETURNS);
                if (s.has(SoulModel.Mark.WHALE_SHADOW)) observe(p, SoulObservation.WHALE_MEMORY);
                for (SoulSource source : SOURCES) safe(() -> source.sense(p, level, s, exceptional));
            }
            if (show) safe(() -> phenomena.tick(p, level, s, exceptional, lagna));
        }
    }

    // ------------------------------------------------------------------ persistence

    private void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("soul").resolve("od_lagna.txt");
        UUID joined = lagna.protagonist();
        try {
            if (Files.isRegularFile(file)) lagna = OdLagnaRecord.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        } catch (Exception e) {
            // keep the unreadable file untouched: saving over it would lose the world's record
            System.out.println("[mzcheckpoint] od lagna: registro ilegible, no se sobrescribirá: " + e);
            file = null;
        }
        if (lagna.protagonist() == null && joined != null) lagna.setProtagonist(joined);
    }

    private void save() {
        if (file == null || !lagna.isDirty()) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("od_lagna.tmp");
            Files.write(tmp, lagna.write().getBytes(StandardCharsets.UTF_8));
            try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
            lagna.markClean();
        } catch (Exception e) { System.out.println("[mzcheckpoint] od lagna: no se pudo guardar: " + e); }
    }

    private static void safe(Runnable r) {
        try { r.run(); } catch (Throwable t) { System.out.println("[mzcheckpoint] almas: " + t); }
    }
}
