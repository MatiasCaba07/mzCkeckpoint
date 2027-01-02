package com.mzcheckpoint.lifaus;

import com.mzcheckpoint.worldgen.atlas.LugunicaBiomes;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.barrier.BarrierService;
import com.mzcheckpoint.barrier.SiteRules;
import com.mzcheckpoint.cult.CultService;
import com.mzcheckpoint.ecosystem.EcoProtection;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.structure.Structure;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.arguments.EntityArgument;
import java.util.HashSet;
import java.util.Collection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Exclusive biome of the Leviathan encounter (server). The old Great Tree / meadow / arena generation was REMOVED (see BIOMA_Y_RENDIMIENTO.md).
 *
 * - WHERE: one site per world ({@link LifausSite}, any dry ~400 x 400 area, NOT tied to Plains), saved in {@code <world>/mzcheckpoint/lifaus/lifaus.zlf}
 *   (+ .bak). The centre survives restarts. Search: bounded (3 ms every 10 ticks; 8 ms per tick only while a /zerocheckpoint biome tp waits).
 * - HOW: each chunk of the square + 32-block skirt is levelled ({@link LifausTerrain}) and painted with mzcheckpoint:bruma_de_la_corona ONCE (progress saved),
 *   only when loaded and a player is within {@value #BUILD_RANGE} blocks. A pending list shrinks to empty and then costs nothing per tick.
 * - Return by Death: every block goes through {@link BlockJournal#unrecorded}.
 * - MIST ({@link LifausFog}): render fog, per player, only for participants; {@link #endEncounter()} switches it off for everybody.
 * Admin commands: /zerocheckpoint biome info | tp | fog start|stop|list|density.
 * UNVERIFIED APIs (no Minecraft jars here): ServerLevel#getChunk(int,int,ChunkStatus,boolean), Level#getBiome(BlockPos)#is(ResourceKey), ChunkAccess#fillBiomesFromNoise,
 * ChunkMap#resendBiomesForChunks, ServerPlayer#teleportTo(ServerLevel,x,y,z,Set<Relative>,yaw,pitch,boolean), ServerPlayer#sendSystemMessage.
 */
public final class LifausService implements ModInitializer {
    public static final String OVERWORLD = "minecraft:overworld";
    private static final int WORK_TICKS = 4, FOG_TICKS = 10, FLUSH_TICKS = 20 * 60, BUILD_RANGE = 256;
    /** Time budget for building per server tick (all players together). */
    private static final long BUDGET_NANOS = 8_000_000L;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static LifausData data;
    private static MinecraftServer server;
    private static Path file, bak, flag;
    private static GreatTreeModel model;
    private static List<int[]> treeUnits = List.of(), meadowChunks = List.of(), arenaChunks = List.of();
    private static List<int[]> shapePending = new ArrayList<>();
    private static int shapeTotal;
    private static long biomeRetryAt;
    /** Encounter fog multiplier for the participants (0..1; default {@link LifausFog#ENCOUNTER_DENSITY}). */
    private static volatile double eventFog = LifausFog.ENCOUNTER_DENSITY;
    private static final Set<UUID> PARTICIPANTS = new HashSet<>();
    /** True once the White Whale was defeated: no encounter fog, no participants, ever again (until /zerowhale reset). Persistence = whale_finale.txt (step DONE), re-applied at server start. */
    private static volatile boolean encounterOver;
    public static boolean encounterOver() { return encounterOver; }
    public static void setEncounterOver(boolean b) { encounterOver = b; if (b) { clearParticipants(); eventFog = 0; } else eventFog = LifausFog.ENCOUNTER_DENSITY; }
    /** Sends fog 0 to one player (or everybody when null) and forgets what was sent, so a stale client value can never survive. */
    public static void resetFogNow(ServerPlayer only) {
        if (server == null) return;
        for (ServerPlayer q : server.getPlayerList().getPlayers()) {
            if (only != null && q != only) continue;
            FOG_SENT.put(q.getUUID(), new int[] {0, 0});
            if (ServerPlayNetworking.canSend(q, LifausFogPayload.TYPE)) ServerPlayNetworking.send(q, new LifausFogPayload(0));
        }
    }
    /** Participants only get fog while within this distance of the tree (inside the 400 x 400 area); the fog is removed when they leave. */
    public static final int ENCOUNTER_RADIUS = 300;
    private static final int FOG_KEEPALIVE = 100;
    private static final long SEARCH_NANOS = 3_000_000L, SEARCH_NANOS_BOOST = 8_000_000L;
    private static boolean searchExhausted, biomeWarned, structWarned;
    private static final TagKey<Structure> VILLAGES = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("minecraft", "village"));
    private static final Map<UUID, int[]> FOG_SENT = new HashMap<>();   // {percent, server tick}

    // ------------------------------------------------------------------ public API for the next stages

    public static LifausData data() { return data; }
    public static boolean isReady() { return data != null && data.isValidated(); }
    /** Centre of the biome (null until the site is validated). */
    public static BlockPos centre() { return data == null || !data.isValidated() || !data.hasBaseY() ? null : new BlockPos(data.cx, data.baseY(), data.cz); }
    /** Density (0..1) the participants see; participants only (non participants never get fog). */
    public static void setEventFog(double density) { eventFog = Math.max(0, Math.min(1, density)); }
    /** Stage 3+: a player enters the encounter (fog on). Returns false if the site is not ready. */
    public static boolean addParticipant(ServerPlayer p) { synchronized (PARTICIPANTS) { return !encounterOver && isReady() && PARTICIPANTS.add(p.getUUID()); } }
    public static void removeParticipant(UUID id) { synchronized (PARTICIPANTS) { PARTICIPANTS.remove(id); } }
    /** Ends the encounter fog for everybody (the next fog pass sends 0 to each client). */
    public static void clearParticipants() { synchronized (PARTICIPANTS) { PARTICIPANTS.clear(); } }
    public static boolean isParticipant(UUID id) { synchronized (PARTICIPANTS) { return PARTICIPANTS.contains(id); } }
    /** End of the encounter (boss dead / unloaded): fog off for everybody and density back to the default. */
    public static void endEncounter() { clearParticipants(); eventFog = encounterOver ? 0 : LifausFog.ENCOUNTER_DENSITY; }

    /** Stage 8: the fall starts. Persisted at once. */
    public static boolean beginFall() { return transition(() -> data.beginFall()); }
    /** Stage 8: the tree is down. Persisted at once, and fallen.flag is written so it can never be rebuilt. */
    public static boolean completeFall() {
        if (data == null || !data.completeFall()) return false;
        writeFlag();      // flag BEFORE the data file: if the server dies between the two, FALLEN still wins at the next start
        saveNow();
        return true;
    }
    /** Stage 8: only from FALLING (never from FALLEN). */
    public static boolean abortFall() { return transition(() -> data.abortFall()); }

    private static boolean transition(java.util.function.BooleanSupplier t) {
        if (data == null) return false;
        boolean r = t.getAsBoolean();
        if (r) saveNow();
        return r;
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(LifausFogPayload.TYPE, LifausFogPayload.CODEC);
        EcoProtection.register((dim, x, z, margin) -> {
            LifausData d = data;
            return d != null && d.isValidated() && dim.equals(OVERWORLD) && Math.hypot(x - d.cx, z - d.cz) <= LifausTerrain.HALF + 16 + margin;
        });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; safe(() -> load(s)); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> safe(LifausService::saveNow));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { data = null; server = null; file = bak = flag = null; FOG_SENT.clear(); clearParticipants(); TP_JOBS.clear(); shapePending = new ArrayList<>(); shapeTotal = 0; biomeRetryAt = 0; eventFog = LifausFog.ENCOUNTER_DENSITY; searchExhausted = false; });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> { FOG_SENT.remove(handler.getPlayer().getUUID()); removeParticipant(handler.getPlayer().getUUID()); TP_JOBS.remove(handler.getPlayer().getUUID()); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { log("error: " + t); clearParticipants(); TP_JOBS.clear(); } });   // on error the fog is switched off for everybody
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerocheckpoint").requires(LifausService::admin)
                .then(Commands.literal("biome")
                    .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
                    .then(Commands.literal("tp").executes(ctx -> tp(ctx.getSource())))
                    .then(Commands.literal("fog")
                        .then(Commands.literal("start").then(Commands.argument("players", EntityArgument.players()).executes(ctx -> {
                            int n = 0;
                            if (!isReady()) { ctx.getSource().sendFailure(Component.literal("El sitio aun no esta validado.")); return 0; }
                            for (ServerPlayer p : EntityArgument.getPlayers(ctx, "players")) if (addParticipant(p)) n++;
                            int k = n;
                            ctx.getSource().sendSuccess(() -> Component.literal("Niebla de encuentro activada para " + k + " jugador(es). Solo se ve a menos de " + ENCOUNTER_RADIUS + " bloques del centro, en el Overworld."), true);
                            return n;
                        })))
                        .then(Commands.literal("stop")
                            .executes(ctx -> { endEncounter(); ctx.getSource().sendSuccess(() -> Component.literal("Niebla de encuentro desactivada para todos."), true); return 1; })
                            .then(Commands.argument("players", EntityArgument.players()).executes(ctx -> {
                                Collection<ServerPlayer> ps = EntityArgument.getPlayers(ctx, "players");
                                for (ServerPlayer p : ps) removeParticipant(p.getUUID());
                                ctx.getSource().sendSuccess(() -> Component.literal("Niebla de encuentro desactivada para " + ps.size() + " jugador(es)."), true);
                                return ps.size();
                            })))
                        .then(Commands.literal("list").executes(ctx -> {
                            int n; synchronized (PARTICIPANTS) { n = PARTICIPANTS.size(); }
                            ctx.getSource().sendSuccess(() -> Component.literal("Participantes del encuentro: " + n + " | densidad " + Math.round(eventFog * 100) + "%"), false);
                            return n;
                        }))
                        .then(Commands.literal("density").then(Commands.argument("percent", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                            int pc = IntegerArgumentType.getInteger(ctx, "percent");
                            setEventFog(pc / 100.0);
                            ctx.getSource().sendSuccess(() -> Component.literal("Densidad de la niebla de encuentro: " + pc + "% (solo participantes)."), false);
                            return 1;
                        })))))));
    }

    private static boolean admin(CommandSourceStack s) { return Commands.hasPermission(Commands.LEVEL_ADMINS).test(s); }

    private static void load(MinecraftServer srv) {
        Path dir = srv.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("lifaus");
        file = dir.resolve("lifaus.zlf"); bak = dir.resolve("lifaus.zlf.bak"); flag = dir.resolve("fallen.flag");
        ServerLevel ow = srv.overworld();
        long seed = ow.getSeed();
        LifausData d = readFile(file, "lifaus.zlf");
        if (d == null) { d = readFile(bak, "lifaus.zlf.bak"); if (d != null) log("se uso la copia lifaus.zlf.bak"); }
        if (d == null) {
            int[] c = LifausSite.candidate(seed, 0);
            d = new LifausData(c[0], c[1]);
            log("ubicacion calculada desde la semilla: " + c[0] + "," + c[1]);
        }
        if (Files.isRegularFile(flag) && !d.isFallen()) { d.forceFallen(); log("fallen.flag presente: el Gran Arbol ya fue derribado, no se reconstruye"); }
        if (com.mzcheckpoint.map.RezeroMap.active() && com.mzcheckpoint.map.MapFrame.treeOn() && !d.isFallen()
            && !(d.isValidated() && d.cx == com.mzcheckpoint.map.MapTree.AXIS_X && d.cz == com.mzcheckpoint.map.MapTree.AXIS_Z)) {
            d = new LifausData(com.mzcheckpoint.map.MapTree.AXIS_X, com.mzcheckpoint.map.MapTree.AXIS_Z);   // Re:Zero map: the Great Tree is the real one, no site search
            d.markValidated(0, 0, com.mzcheckpoint.map.MapTree.BASE_Y, 0);
            log("mundo del mapa: el Gran Arbol es el del mapa (" + d.cx + "," + d.cz + ", base Y" + d.baseY() + ")");
        }
        if (d.needsRevalidation()) {
            log("el sitio guardado (" + d.cx + "," + d.cz + ") se eligio con reglas anteriores (sin Plains 400x400) y NO se construyo nada: se busca uno nuevo con las reglas v" + LifausSite.RULES);
            d = new LifausData(d.cx, d.cz);
        } else if (d.legacyKept()) log("AVISO: el sitio guardado (" + d.cx + "," + d.cz + ") se eligio con reglas anteriores pero ya tiene construccion o estado FALLEN: se conserva donde esta (nunca se mueve un arbol construido)");
        int[] tree = atlasTree(srv);
        if (tree != null && !d.isFallen() && !(d.isValidated() && d.hasBaseY())) {
            d = new LifausData(tree[0], tree[2]);   // mundo de atlas: el Gran Arbol es la estructura ya colocada, no se busca sitio
            d.markValidated(0, 0, tree[1] + 1, 0);
            log("mundo de atlas: el Gran Arbol esta en " + d.cx + "," + d.cz);
        }
        // an unvalidated site is searched progressively from tick() (a few ms per tick); nothing is built until it is validated
        if (d.state() == LifausData.State.FALLING && !com.mzcheckpoint.map.RezeroMap.active()) {   // map worlds resume the fall (MapTreeFall)
            log("el servidor se detuvo con el arbol cayendo: se cancela la caida (el arbol sigue entero)");
            d.abortFall();
        }
        data = d;
        buildPending();
        saveNow();
    }

    /** Eje del Gran Arbol que fija el atlas, o null en otros mundos (y en atlas sin ese punto, que conservan su busqueda). */
    private static int[] atlasTree(MinecraftServer srv) {
        var atlas = com.mzcheckpoint.worldgen.NaturalWorldgen.atlas(srv);
        return atlas == null ? null : atlas.point("great_tree.tronco");
    }

    /** El sitio es el arbol de la estructura: no se construye encima el arbol, la pradera ni la arena generados. */
    private static boolean structureTree(MinecraftServer srv, LifausData d) {
        int[] tree = atlasTree(srv);
        return tree != null && d.cx == tree[0] && d.cz == tree[2];
    }

    private static LifausData readFile(Path p, String what) {
        try { if (Files.isRegularFile(p)) return LifausData.read(new String(Files.readAllBytes(p), StandardCharsets.UTF_8)); }
        catch (Exception e) { log(what + " ilegible: " + e); }
        return null;
    }

    /** Terrain + biome as the world generator makes them (no chunk is loaded), with a village check on the survivors. */
    private static LifausSite.Land land(ServerLevel ow) {
        var gen = ow.getChunkSource().getGenerator();
        var rs = ow.getChunkSource().randomState();
        return new LifausSite.Land() {
            public int surface(int x, int z) { return gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ow, rs); }
            public int floor(int x, int z) { return gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ow, rs); }
            public int seaLevel() { return gen.getSeaLevel(); }
            public boolean plains(int x, int z) {
                var b = gen.getBiomeSource().getNoiseBiome(x >> 2, 16, z >> 2, rs.sampler());
                return LugunicaBiomes.is(b, Biomes.PLAINS) || b.is(Biomes.SUNFLOWER_PLAINS);
            }
            public boolean structureNear(int x, int z, int radius) {
                try {
                    BlockPos v = ow.findNearestMapStructure(VILLAGES, new BlockPos(x, 64, z), radius / 16 + 2, false);
                    return v != null && Math.hypot(v.getX() - x, v.getZ() - z) <= radius;
                } catch (Throwable e) { if (!structWarned) { structWarned = true; log("no se pudo consultar las aldeas: " + e + " (se confia en la revision de terreno al construir)"); } return false; }
            }
        };
    }

    /**
     * Examines candidates from {@code start} within a time budget. When one FITS (Plains 400 x 400, see {@link LifausSite}) it returns validated data;
     * otherwise it returns UNVALIDATED data whose skip says where the search continues (nothing is built, nothing is forced). Never builds on an unfit site.
     */
    private static LifausData validate(ServerLevel ow, long seed, LifausData old, int start, long nanos) {
        try {
            LifausSite.Search r = LifausSite.search(seed, land(ow), avoid(ow), start, 64, System.nanoTime() + nanos);
            if (r.found() == null) {
                LifausData d = old;
                if (d == null || d.isValidated()) { int[] c = LifausSite.candidate(seed, r.next()); d = new LifausData(c[0], c[1]); }
                d.setSkip(r.next());
                if (r.next() / 500 != start / 500) log("buscando area 400x400: " + r.next() + " candidatos descartados; ultimo: " + r.lastReason());
                if (r.next() >= LifausSite.MAX_CANDIDATES && !searchExhausted) { searchExhausted = true; log("AVISO: se agotaron los " + LifausSite.MAX_CANDIDATES + " candidatos sin hallar un area apta; no se construira el arbol en este mundo"); }
                return d;
            }
            LifausSite.Choice c = r.found();
            LifausData d = (old != null && old.cx == c.cx() && old.cz == c.cz()) ? old : new LifausData(c.cx(), c.cz());
            d.markValidated(c.attempt(), c.penalty(), c.baseY(), c.fallQuarter());
            d.setSkip(c.attempt());
            log("ubicacion validada en el intento " + c.attempt() + ": " + c.cx() + "," + c.cz() + ", suelo y=" + c.baseY() + ", " + c.reason());
            return d;
        } catch (Throwable e) {
            log("no se pudo validar el terreno; no se construira nada hasta el proximo intento: " + e);
            return old;
        }
    }

    private static void adopt(LifausData nd) {
        data = nd;
        buildPending();
        saveNow();
    }

    /** One bounded step of the progressive search (called from tick() while the site is unvalidated). */
    private static void searchStep(MinecraftServer srv, long now, long nanos) {
        if (searchExhausted || data == null || data.isFallen()) return;
        ServerLevel ow = srv.overworld();
        LifausData nd = validate(ow, ow.getSeed(), data, data.skip(), nanos);
        if (nd == null) return;
        if (nd.isValidated()) adopt(nd);
        else { data = nd; if (now % 200 == 0 && nd.isDirty()) saveNow(); }
    }

    /** Zones the biome must stay away from: the real Sanctuary (barrier + forest + meadow reach), protected villages (crystals) and cult sites. */
    private static LifausSite.Avoid avoid(ServerLevel ow) {
        var sl = BarrierService.location();
        return (x, z) -> (sl != null && Math.hypot(x - sl.cx, z - sl.cz) <= 330)
            || EcoProtection.isProtected(OVERWORLD, x, z, 0)
            || CultService.nearSite(ow, new BlockPos(x, 64, z), 96);
    }

    /** Chunks of the biome square + skirt still without terrain or biome (nearest to the centre first). Rebuilt on load/adopt; empty = nothing left to do, tick() skips it. */
    private static void buildPending() {
        List<int[]> sh = new ArrayList<>();
        int total = 0;
        LifausData d = data;
        if (d != null && d.levels()) {
            int cx = d.cx, cz = d.cz, sr = (LifausTerrain.HALF + LifausTerrain.SKIRT) / 16 + 1;
            for (int chx = Math.floorDiv(cx, 16) - sr; chx <= Math.floorDiv(cx, 16) + sr; chx++)
                for (int chz = Math.floorDiv(cz, 16) - sr; chz <= Math.floorDiv(cz, 16) + sr; chz++)
                    if (LifausTerrain.chunkInRegion(chx, chz, cx, cz)) { total++; if (!d.hasTerrain(chx, chz) || !d.hasBiome(chx, chz)) sh.add(new int[] {chx, chz}); }
            sh.sort(Comparator.comparingDouble(u -> Math.hypot(u[0] * 16 + 8 - cx, u[1] * 16 + 8 - cz)));
        }
        shapePending = sh; shapeTotal = total;
        buildLists();
    }

    // ------------------------------------------------------------------ persistence

    private static void saveNow() {
        if (data == null || file == null) return;
        try {
            Files.createDirectories(file.getParent());
            if (Files.isRegularFile(file)) Files.copy(file, bak, StandardCopyOption.REPLACE_EXISTING);   // last good copy
            Path tmp = file.resolveSibling("lifaus.zlf.tmp");
            Files.write(tmp, data.write().getBytes(StandardCharsets.UTF_8));
            try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
            data.markClean();
        } catch (Exception e) { log("no se pudo guardar lifaus.zlf: " + e); }
    }

    /** Admin reset (/zerowhale reset): the tree is rebuilt by MapTreeFall.restore, so the "never rebuild" flag is removed and the state goes back to INTACT. */
    public static boolean resetTree() {
        if (data == null) return false;
        try { if (flag != null) Files.deleteIfExists(flag); } catch (Exception e) { log("no se pudo borrar fallen.flag: " + e); return false; }
        data.restoreIntact(); saveNow(); return true;
    }

    private static void writeFlag() {
        if (flag == null) return;
        try { Files.createDirectories(flag.getParent()); Files.write(flag, "fallen\n".getBytes(StandardCharsets.UTF_8)); }
        catch (Exception e) { log("no se pudo escribir fallen.flag: " + e); }
    }

    private static void tick(MinecraftServer srv) {
        LifausData d = data;
        if (d == null) return;
        long now = srv.getTickCount();
        boolean job = !TP_JOBS.isEmpty();
        if (!d.isValidated()) {
            // bounded search: 3 ms every 10 ticks; only while a /zerocheckpoint biome tp is waiting it runs every tick (8 ms)
            if (job) searchStep(srv, now, SEARCH_NANOS_BOOST); else if (now % 10 == 0) searchStep(srv, now, SEARCH_NANOS);
            if (job) runTpJobs(srv, now);
            return;
        }
        ServerLevel ow = srv.overworld();
        if (job) runTpJobs(srv, now);
        if (!com.mzcheckpoint.map.RezeroMap.active() && !structureTree(srv, d) && now % WORK_TICKS == 0 && (!shapePending.isEmpty() || decorPending(d))) work(srv, ow, d, now);
        if (now % FOG_TICKS == 0)
            for (ServerPlayer p : srv.getPlayerList().getPlayers()) {
                boolean here = p.level() == ow && p.isAlive();
                fog(p, here, here ? Math.hypot(p.getX() - d.cx, p.getZ() - d.cz) : 1e9, now);
            }
        if (now % FLUSH_TICKS == 0 && d.isDirty()) saveNow();
    }

    private static boolean decorPending(LifausData d) { return d.treeDone() < treeUnits.size() || d.meadowDone() < meadowChunks.size() || d.arenaDone() < arenaChunks.size(); }

    private static boolean nearPlayer(List<ServerPlayer> players, ServerLevel ow, int[] c) {
        double x = c[0] * 16 + 8, z = c[1] * 16 + 8;
        for (ServerPlayer p : players) if (p.level() == ow && p.isAlive() && Math.hypot(p.getX() - x, p.getZ() - z) <= BUILD_RANGE) return true;
        return false;
    }

    /** Great Tree units, meadow and arena chunks (nearest first); the model is a pure function of the seed and the fall direction. */
    private static void buildLists() {
        LifausData d = data;
        if (d == null || !d.isValidated() || !d.hasBaseY() || server == null) { treeUnits = List.of(); meadowChunks = List.of(); arenaChunks = List.of(); return; }
        model = new GreatTreeModel(server.overworld().getSeed(), d.fallQuarter());
        GreatTreeModel m = model;
        List<int[]> units = new ArrayList<>(), chunks = new ArrayList<>(), ar = new ArrayList<>();
        int cx = d.cx, cz = d.cz;
        for (int chx = Math.floorDiv(cx - 48, 16); chx <= Math.floorDiv(cx + 48, 16); chx++)
            for (int chz = Math.floorDiv(cz - 48, 16); chz <= Math.floorDiv(cz + 48, 16); chz++)
                for (int b = 0; b < GreatTreeModel.BANDS; b++)
                    if (m.unitNeeded(chx * 16 - cx, chx * 16 + 15 - cx, chz * 16 - cz, chz * 16 + 15 - cz, b)) units.add(new int[] {chx, chz, b});
        int cr = (LifausMeadow.RADIUS + 12) / 16 + 1;
        for (int chx = Math.floorDiv(cx, 16) - cr; chx <= Math.floorDiv(cx, 16) + cr; chx++)
            for (int chz = Math.floorDiv(cz, 16) - cr; chz <= Math.floorDiv(cz, 16) + cr; chz++)
                if (Math.hypot(chx * 16 + 8 - cx, chz * 16 + 8 - cz) <= LifausMeadow.RADIUS + 12) chunks.add(new int[] {chx, chz});
        int ar2 = (LifausArena.RADIUS + 12) / 16 + 1;
        for (int chx = Math.floorDiv(cx, 16) - ar2; chx <= Math.floorDiv(cx, 16) + ar2; chx++)
            for (int chz = Math.floorDiv(cz, 16) - ar2; chz <= Math.floorDiv(cz, 16) + ar2; chz++)
                if (Math.hypot(chx * 16 + 8 - cx, chz * 16 + 8 - cz) <= LifausArena.RADIUS + 12) ar.add(new int[] {chx, chz});
        Comparator<int[]> byDist = Comparator.comparingDouble(u -> Math.hypot(u[0] * 16 + 8 - cx, u[1] * 16 + 8 - cz));
        units.sort(byDist.thenComparingInt(u -> u[2])); chunks.sort(byDist); ar.sort(byDist);
        treeUnits = units; meadowChunks = chunks; arenaChunks = ar;
    }

    /** Tree, meadow, arena of chunks already levelled (so the levelling never erases the tree). Returns true while something is still pending. */
    private static void workDecor(ServerLevel ow, LifausData d, long deadline, boolean did, List<ServerPlayer> players) {
        if (d.wantsBuild()) for (int[] u : treeUnits) {
            if (d.hasTree(u[0], u[1], u[2]) || !ready(ow, d, u, players)) continue;
            if (did && System.nanoTime() > deadline) return;
            buildUnit(ow, d, u[0], u[1], u[2]); did = true;
        }
        for (int[] c : meadowChunks) {
            if (d.hasMeadow(c[0], c[1]) || !ready(ow, d, c, players)) continue;
            if (did && System.nanoTime() > deadline) return;
            dressChunk(ow, d, c[0], c[1]); did = true;
        }
        for (int[] c : arenaChunks) {
            if (d.hasArena(c[0], c[1]) || !ready(ow, d, c, players)) continue;
            if (did && System.nanoTime() > deadline) return;
            dressArena(ow, d, c[0], c[1]); did = true;
        }
    }

    private static boolean ready(ServerLevel ow, LifausData d, int[] c, List<ServerPlayer> players) {
        return (!d.levels() || d.hasTerrain(c[0], c[1])) && loaded(ow, c[0], c[1]) && nearPlayer(players, ow, c);
    }

    /** Levels + paints the biome of the loaded pending chunks near a player; at least one job, then until the 8 ms budget. Done chunks leave the list for good. */
    private static void work(MinecraftServer srv, ServerLevel ow, LifausData d, long now) {
        long deadline = System.nanoTime() + BUDGET_NANOS;
        boolean did = false;
        List<ServerPlayer> players = srv.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        for (Iterator<int[]> it = shapePending.iterator(); it.hasNext(); ) {
            int[] c = it.next();
            if (d.hasTerrain(c[0], c[1]) && d.hasBiome(c[0], c[1])) { it.remove(); continue; }
            if (!nearPlayer(players, ow, c) || !loaded(ow, c[0], c[1])) continue;
            if (did && System.nanoTime() > deadline) return;
            if (processChunk(ow, d, c[0], c[1], now)) it.remove();
            did = true;
        }
        workDecor(ow, d, deadline, did, players);
    }

    /** Terrain (once) then biome (once) for one chunk; false = the biome is not applied yet (retried later). */
    private static boolean processChunk(ServerLevel ow, LifausData d, int chx, int chz, long now) {
        if (!d.hasTerrain(chx, chz)) {
            if (com.mzcheckpoint.worldgen.NaturalWorldgen.active(ow.getServer())) d.markTerrain(chx, chz);   // natural generation: never level, biome and the rest stay
            else levelChunk(ow, d, chx, chz);
        }
        if (d.hasBiome(chx, chz)) return true;
        if (now < biomeRetryAt) return false;
        d.markBiome(chx, chz);   // the natural Plains biome is kept: no custom biome is painted any more
        return true;
    }

    // ------------------------------------------------------------------ /zerocheckpoint biome tp: controlled preparation, then teleport

    private static final class TpJob { long start; List<int[]> chunks; int next; }
    private static final Map<UUID, TpJob> TP_JOBS = new HashMap<>();

    private static void failJob(ServerPlayer p, String msg) { TP_JOBS.remove(p.getUUID()); p.sendSystemMessage(Component.literal("[ZeroCheckpoint] " + msg)); }

    /** One bounded step per tick per job: wait for the site, then prepare the 5 x 5 chunks around the centre ONE per tick, check the biome, teleport. */
    private static void runTpJobs(MinecraftServer srv, long now) {
        for (UUID id : new ArrayList<>(TP_JOBS.keySet())) {
            TpJob j = TP_JOBS.get(id);
            ServerPlayer p = srv.getPlayerList().getPlayer(id);
            if (j == null || p == null) { TP_JOBS.remove(id); continue; }
            LifausData d = data;
            if (now - j.start > 20 * 90) { failJob(p, "Tiempo agotado (90 s) preparando el bioma. Reintenta; el progreso se conserva. Mira /zerocheckpoint biome info."); continue; }
            if (d == null) { failJob(p, "El sistema del bioma no esta inicializado."); continue; }
            if (!d.isValidated()) {
                if (searchExhausted) failJob(p, "No se hallo un area apta de ~400x400 en este mundo (candidatos agotados).");
                continue;     // the search runs from tick() every tick while a job waits
            }
            if (!d.levels()) { failJob(p, "El sitio guardado es de reglas antiguas y no tiene bioma; reinicia el servidor para que se vuelva a elegir."); continue; }
            ServerLevel ow = srv.overworld();
            int ccx = Math.floorDiv(d.cx, 16), ccz = Math.floorDiv(d.cz, 16);
            if (j.chunks == null) {
                j.chunks = new ArrayList<>();
                for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) j.chunks.add(new int[] {ccx + a, ccz + b});
                j.chunks.sort(Comparator.comparingInt(u -> Math.abs(u[0] - ccx) + Math.abs(u[1] - ccz)));
            }
            try {
                if (j.next < j.chunks.size()) {
                    int[] c = j.chunks.get(j.next++);
                    ow.getChunk(c[0], c[1], ChunkStatus.FULL, true);     // generates/loads this single chunk
                    if (!processChunk(ow, d, c[0], c[1], now)) { failJob(p, "No se pudo asignar el bioma (falta el datapack del mod?). Mira el log: 'lifaus: ...'."); }
                    continue;
                }
                BlockPos centre = new BlockPos(d.cx, d.baseY(), d.cz);
                int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING, d.cx, d.cz);
                p.teleportTo(ow, d.cx + 0.5, y, d.cz + 0.5, Set.<Relative>of(), p.getYRot(), 0.0F, true);
                TP_JOBS.remove(id);
                p.sendSystemMessage(Component.literal("[ZeroCheckpoint] Teletransportado al centro del bioma (" + d.cx + ", " + y + ", " + d.cz + ")."));
            } catch (Throwable e) { failJob(p, "Fallo la preparacion del bioma: " + e); log("tp: " + e); }
        }
    }

    // ------------------------------------------------------------------ pre-flight: never build over what players made

    /** Natural surface blocks only (anything else on top of the ground is a construction, a village, a path...). */
    private static boolean foreign(BlockState s) {
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        return !(natural(s) || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.REPLACEABLE) || s.is(BlockTags.FLOWERS)
            || s.is(BlockTags.ICE) || s.is(BlockTags.SNOW) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.CACTUS)
            || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.BAMBOO) || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON) || s.is(Blocks.MUD));
    }

    private static boolean loaded(ServerLevel ow, int chx, int chz) { return ow.hasChunkAt(new BlockPos(chx * 16 + 8, 64, chz * 16 + 8)); }

    // ------------------------------------------------------------------ terrain + biome (rules v3)

    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState(), DIRT = Blocks.DIRT.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState();

    /**
     * Levels the chunk to {@link LifausTerrain#target}, once. Per column: the ground is the first natural block under the surface (trees/plants skipped);
     * a column whose top is a fluid or a foreign block (anything a player or a structure made) is left untouched; filling uses dirt with a grass top,
     * cutting removes only blocks without block entities and no fluids; vegetation above the new surface is cleared until the first foreign block.
     */
    private static void levelChunk(ServerLevel ow, LifausData d, int chx, int chz) {
        d.markTerrain(chx, chz);   // marked first: a failure in the middle never repeats
        int baseY = d.baseY();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockJournal.unrecorded(() -> {
            try {
                for (int x = chx * 16; x < chx * 16 + 16; x++)
                    for (int z = chz * 16; z < chz * 16 + 16; z++) {
                        int dx = x - d.cx, dz = z - d.cz;
                        if (!LifausTerrain.inRegion(dx, dz)) continue;
                        int top = ow.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        int y = top - 1; boolean skip = false;
                        while (true) {
                            pos.set(x, y, z);
                            if (ow.isOutsideBuildHeight(pos)) { skip = true; break; }
                            BlockState st = ow.getBlockState(pos);
                            if (!st.getFluidState().isEmpty() || foreign(st)) { skip = true; break; }
                            if (natural(st)) break;
                            y--;
                        }
                        if (skip) continue;
                        int nat = y, t = nat;   // the ground is NOT changed any more: only trees are cleared
                        for (int yy = t + 1; yy <= Math.min(Math.max(top, nat) , t + LifausTerrain.CLEAR_ABOVE); yy++) {
                            pos.set(x, yy, z);
                            if (ow.isOutsideBuildHeight(pos)) break;
                            BlockState st = ow.getBlockState(pos);
                            if (st.isAir()) continue;
                            if (st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES)) { ow.setBlock(pos, AIR, FLAGS); continue; }   // clean Plains: no trunks, no leaves
                            if (!st.getFluidState().isEmpty() || foreign(st) || st.hasBlockEntity()) break;
                            ow.setBlock(pos, AIR, FLAGS);
                        }
                    }
            } catch (RuntimeException e) { log("terreno (" + chx + "," + chz + "): " + e); }
        });
    }

    // ------------------------------------------------------------------ the tree

    /** What the tree may replace (see class doc). Structural parts (bark, plate) may also replace natural ground. */
    private static boolean replaceable(BlockState old, int material) {
        if (old.hasBlockEntity() || !old.getFluidState().isEmpty()) return false;
        if (old.isAir() || old.canBeReplaced() || old.is(BlockTags.LEAVES) || old.is(BlockTags.LOGS)) return true;
        if (LifausBlocks.ALL.containsValue(old.getBlock())) return true;
        boolean structural = material != GreatTreeModel.LEAVES && material != GreatTreeModel.LEAVES_PALE;
        return structural && natural(old);
    }

    private static void buildUnit(ServerLevel ow, LifausData d, int chx, int chz, int band) {
        d.markTree(chx, chz, band);   // marked first: a failure in the middle never repeats (half a unit is better than a doubled one)
        GreatTreeModel m = model;
        int baseY = d.baseY(), y0 = GreatTreeModel.bandMinDy(band), y1 = GreatTreeModel.bandMaxDy(band);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockJournal.unrecorded(() -> {
            try {
                for (int x = chx * 16; x < chx * 16 + 16; x++)
                    for (int z = chz * 16; z < chz * 16 + 16; z++) {
                        int dx = x - d.cx, dz = z - d.cz;
                        for (int dy = y0; dy <= y1; dy++) {
                            int mat = m.blockAt(dx, dy, dz);
                            if (mat == GreatTreeModel.AIR) continue;
                            pos.set(x, baseY + dy, z);
                            if (ow.isOutsideBuildHeight(pos)) continue;
                            BlockState old = ow.getBlockState(pos), ns = LifausBlocks.state(mat);
                            if (ns == null || old == ns || !replaceable(old, mat)) continue;
                            ow.setBlock(pos, ns, FLAGS);
                        }
                    }
            } catch (RuntimeException e) { log("unidad (" + chx + "," + chz + ",b" + band + "): " + e); }
        });
    }

    // ------------------------------------------------------------------ the meadow

    private static boolean freeAbove(BlockState s) { return s.isAir() || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.FERN); }

    private static BlockState plant(int kind) {
        return switch (kind) {
            case LifausMeadow.P_DANDELION -> Blocks.DANDELION.defaultBlockState();
            case LifausMeadow.P_OXEYE -> Blocks.OXEYE_DAISY.defaultBlockState();
            case LifausMeadow.P_BLUET -> Blocks.AZURE_BLUET.defaultBlockState();
            case LifausMeadow.P_WHITE_TULIP -> Blocks.WHITE_TULIP.defaultBlockState();
            case LifausMeadow.P_CORNFLOWER -> Blocks.CORNFLOWER.defaultBlockState();
            case LifausMeadow.P_LILY -> Blocks.LILY_OF_THE_VALLEY.defaultBlockState();
            case LifausMeadow.P_GRASS -> Blocks.SHORT_GRASS.defaultBlockState();
            case LifausMeadow.P_FERN -> Blocks.FERN.defaultBlockState();
            default -> null;
        };
    }

    /** Once per chunk. Only plain natural ground with free air above is touched; nothing built, no tree, no water. */
    private static void dressChunk(ServerLevel ow, LifausData d, int chx, int chz) {
        d.markMeadow(chx, chz);
        long seed = ow.getSeed();
        int[] f = LifausSite.dir(d.fallQuarter());
        BlockJournal.unrecorded(() -> {
            try {
                for (int x = chx * 16; x < chx * 16 + 16; x++)
                    for (int z = chz * 16; z < chz * 16 + 16; z++) {
                        int cell = LifausMeadow.cell(seed, x, z, d.cx, d.cz, f[0], f[1]);
                        if (cell == 0) continue;
                        int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        BlockPos gp = new BlockPos(x, y - 1, z), up = gp.above();
                        BlockState ground = ow.getBlockState(gp), above = ow.getBlockState(up);
                        if (!ground.getFluidState().isEmpty() || !ground.is(BlockTags.DIRT) || !freeAbove(above)) continue;
                        int g = LifausMeadow.ground(cell), p = LifausMeadow.plant(cell);
                        if (g == LifausMeadow.G_PATH) {
                            if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.DIRT)) continue;
                            if (!above.isAir()) ow.setBlock(up, Blocks.AIR.defaultBlockState(), FLAGS);
                            ow.setBlock(gp, Blocks.DIRT_PATH.defaultBlockState(), FLAGS);
                            continue;
                        }
                        if (g == LifausMeadow.G_ROOTED) ow.setBlock(gp, Blocks.ROOTED_DIRT.defaultBlockState(), FLAGS);
                        else if (g == LifausMeadow.G_MOSS) ow.setBlock(gp, Blocks.MOSS_BLOCK.defaultBlockState(), FLAGS);
                        if (p == LifausMeadow.P_BOULDER) {
                            ow.setBlock(up, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), FLAGS);
                            if ((x & 15) < 15 && ow.getBlockState(up.east()).isAir() && ow.getBlockState(gp.east()).is(BlockTags.DIRT))
                                ow.setBlock(up.east(), Blocks.COBBLESTONE.defaultBlockState(), FLAGS);
                        } else if (p != LifausMeadow.P_NONE) {
                            BlockState ps = plant(p);
                            if (ps != null && (above.isAir() || above.canBeReplaced())) ow.setBlock(up, ps, FLAGS);
                        }
                    }
            } catch (RuntimeException e) { log("pradera (" + chx + "," + chz + "): " + e); }
        });
    }

    // ------------------------------------------------------------------ the arena

    private static BlockState arenaBlock(int kind) {
        return switch (kind) {
            case LifausArena.BRICK -> Blocks.STONE_BRICKS.defaultBlockState();
            case LifausArena.MOSSY -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            case LifausArena.CRACKED -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            case LifausArena.CHISELED -> Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
            case LifausArena.SLAB -> Blocks.STONE_BRICK_SLAB.defaultBlockState();
            case LifausArena.WALL -> Blocks.STONE_BRICK_WALL.defaultBlockState();
            case LifausArena.LANTERN -> Blocks.LANTERN.defaultBlockState();
            case LifausArena.RUBBLE -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            default -> null;
        };
    }

    /** Once per chunk: ruins, standing stones and paving. Only on natural ground with free air above; stops a column at the first obstacle. */
    private static void dressArena(ServerLevel ow, LifausData d, int chx, int chz) {
        d.markArena(chx, chz);
        long seed = ow.getSeed();
        int[] f = LifausSite.dir(d.fallQuarter());
        BlockJournal.unrecorded(() -> {
            try {
                for (int x = chx * 16; x < chx * 16 + 16; x++)
                    for (int z = chz * 16; z < chz * 16 + 16; z++) {
                        int[] col = LifausArena.column(seed, x - d.cx, z - d.cz, f[0], f[1]);
                        if (col == null) continue;
                        int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        BlockPos gp = new BlockPos(x, y - 1, z);
                        BlockState ground = ow.getBlockState(gp);
                        if (!ground.getFluidState().isEmpty() || !ground.is(BlockTags.DIRT)) continue;
                        if (col[0] != 0 && (ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT) || ground.is(Blocks.COARSE_DIRT) || ground.is(Blocks.PODZOL))) {
                            BlockState above = ow.getBlockState(gp.above());
                            if (above.isAir() || above.canBeReplaced()) {
                                if (!above.isAir()) ow.setBlock(gp.above(), Blocks.AIR.defaultBlockState(), FLAGS);
                                ow.setBlock(gp, arenaBlock(col[0]), FLAGS);
                            }
                        }
                        for (int dy = 0; dy < LifausArena.HMAX; dy++) {
                            int k = col[1 + dy];
                            if (k == 0) continue;
                            BlockPos p = gp.above(1 + dy);
                            BlockState old = ow.getBlockState(p);
                            if (!(old.isAir() || old.canBeReplaced()) || ow.isOutsideBuildHeight(p)) break;
                            ow.setBlock(p, arenaBlock(k), FLAGS);
                        }
                    }
            } catch (RuntimeException e) { log("arena (" + chx + "," + chz + "): " + e); }
        });
    }


    private static boolean biomeWarn;

    /**
     * Assigns the registered biome {@code mzcheckpoint:bruma_de_la_corona} to the 4x4 cells of the chunk that lie inside the square, over the full
     * height, marks the chunk unsaved and resends its biomes to the players. Returns false when the biome is not registered (data pack missing) so it is retried.
     */
    private static boolean applyBiome(ServerLevel ow, LifausData d, int chx, int chz) {
        try {
            var key = ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("mzcheckpoint", LifausTerrain.BIOME_ID));
            var holder = ow.registryAccess().lookupOrThrow(Registries.BIOME).get(key).orElse(null);
            if (holder == null) { if (!biomeWarn) { biomeWarn = true; log("AVISO: el bioma mzcheckpoint:" + LifausTerrain.BIOME_ID + " no esta registrado (falta el datapack del mod); se reintenta"); } return false; }
            LevelChunk ch = ow.getChunk(chx, chz);
            // same mechanism as /fillbiome: ChunkAccess#fillBiomesFromNoise with a resolver that keeps the old biome outside the square (quart coordinates)
            ch.fillBiomesFromNoise((qx, qy, qz, sampler) -> LifausTerrain.biomeCell(qx, qz, d.cx, d.cz) ? holder : ch.getNoiseBiome(qx, qy, qz), ow.getChunkSource().randomState().sampler());
            ch.markUnsaved();
            ow.getChunkSource().chunkMap.resendBiomesForChunks(List.<ChunkAccess>of(ch));
            return true;
        } catch (Throwable e) {
            if (!biomeWarn) { biomeWarn = true; log("no se pudo asignar el bioma (" + chx + "," + chz + "): " + e); }
            return false;
        }
    }

    // ------------------------------------------------------------------ the tree

    private static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.CLAY);
    }

    // ------------------------------------------------------------------ mist

    /** Per-player encounter fog. Only participants inside the area, in the Overworld, ever get a density above 0. */
    private static void fog(ServerPlayer p, boolean here, double dist, long now) {
        double target = 0;
        double ambient = 0;
        if (here && data != null && data.levels()) ambient = LifausTerrain.ambientFog(Mth.floor(p.getX()) - data.cx, Mth.floor(p.getZ()) - data.cz);   // the biome's own mist, for everybody inside it
        if (encounterOver) target = 0;                                                  // the whale is dead: no special mist for anybody
        else if (here && dist <= ENCOUNTER_RADIUS && isParticipant(p.getUUID())) target = LifausFog.combine(ambient, eventFog);
        else target = ambient;
        int pc = LifausFog.toPercent(target);
        int[] prev = FOG_SENT.get(p.getUUID());
        if (prev == null) { FOG_SENT.put(p.getUUID(), new int[] {0, (int) now}); prev = FOG_SENT.get(p.getUUID()); if (pc == 0) return; }
        boolean send = pc != prev[0] || (pc > 0 && now - prev[1] >= FOG_KEEPALIVE);     // change, or keep-alive so the client never keeps stale fog
        if (!send || !ServerPlayNetworking.canSend(p, LifausFogPayload.TYPE)) return;
        ServerPlayNetworking.send(p, new LifausFogPayload(pc));
        prev[0] = pc; prev[1] = (int) now;
    }

    // ------------------------------------------------------------------ commands

    private static int info(CommandSourceStack src) {
        LifausData d = data;
        if (d == null) { src.sendFailure(Component.literal("El bioma aun no esta inicializado (el servidor acaba de arrancar o fallo la carga).")); return 0; }
        String id = "mzcheckpoint:" + LifausTerrain.BIOME_ID;
        boolean registered = false;
        try { registered = src.getServer().overworld().registryAccess().lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("mzcheckpoint", LifausTerrain.BIOME_ID))).isPresent(); } catch (Throwable e) { }
        String l1 = "Bioma " + id + " (" + (registered ? "registrado" : "NO REGISTRADO: falta el datapack del mod") + ") | region " + (2 * LifausTerrain.HALF) + "x" + (2 * LifausTerrain.HALF);
        String l2 = d.isValidated()
            ? "Centro: " + d.cx + ", " + d.baseY() + ", " + d.cz + " (guardado en el mundo) | reglas v" + d.rules() + ", intento " + d.attempt()
            : "Centro: SIN DEFINIR" + (searchExhausted ? " (candidatos agotados)" : " | buscando area apta (candidato " + d.skip() + "; provisional " + d.cx + ", " + d.cz + ")");
        int done = shapeTotal - shapePending.size();
        String l3 = "Generacion: " + (!d.isValidated() ? "pendiente de sitio" : !d.levels() ? "sitio de reglas antiguas (sin bioma)" : shapePending.isEmpty() && shapeTotal > 0 ? "COMPLETA" : done + "/" + shapeTotal + " chunks preparados (terreno+bioma; avanza cuando un jugador esta a <=" + BUILD_RANGE + " bloques)") + " | niebla de encuentro: " + (PARTICIPANTS.isEmpty() ? "apagada" : PARTICIPANTS.size() + " participante(s)") + " al " + Math.round(eventFog * 100) + "%";
        src.sendSuccess(() -> Component.literal(l1), false);
        src.sendSuccess(() -> Component.literal(l2), false);
        src.sendSuccess(() -> Component.literal(l3), false);
        return 1;
    }

    private static int tp(CommandSourceStack src) {
        if (data == null) { src.sendFailure(Component.literal("El bioma aun no esta inicializado.")); return 0; }
        try {
            ServerPlayer p = src.getPlayerOrException();
            TpJob j = new TpJob(); j.start = src.getServer().getTickCount();
            TP_JOBS.put(p.getUUID(), j);
            src.sendSuccess(() -> Component.literal(data.isValidated() ? "Preparando el centro del bioma (un chunk por tick) y teletransportando..." : "Buscando el centro del bioma (busqueda acotada, hasta 90 s)..."), false);
            return 1;
        } catch (Exception e) { src.sendFailure(Component.literal("Solo un jugador puede usarlo: " + e)); return 0; }
    }

    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }
    private static void log(String s) { System.out.println("[mzcheckpoint] lifaus: " + s); }
}
