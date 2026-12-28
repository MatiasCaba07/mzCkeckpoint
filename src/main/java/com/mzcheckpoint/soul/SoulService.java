package com.mzcheckpoint.soul;

import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.cult.CultRules;
import com.mzcheckpoint.cult.Cultist;
import com.mzcheckpoint.encyclopedia.Encyclopedia;
import com.mzcheckpoint.mabeast.CurseService;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.witch.WitchSounds;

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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Server side of souls and Od Lagna, and the only door for other systems:
 * {@link #natureOf}, {@link #isExceptional}, {@link #reading}, {@link #disturb}, {@link #observe}.
 *
 * It only LISTENS to Fabric events and registers as a participant of {@link Rewind}; it never changes checkpoints or Return by Death.
 * Nothing is sent to the client except messages, sounds, particles and the Encyclopedia discoveries (which already sync themselves).
 * Files: {@code <world>/mzcheckpoint/soul/od_lagna.txt}. Commands (admin): /zeroalma estado | protagonista.
 */
public final class SoulService implements ModInitializer {
    private static final String MOD_ID = "mzcheckpoint";
    private static final int TICKS = 40, SAVE_TICKS = 20 * 60;
    private static final double FACTOR_RANGE = 10.0, WITNESS_RANGE = 16.0;
    private static final int RESIDUE_GAIN = 10, RESIDUE_DECAY = 2;
    private static final long REACTION_COOLDOWN = 20L * 60;

    private static AttachmentType<SoulProfile> PROFILE;
    private static SoulService instance;

    private OdLagnaRecord lagna = new OdLagnaRecord();
    private Path file;
    private final Map<UUID, Long> nextReaction = new HashMap<>();

    // ------------------------------------------------------------------ API for other systems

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
        boolean cursed = CurseService.isCursed(p.getUUID());
        int depth = 0;
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b != null) for (int i = 1; i <= 3; i++) if (b.hasFlag("echidna_soul_" + i)) depth = i;
        return new SoulReading(s.observationCount(), isExceptional(p), s.returns(), SoulModel.integrity(s.residue(), cursed),
                SoulModel.odState(s.residue(), cursed), SoulModel.gate(s.residue(), cursed), cursed, s.residue() > 0, depth);
    }

    /** A Witch Factor, or whatever uses one, disturbs this soul. It never gives the factor or its Authority to the player. */
    public static void disturb(ServerPlayer p, int amount) { profile(p).addResidue(Math.max(0, amount)); }

    /** Tells the player something the first time they notice it and opens the related Encyclopedia entries. */
    public static void observe(ServerPlayer p, SoulObservation o) {
        if (!profile(p).notice(o.name())) return;
        if (o.message != null) p.displayClientMessage(Component.literal(o.message), false);
        for (String id : o.entries()) Encyclopedia.discover(p, id);
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onInitialize() {
        instance = this;
        PROFILE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(MOD_ID, "soul"),
                b -> b.persistent(SoulProfile.CODEC).copyOnDeath().initializer(SoulProfile::new));

        ServerLifecycleEvents.SERVER_STARTED.register(s -> safe(() -> load(s)));
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> safe(this::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { lagna = new OdLagnaRecord(); file = null; nextReaction.clear(); });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> safe(() -> {
            // the first player to enter a world is its protagonist (an admin can move it with /zeroalma protagonista)
            if (lagna.protagonist() == null) lagna.setProtagonist(handler.getPlayer().getUUID());
        }));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> safe(() -> onDeath(entity)));
        ServerTickEvents.END_SERVER_TICK.register(s -> safe(() -> tick(s)));

        // body timeline: the factor residue goes back with the checkpoint, the marks of the soul do not
        Rewind.PLAYER_STATE.<Integer>register("soul", p -> profile(p).snapshot(), (p, s) -> profile(p).restore(s));
        Rewind.addListener((level, owner, checkpointAt) -> safe(() -> lagna.rewind(checkpointAt)));

        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(Commands.literal("zeroalma").requires(RezeroMap::admin)
            .then(Commands.literal("estado").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                SoulReading r = reading(p);
                String msg = "Alma: " + natureOf(p) + " | integridad " + r.integrity() + " | Od " + r.od() + " | Puerta " + r.gate()
                        + " | regresos " + r.returns() + " | residuo " + profile(p).residue() + " | vínculos " + bonds(p)
                        + " | Od Lagna: " + lagna.size() + " almas";
                ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                return 1;
            }))
            .then(Commands.literal("protagonista").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                lagna.setProtagonist(p.getUUID());
                ctx.getSource().sendSuccess(() -> Component.literal("Ahora eres el protagonista de este mundo."), false);
                return 1;
            }))));
    }

    // ------------------------------------------------------------------ events

    private void onDeath(LivingEntity e) {
        if (!(e.level() instanceof ServerLevel level)) return;
        SoulModel.Nature nature = natureOf(e);
        if (nature == SoulModel.Nature.NONE || nature == SoulModel.Nature.MABEAST || nature == SoulModel.Nature.SPIRIT
                || nature == SoulModel.Nature.BODILESS) return;
        lagna.receive(level.getServer().overworld().getGameTime(), e.getUUID(), nature);

        if (e instanceof ServerPlayer p) {
            // only the holder of Return by Death carries the death with him
            if (nature == SoulModel.Nature.SEALED) profile(p).markReturn();
            return;
        }
        if (nature != SoulModel.Nature.FACTOR_BEARER) return;
        // the factor is not collected by anyone: only those nearby see the soul leave
        level.sendParticles(ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 1.0, e.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(e) <= WITNESS_RANGE * WITNESS_RANGE) observe(p, SoulObservation.SOUL_DEPARTS);
    }

    private void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % SAVE_TICKS == 0 && lagna.isDirty()) save();
        if (now % TICKS != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            SoulProfile s = profile(p);
            if (s.returns() > 0) observe(p, SoulObservation.RETURN_STRAIN);
            if (CurseService.isCursed(p.getUUID()) && !p.isCreative()) observe(p, SoulObservation.CURSE_DRAIN);

            ServerLevel level = (ServerLevel) p.level();
            boolean near = !p.isCreative() && !level.getEntitiesOfClass(Cultist.class, p.getBoundingBox().inflate(FACTOR_RANGE),
                    c -> c.isAlive() && c.rank() == CultRules.Rank.CHAMPION).isEmpty();
            if (!near) { s.addResidue(-RESIDUE_DECAY); continue; }
            disturb(p, RESIDUE_GAIN);
            observe(p, SoulObservation.FACTOR_NEAR);
            if (s.residue() >= SoulModel.STRONG_RESIDUE) react(p, level);
        }
    }

    /** A soul under a Factor: an ordinary one suffers interference; the protagonist's holds, and the Witch answers. */
    private void react(ServerPlayer p, ServerLevel level) {
        long time = level.getServer().getTickCount();
        if (time < nextReaction.getOrDefault(p.getUUID(), 0L)) return;
        nextReaction.put(p.getUUID(), time + REACTION_COOLDOWN);
        if (!isExceptional(p)) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            return;
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), WitchSounds.HEARTBEAT, SoundSource.AMBIENT, 0.8F, 0.9F);
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b != null) b.addScent(10);
        observe(p, SoulObservation.FACTOR_ANSWERED);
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
