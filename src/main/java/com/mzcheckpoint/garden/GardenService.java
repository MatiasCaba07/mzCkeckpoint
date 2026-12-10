package com.mzcheckpoint.garden;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.brigadier.CommandDispatcher;
import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.realm.RealmProgress;
import com.mzcheckpoint.realm.RealmRules;
import com.mzcheckpoint.realm.RealmService;
import com.mzcheckpoint.structure.StructureService;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Garden of Echidna (server): dimension {@code mzcheckpoint:garden} (data/mzcheckpoint/dimension/garden.json: flat void, the_void biome = no monsters).
 *  - {@link #enter}: called by {@code GardenGateService.onEnter}. Re-validates the player (WORTHY via RealmRules.mayCross), builds the hill once
 *    (spread over ticks, restart-safe: the "built" file is written only when complete) and teleports; progress, memories and the gate are untouched.
 *  - Leave: sneak + right click on a chair, or /zerogarden leave. Returns to the Sanctuary, in front of the gate. Falling off the hill puts you back on it.
 *  - Protection: nobody (but creative) breaks or places blocks; no damage except void/kill; so Return by Death has nothing to undo inside.
 *  - Persistence: {@code <world>/mzcheckpoint/garden/built.txt} (plan version) and {@code <uuid>.txt} (visits, stage for {@link EchidnaPrep}).
 * UNVERIFIED APIs: ServerPlayer#teleportTo(ServerLevel,x,y,z,Set<Relative>,yaw,pitch,boolean), Relative, ServerLivingEntityEvents.ALLOW_DAMAGE,
 * DamageTypeTags.BYPASSES_INVULNERABILITY, CommandRegistrationCallback (v2), ServerLevel#players(), Registries.DIMENSION, ParticleTypes.CHERRY_LEAVES.
 */
public final class GardenService implements ModInitializer {
    public static final Identifier DIM_ID = Identifier.fromNamespaceAndPath("mzcheckpoint", "garden");
    public static final ResourceKey<Level> DIM = ResourceKey.create(Registries.DIMENSION, DIM_ID);

    private static final int W = GardenPlan.A * 2 + 1, TOTAL = W * W, COLUMNS_PER_TICK = 220, LEAVE_COOLDOWN = 80;
    private static Path dir;
    private static boolean built, building;
    private static int cursor;
    private static final Set<UUID> waiting = new LinkedHashSet<>();
    private static final Map<UUID, Long> noEnterUntil = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            dir = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("garden");
            built = readBuilt(); building = false; cursor = 0; waiting.clear(); noEnterUntil.clear();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { dir = null; built = false; building = false; cursor = 0; waiting.clear(); noEnterUntil.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] Jardin: " + t); } });
        PlayerBlockBreakEvents.BEFORE.register((lv, pl, pos, st, be) -> !lv.dimension().equals(DIM) || pl.isCreative());
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> !(e instanceof ServerPlayer p && p.level().dimension().equals(DIM))
            || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!level.dimension().equals(DIM)) return InteractionResult.PASS;
            boolean chair = level.getBlockState(hit.getBlockPos()).is(GardenBlocks.CHAIR);
            if (chair) {
                if (level.isClientSide()) return InteractionResult.SUCCESS;
                if (player instanceof ServerPlayer sp) {
                    if (sp.isShiftKeyDown()) leave(sp);
                    else com.mzcheckpoint.echidna.TeaCeremony.onChair(sp, hit.getBlockPos());
                }
                return InteractionResult.SUCCESS;
            }
            if (!player.isCreative() && player.getItemInHand(hand).getItem() instanceof BlockItem) return InteractionResult.FAIL;
            return InteractionResult.PASS;
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> register(d));
    }

    // ------------------------------------------------------------------ entering / leaving
    private static boolean realmAllows(ServerPlayer p) {
        RealmProgress rp = RealmService.progressOf(p.getUUID());
        return rp != null && RealmRules.mayCross(rp);
    }

    /** Realm progress allows the crossing AND the player carries the crystal pendant. */
    private static boolean authorised(ServerPlayer p) { return realmAllows(p) && GardenPendant.has(p); }

    /** Plug-in for GardenGateService.onEnter. Safe to call every few ticks while the player stands at the open gate. */
    public static void enter(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        if (s == null || dir == null || !p.isAlive() || !p.level().dimension().equals(Level.OVERWORLD)) return;
        if (s.getTickCount() < noEnterUntil.getOrDefault(p.getUUID(), 0L) || waiting.contains(p.getUUID())) return;
        if (!authorised(p)) {
            if (realmAllows(p)) p.displayClientMessage(Component.translatable("message.mzcheckpoint.pendant_missing"), true);
            return;
        }
        if (s.getLevel(DIM) == null) { p.displayClientMessage(Component.literal("El Jardin no esta disponible (falta la dimension mzcheckpoint:garden)."), true); return; }
        if (GardenIntro.begin(p)) return;      // cinematic client: GardenIntro queues the transfer once the screen is black
        beginTransfer(p);
    }

    /** Queues the (validated) player for the teleport; the Garden is built first if needed. Called directly (no cinematic) or by GardenIntro (screen black). */
    static void beginTransfer(ServerPlayer p) {
        if (dir == null || !p.isAlive() || !p.level().dimension().equals(Level.OVERWORLD) || !authorised(p)) return;
        waiting.add(p.getUUID());
        if (!built) { building = true; if (!GardenIntro.isActive(p.getUUID())) p.displayClientMessage(Component.literal("El Jardin despierta..."), true); }
    }

    /** Forget a queued player (cinematic cancelled, disconnect...). */
    static void cancelTransfer(UUID id) { waiting.remove(id); }

    /** No new entry for this player for a while (after a cancelled cinematic, so the niche does not retrigger it). */
    static void blockEnterFor(ServerPlayer p, int ticks) {
        MinecraftServer s = p.level().getServer();
        if (s != null) noEnterUntil.put(p.getUUID(), (long) s.getTickCount() + ticks);
    }

    private static void arrive(MinecraftServer s, ServerPlayer p, ServerLevel gl) {
        boolean intro = GardenIntro.isActive(p.getUUID());
        double x = GardenPlan.ARRIVAL[0], y = GardenPlan.SURFACE_Y + GardenPlan.ARRIVAL[1], z = GardenPlan.ARRIVAL[2];
        float yaw = intro ? GardenIntro.arrivalYaw() : GardenPlan.ARRIVAL_YAW, pitch = intro ? GardenIntro.arrivalPitch() : 5.0F;
        gl.getChunk(BlockPos.containing(x, y, z).getX() >> 4, BlockPos.containing(x, y, z).getZ() >> 4);   // destination chunk loaded BEFORE the teleport
        if (intro) com.mzcheckpoint.echidna.TeaCeremony.ensurePresent(gl);                                  // she is already in her chair when the eyes open
        p.teleportTo(gl, x, y, z, Set.<Relative>of(), yaw, pitch, true);
        p.fallDistance = 0;
        Properties pr = loadPlayer(p.getUUID());
        int visits = Integer.parseInt(pr.getProperty("visits", "0")) + 1;
        int stage = Integer.parseInt(pr.getProperty("stage", "0"));
        pr.setProperty("visits", Integer.toString(visits));
        savePlayer(p.getUUID(), pr);
        if (!intro) gl.playSound(null, BlockPos.containing(x, y, z), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.8F, 1.2F);
        if (intro) GardenIntro.onArrived(p, yaw, pitch, () -> EchidnaPrep.onArrive.accept(p, visits, stage));   // greeting starts when the player is standing
        else EchidnaPrep.onArrive.accept(p, visits, stage);
    }

    /** Facing of the player back in the Sanctuary. */
    static final float RETURN_YAW = 180.0F;

    /** Leave the Garden: with the mod on the client the exit cinematic plays first, otherwise it is immediate. */
    public static void leave(ServerPlayer p) {
        com.mzcheckpoint.echidna.TeaCeremony.release(p);   // stand up / forget the tea ceremony first
        MinecraftServer s = p.level().getServer();
        if (s == null || StructureService.gardenGatePos() == null) { p.displayClientMessage(Component.literal("El Santuario aun no esta listo."), true); return; }
        if (!GardenIntro.beginExit(p)) completeLeave(p);
    }

    /** The teleport home. False = the Sanctuary is not available. */
    static boolean completeLeave(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        BlockPos g = StructureService.gardenGatePos();
        ServerLevel ow = s == null ? null : s.overworld();
        if (ow == null || g == null) { p.displayClientMessage(Component.literal("El Santuario aun no esta listo."), true); return false; }
        if (!ow.hasChunkAt(g)) ow.getChunk(g.getX() >> 4, g.getZ() >> 4);
        p.teleportTo(ow, g.getX() + 0.5, g.getY(), g.getZ() + 2.5, Set.<Relative>of(), RETURN_YAW, 0.0F, true);   // 2 blocks in front of the niche, looking at it
        p.fallDistance = 0;
        noEnterUntil.put(p.getUUID(), (long) s.getTickCount() + LEAVE_COOLDOWN);
        com.mzcheckpoint.structure.GardenGateService.onReturned(p);   // no re-entry until the player steps out; the runes die one by one
        com.mzcheckpoint.map.TombDoor.grant(p);   // Re:Zero map: the tomb door opens for this player (no-op in other worlds)
        p.displayClientMessage(Component.literal("Despiertas en el Santuario."), true);
        return true;
    }

    /** Persistent stage of a player (EchidnaPrep: 0 never met, 1 met, 2 tea shared). Safe to call any time; 0 if the world is not loaded. */
    public static int stageOf(UUID id) {
        if (dir == null) return 0;
        try { return Integer.parseInt(loadPlayer(id).getProperty("stage", "0")); } catch (NumberFormatException e) { return 0; }
    }

    public static void setStage(UUID id, int stage) {
        if (dir == null) return;
        Properties pr = loadPlayer(id);
        pr.setProperty("stage", Integer.toString(stage));
        savePlayer(id, pr);
    }

    // ------------------------------------------------------------------ build + ambience
    private static void tick(MinecraftServer s) {
        if (dir == null) return;
        ServerLevel gl = s.getLevel(DIM);
        if (gl == null) return;
        long now = s.getTickCount();
        if (building && !built) {
            BlockJournal.unrecorded(() -> buildStep(gl));
            if (cursor >= TOTAL) { built = true; building = false; writeBuilt(); }
        }
        if (built && !waiting.isEmpty()) {
            for (UUID id : waiting) { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p != null && p.isAlive()) arrive(s, p, gl); }
            waiting.clear();
        } else if (building && now % 40 == 0) {
            waiting.removeIf(id -> s.getPlayerList().getPlayer(id) == null);
            for (UUID id : waiting) { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p != null) p.displayClientMessage(Component.literal("El Jardin despierta... " + (cursor * 100 / TOTAL) + "%"), true); }
        }
        if (now % 10 != 0) return;
        for (ServerPlayer p : gl.players()) {
            if (p.getY() < GardenPlan.SURFACE_Y - 40) {                                  // fell off the hill: back to the table, no harm
                p.teleportTo(gl, GardenPlan.ARRIVAL[0], GardenPlan.SURFACE_Y + 1, GardenPlan.ARRIVAL[2], Set.<Relative>of(), GardenPlan.ARRIVAL_YAW, 5.0F, true);
                p.fallDistance = 0;
                p.displayClientMessage(Component.literal("El Jardin te devuelve a la mesa."), true);
            }
            if (now % 20 == 0) {                                                         // petals drifting, light over the table, a faint chime now and then
                gl.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 3.0, p.getZ(), 3, 6.0, 2.0, 6.0, 0.02);
                gl.sendParticles(ParticleTypes.END_ROD, 0.5, GardenPlan.SURFACE_Y + 3.2, 0.5, 1, 1.5, 0.6, 1.5, 0.003);
                if (gl.getRandom().nextInt(7) == 0)
                    gl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.12F, 1.6F);
            }
        }
    }

    private static void buildStep(ServerLevel gl) {
        int n = 0;
        while (cursor < TOTAL && n < COLUMNS_PER_TICK) {
            int dx = cursor % W - GardenPlan.A, dz = cursor / W - GardenPlan.A;
            cursor++;
            int surf = GardenPlan.surface(dx, dz);
            if (surf == Integer.MIN_VALUE) continue;
            n++;
            int top = Math.abs(dx) <= 4 && Math.abs(dz) <= 4 ? GardenPlan.SCENE_TOP : surf;
            for (int dy = GardenPlan.bottom(dx, dz); dy <= top; dy++) {
                BlockState st = stateOf(GardenPlan.kindAt(dx, dy, dz));
                if (st != null) gl.setBlock(new BlockPos(dx, GardenPlan.SURFACE_Y + dy, dz), st, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static BlockState stateOf(GardenPlan.Kind k) {
        return switch (k) {
            case GRASS -> GardenBlocks.GRASS.defaultBlockState();
            case SOIL -> GardenBlocks.SOIL.defaultBlockState();
            case TABLE -> GardenBlocks.TABLE.defaultBlockState();
            case TEA_SET -> GardenBlocks.TEA_SET.defaultBlockState();
            case POLE -> GardenBlocks.POLE.defaultBlockState();
            case LACE -> GardenBlocks.LACE.defaultBlockState();
            case TIP -> GardenBlocks.TIP.defaultBlockState();
            case CHAIR_EAST -> GardenBlocks.CHAIR.defaultBlockState().setValue(GardenBlocks.ChairBlock.FACING, Direction.EAST);
            case CHAIR_WEST -> GardenBlocks.CHAIR.defaultBlockState().setValue(GardenBlocks.ChairBlock.FACING, Direction.WEST);
            default -> null;
        };
    }

    // ------------------------------------------------------------------ persistence
    private static boolean readBuilt() {
        try { Path f = dir.resolve("built.txt"); return Files.exists(f) && Files.readString(f).trim().equals(Integer.toString(GardenPlan.VERSION)); }
        catch (IOException e) { return false; }
    }

    private static void writeBuilt() { atomic(dir.resolve("built.txt"), Integer.toString(GardenPlan.VERSION)); }

    private static Properties loadPlayer(UUID id) {
        Properties p = new Properties();
        Path f = dir.resolve(id + ".txt");
        if (Files.exists(f)) try (Reader r = Files.newBufferedReader(f)) { p.load(r); } catch (IOException ignored) { }
        return p;
    }

    private static void savePlayer(UUID id, Properties p) {
        try {
            Files.createDirectories(dir);
            Path tmp = dir.resolve(id + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp)) { p.store(w, "mzcheckpoint garden"); }
            Files.move(tmp, dir.resolve(id + ".txt"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { System.out.println("[mzcheckpoint] Jardin: no se pudo guardar " + e); }
    }

    private static void atomic(Path f, String text) {
        try { Files.createDirectories(f.getParent()); Path t = f.resolveSibling(f.getFileName() + ".tmp"); Files.writeString(t, text); Files.move(t, f, StandardCopyOption.REPLACE_EXISTING); }
        catch (IOException e) { System.out.println("[mzcheckpoint] Jardin: no se pudo guardar " + e); }
    }

    // ------------------------------------------------------------------ command
    private static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("zerogarden")
            .then(Commands.literal("leave").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                if (!p.level().dimension().equals(DIM)) { ctx.getSource().sendFailure(Component.literal("No estas en el Jardin.")); return 0; }
                leave(p);
                return 1;
            }))
            .then(Commands.literal("info").executes(ctx -> {
                String m = "Jardin: construido=" + built + ", construyendo=" + building + " (" + (cursor * 100 / TOTAL) + "%), dimension cargada=" + (ctx.getSource().getServer().getLevel(DIM) != null);
                ctx.getSource().sendSuccess(() -> Component.literal(m), false);
                return 1;
            })));
    }
}
