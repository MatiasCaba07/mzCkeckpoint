package com.mzcheckpoint.ecosystem;

import com.mzcheckpoint.worldgen.atlas.LugunicaBiomes;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.barrier.BarrierService;
import com.mzcheckpoint.barrier.SanctuaryLocation;
import com.mzcheckpoint.ecosystem.EcoModel.Kind;
import com.mzcheckpoint.ecosystem.EcoModel.Mark;
import com.mzcheckpoint.ecosystem.EcoSites.Site;
import com.mzcheckpoint.forest.ForestModel;
import com.mzcheckpoint.mabeast.BlackWingedRat;
import com.mzcheckpoint.mabeast.MabeastEntities;
import com.mzcheckpoint.mabeast.MabeastGoals;
import com.mzcheckpoint.mabeast.MabeastSounds;
import com.mzcheckpoint.mabeast.Wagpig;
import com.mzcheckpoint.mabeast.Wolgarm;
import com.mzcheckpoint.memory.CycleRecord;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

/**
 * Ecosystem of the Mabeasts (server side): Wolgarm dens, Black-Winged Rat nests, Wagpig grounds, the traces around them and a few rare natural events.
 *
 * - WHERE: {@link EcoModel} (one candidate per 128-block region, from the seed; species from the biome). Each region is handled ONCE and recorded in
 *   {@code <world>/mzcheckpoint/ecosystem/sites.zes}. Nothing is built until the Sanctuary site is validated, so its protected area is known.
 * - HOW: blocks are placed inside {@link BlockJournal#unrecorded} (Return by Death never rewinds nor repeats them), only on free/replaceable space or natural soil;
 *   logs, leaves and stone of the landscape are never removed (up to two log blocks of a trunk may become the mod's clawed_log, which keeps the logs tag).
 * - EVENTS: per player, about once a second, gated by cooldowns/chances/caps ({@link EcoRules}); cooldowns use server ticks, creatures are capped by counting the
 *   live ones, and nothing runs in the first seconds of a cycle. The Witch scent is read with {@link MabeastGoals#scentOf} (existing WitchModel.levelOf); no second scent system.
 * - PROTECTION: {@link EcoProtection}; the Sanctuary zone is registered here, future village-protection gems only need to register another zone.
 * UNVERIFIED APIs (no Minecraft jars here): Level#getBiome(BlockPos).is(TagKey|ResourceKey), BlockState#canSurvive/isFaceSturdy, EntityType#create(Level,EntitySpawnReason),
 * Entity#setPos/setYRot, Mob#getLookControl().setLookAt(Entity), ServerLevel#getEntitiesOfClass, Blocks.DEAD_BUSH/MOSS_CARPET/AIR, ParticleTypes.POOF. Own blocks and textures: see {@link EcoBlocks}.
 * Dens are real caves ({@link DenCave}); old small dens are rebuilt when a player comes near. Debug: {@code /zeroeco} lists the nearest sites; {@code /zeronido lista|tp|expandir}.
 */
public final class EcosystemService implements ModInitializer {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, FLUSH_TICKS = 20 * 60;
    private static final long BUDGET_NANOS = 6_000_000L;

    private volatile MinecraftServer server;
    private EcoSites sites;
    private Path file;
    private long startTick;
    private final Random rnd = new Random();
    private final java.util.Set<Long> skipped = new java.util.HashSet<>();
    private final Map<Long, State> states = new HashMap<>();
    private final Map<UUID, Integer> cycleSeen = new HashMap<>();
    private final Map<UUID, Long> cycleStart = new HashMap<>(), lastEvent = new HashMap<>();

    /** Per-site cooldowns (server ticks, memory only: a restart begins quiet anyway). */
    /** M3: margins so no spawn or event of a site touches a protected zone (crystal perimeters included). */
    static final int PLACE_MARGIN = 2, SITE_EVENT_MARGIN = 12;

    private static final class State { long cueNext, spawnNext, moveNext, warnNext, alertUntil, sniffNext; }

    @Override
    public void onInitialize() {
        EcoProtection.register((dim, x, z, margin) -> com.mzcheckpoint.map.RezeroMap.active() && dim.equals(OVERWORLD) && com.mzcheckpoint.map.MapZones.contains(x, z, margin));   // Re:Zero map: Sanctuary, tree, mansion, capital...
        EcoProtection.register((dim, x, z, margin) -> {
            SanctuaryLocation l = BarrierService.location();
            return l != null && dim.equals(OVERWORLD) && Math.hypot(x - l.cx, z - l.cz) <= ForestModel.RADIUS + 32 + margin;
        });
        // Integration (crystals): an ACTIVE crystal perimeter is a protected zone: no dens/nests/grounds are built and no event runs inside it (ecosystem is overworld-only).
        EcoProtection.register((dim, x, z, margin) -> {
            MinecraftServer srv = server;
            return srv != null && dim.equals(OVERWORLD)
                && com.mzcheckpoint.crystal.CrystalService.intersectsProtected(srv.overworld(), x - margin, z - margin, x + margin, z + margin);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; safe(() -> load(s)); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> safe(this::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { server = null; sites = null; file = null; states.clear(); skipped.clear(); cycleSeen.clear(); cycleStart.clear(); lastEvent.clear(); });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { UUID id = h.getPlayer().getUUID(); cycleSeen.remove(id); cycleStart.remove(id); lastEvent.remove(id); });
        ServerTickEvents.END_SERVER_TICK.register(s -> safe(() -> tick(s)));
        CommandRegistrationCallback.EVENT.register((d, r, e) -> registerNestCommands(d));
        CommandRegistrationCallback.EVENT.register((d, r, e) -> d.register(Commands.literal("zeroeco").executes(ctx -> {
            var src = ctx.getSource();
            if (!(src.getServer().isSingleplayer() || Commands.hasPermission(Commands.LEVEL_ADMINS).test(src))) { src.sendFailure(Component.literal("Solo administradores.")); return 0; }
            ServerPlayer p = src.getPlayerOrException();
            if (sites == null) { src.sendFailure(Component.literal("Ecosistema no cargado.")); return 0; }
            StringBuilder sb = new StringBuilder("Regiones: " + sites.size() + " | sitios: " + sites.siteCount() + " | zonas protegidas: " + EcoProtection.count());
            int n = 0;
            for (Site s : sites.near(p.getX(), p.getZ(), 400)) { if (n++ >= 6) break; sb.append("\n").append(s.kind()).append(" ").append(s.x()).append(" ").append(s.y()).append(" ").append(s.z()); }
            String msg = sb.toString();
            src.sendSuccess(() -> Component.literal(msg), false);
            return 1;
        })));
    }

    private void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("ecosystem").resolve("sites.zes");
        EcoSites s = null;
        try { if (Files.isRegularFile(file)) s = EcoSites.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)); }
        catch (Exception e) { log("sites.zes ilegible: " + e); }
        sites = s == null ? new EcoSites() : s;
        startTick = server.getTickCount();
    }

    private void save() {
        if (sites == null || file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("sites.zes.tmp");
            Files.write(tmp, sites.write().getBytes(StandardCharsets.UTF_8));
            try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
            sites.markClean();
        } catch (Exception e) { log("no se pudo guardar: " + e); }
    }

    // ------------------------------------------------------------------ tick

    private static Boolean legacy;
    /**
     * The legacy ecosystem (dens, nests and grounds built into the world + per-player events) is an invention of the mod, not Re:Zero canon.
     * Since the canon rework it is OFF by default; nothing is deleted. Re-enable with {@code legacyEcosystem=true} in
     * {@code config/mzcheckpoint-ecosystem.properties}. Sites already built in existing worlds stay as they are.
     */
    static boolean legacyEnabled() {
        if (legacy == null) {
            boolean on = false;
            try {
                Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("mzcheckpoint-ecosystem.properties");
                if (Files.exists(f)) for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    String t = l.trim();
                    if (t.startsWith("legacyEcosystem=")) on = t.substring(16).trim().equalsIgnoreCase("true");
                }
            } catch (Exception ignored) { }
            legacy = on;
        }
        return legacy;
    }

    private void tick(MinecraftServer server) {
        if (sites == null) return;
        long now = server.getTickCount();
        if (now % FLUSH_TICKS == 0 && sites.isDirty()) save();
        if (now % EcoRules.CHECK_TICKS != 0) return;
        if (!legacyEnabled()) return;   // M3 (canon rework): the built dens/nests/grounds and their event director are OFF by default
        SanctuaryLocation loc = BarrierService.location();
        if (!com.mzcheckpoint.map.RezeroMap.active() && (loc == null || !loc.isValidated())) return;   // map worlds: the protected zones are fixed (MapZones). Otherwise the protected area is only final once the Sanctuary site is validated
        ServerLevel ow = server.overworld();
        long deadline = System.nanoTime() + BUDGET_NANOS;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level() != ow || !p.isAlive() || p.isSpectator()) continue;
            try { buildAround(ow, p, deadline); } catch (RuntimeException e) { log("construccion: " + e); }
            try { events(ow, p, now); } catch (RuntimeException e) { log("eventos: " + e); }
        }
    }

    // ------------------------------------------------------------------ sites

    private void buildAround(ServerLevel lv, ServerPlayer p, long deadline) {
        int r0 = EcoModel.regionOf(p.blockPosition().getX()), q0 = EcoModel.regionOf(p.blockPosition().getZ());
        boolean any = false, built = false;
        scan:
        for (int dr = -EcoRules.BUILD_REGIONS; dr <= EcoRules.BUILD_REGIONS; dr++)
            for (int dq = -EcoRules.BUILD_REGIONS; dq <= EcoRules.BUILD_REGIONS; dq++) {
                int rx = r0 + dr, rz = q0 + dq;
                EcoModel.Candidate c = EcoModel.candidate(lv.getSeed(), rx, rz);
                if (c == null) continue;                                    // most regions: nothing to do and nothing stored (it is deterministic)
                long rk = EcoSites.key(rx, rz);
                if (EcoRules.UPGRADE_OLD_DENS && sites.handled(rx, rz)) {
                    Site old = sites.get(rx, rz);
                    if (old != null && old.kind() == Kind.WOLGARM_DEN && old.rev() == 0) {
                        if (any && System.nanoTime() > deadline) break scan;
                        if (!areaLoaded(lv, old.x(), old.z(), EcoModel.MAX_EXTENT + 2)) continue;
                        any = true;
                        try { upgradeDen(lv, old, c, false); } catch (RuntimeException e) { log("cueva: " + e); sites.update(old.withRev(DenCave.DECLINED)); }
                        built = true;
                        continue;
                    }
                }
                if (sites.handled(rx, rz) || skipped.contains(rk)) continue;
                if (any && System.nanoTime() > deadline) break scan;
                if (EcoProtection.isProtected(OVERWORLD, c.x(), c.z(), EcoModel.MAX_EXTENT)) { remember(rx, rz); continue; }
                if (!areaLoaded(lv, c.x(), c.z(), EcoModel.MAX_EXTENT + 2)) continue;   // try again later
                any = true;
                Site s = null;
                try { s = plan(lv, c); } catch (RuntimeException e) { log("plan: " + e); }
                if (s == null) { remember(rx, rz); continue; }
                if (!sites.record(rx, rz, s)) { skipped.add(rk); continue; }       // recorded BEFORE building: a failure never repeats; table full -> never built
                final Site site = s; final Ctx ctx = lastCtx; built = true;
                BlockJournal.unrecorded(() -> {
                    for (Mark m : EcoModel.shape(site.kind(), c.variant(), ctx.dir())) {
                        try { apply(lv, ctx, m); } catch (RuntimeException e) { log("marca " + m + ": " + e); }
                    }
                    if (site.kind() == Kind.WOLGARM_DEN) { try { buildCave(lv, site, c.variant()); } catch (RuntimeException e) { log("cueva: " + e); } }
                });
            }
        if (built) save();   // small file; written at once so a crash cannot make a region be handled twice
    }

    /** A region that will never get a site (unfit ground, protected zone): stored so it is not evaluated again; if the table is full, only remembered until restart. */
    private void remember(int rx, int rz) {
        if (!sites.record(rx, rz, null)) { if (skipped.size() > 50_000) skipped.clear(); skipped.add(EcoSites.key(rx, rz)); }
    }

    private static boolean areaLoaded(ServerLevel lv, int x, int z, int r) {
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++)
            if (!lv.hasChunkAt(new BlockPos(cx * 16 + 8, 64, cz * 16 + 8))) return false;
        return true;
    }

    /** What the builder needs: centre column, base height and the block under the nest anchor (informational). */
    private record Ctx(int x, int z, int y, int biome, BlockState leaf, int dir) {}
    private Ctx lastCtx;

    private static int top(ServerLevel lv, int x, int z) { return lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); }
    private static boolean soil(ServerLevel lv, int x, int y, int z) { BlockState s = lv.getBlockState(new BlockPos(x, y, z)); return s.is(BlockTags.DIRT) && s.getFluidState().isEmpty(); }
    private static boolean free(BlockState s) { return s.isAir() || (s.canBeReplaced() && s.getFluidState().isEmpty()); }

    private static int biomeClass(ServerLevel lv, BlockPos p) {
        var b = lv.getBiome(p);
        if (LugunicaBiomes.is(b, Biomes.DARK_FOREST)) return EcoModel.DARK_FOREST;
        if (b.is(BiomeTags.IS_FOREST)) return EcoModel.FOREST;
        if (b.is(BiomeTags.IS_TAIGA)) return EcoModel.TAIGA;
        if (b.is(BiomeTags.IS_MOUNTAIN) || b.is(BiomeTags.IS_HILL)) return EcoModel.MOUNTAIN;
        return EcoModel.OTHER;
    }

    /** True when the footprint shows human work: a villager within 48 blocks, or planks/doors/fences/stairs/slabs/walls/paths/crops/beds/lights at the surface of a sampled grid. */
    private static boolean humanMade(ServerLevel lv, int cx, int cz) {
        if (!lv.getEntities((net.minecraft.world.entity.Entity) null, new AABB(cx - 48, 0, cz - 48, cx + 49, 400, cz + 49), e -> e.getType() == EntityType.VILLAGER).isEmpty()) return true;
        for (int dx = -32; dx <= 32; dx += 8) for (int dz = -32; dz <= 32; dz += 8) {
            int y = lv.getHeight(Heightmap.Types.WORLD_SURFACE, cx + dx, cz + dz);
            for (int h = 1; h <= 3; h++) {
                BlockState b = lv.getBlockState(new BlockPos(cx + dx, y - h, cz + dz));
                if (b.is(BlockTags.PLANKS) || b.is(BlockTags.DOORS) || b.is(BlockTags.FENCES) || b.is(BlockTags.STAIRS) || b.is(BlockTags.SLABS) || b.is(BlockTags.WALLS)
                    || b.is(BlockTags.BEDS) || b.is(BlockTags.CROPS) || b.is(BlockTags.CANDLES) || b.is(Blocks.DIRT_PATH) || b.is(Blocks.FARMLAND) || b.is(Blocks.TORCH) || b.is(Blocks.LANTERN)
                    || b.is(Blocks.COBBLESTONE) || b.is(Blocks.CRAFTING_TABLE) || b.is(Blocks.CHEST) || b.is(Blocks.HAY_BLOCK)) return true;
            }
        }
        return false;
    }

    /** Checks biome and terrain; returns the site (and sets {@link #lastCtx}) or null when the place is unfit. */
    private Site plan(ServerLevel lv, EcoModel.Candidate c) {
        int x = c.x(), z = c.z(), y = top(lv, x, z);
        int bc = biomeClass(lv, new BlockPos(x, y, z));
        if (com.mzcheckpoint.map.RezeroMap.active() && bc != EcoModel.FOREST && bc != EcoModel.DARK_FOREST && bc != EcoModel.TAIGA) return null;   // map: dens and nests only in forests
        Kind kind = EcoModel.pickKind(c.roll(), bc);
        if (kind == null) return null;
        if (humanMade(lv, x, z) || (com.mzcheckpoint.map.RezeroMap.active() && com.mzcheckpoint.map.MapGuard.humanMade(lv, x, z, 40))) return null;      // never build over or next to someone's work (village, farm, house)
        if (kind == Kind.RAT_NEST) return planNest(lv, c, bc);
        if (!soil(lv, x, y - 1, z) || !free(lv.getBlockState(new BlockPos(x, y, z)))) return null;
        if (kind == Kind.WOLGARM_DEN) {
            for (int[] o : new int[][] {{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) if (!soil(lv, x + o[0], top(lv, x + o[0], z + o[1]) - 1, z + o[1])) return null;
            if (!caveTerrain(lv, x, y, z)) return null;
            int dir = chooseDir(lv, x, z, y, c.variant());
            lastCtx = new Ctx(x, z, y, bc, null, dir);
            return new Site(c.rx(), c.rz(), kind, x, y, z, DenCave.revOf(dir));
        }
        int maxDiff = 4, lo = y, hi = y;
        for (int[] o : new int[][] {{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            int h = top(lv, x + o[0], z + o[1]);
            if (!soil(lv, x + o[0], h - 1, z + o[1])) return null;
            lo = Math.min(lo, h); hi = Math.max(hi, h);
        }
        if (hi - lo > maxDiff) return null;
        lastCtx = new Ctx(x, z, y, bc, null, 0);
        return new Site(c.rx(), c.rz(), kind, x, y, z);
    }

    /** Nest on top of a tall tree (canopy) or a cliff edge; the best of 9 nearby spots, otherwise none. */
    private Site planNest(ServerLevel lv, EcoModel.Candidate c, int bc) {
        int bestScore = 3, bx = 0, bz = 0, by = 0; BlockState leaf = null;
        for (int[] o : new int[][] {{0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}, {3, 3}, {-3, -3}, {3, -3}, {-3, 3}}) {
            int x = c.x() + o[0], z = c.z() + o[1];
            int ty = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), gy = top(lv, x, z);
            BlockState below = lv.getBlockState(new BlockPos(x, ty - 1, z));
            if (!below.getFluidState().isEmpty()) continue;
            int score = 0; BlockState lf = null;
            if (below.is(BlockTags.LEAVES) && ty - gy >= 4) { score = ty - gy; lf = below; }
            else if (below.is(BlockTags.DIRT) || below.is(BlockTags.BASE_STONE_OVERWORLD)) {
                int low = ty;
                for (int[] q : new int[][] {{6, 0}, {-6, 0}, {0, 6}, {0, -6}}) low = Math.min(low, top(lv, x + q[0], z + q[1]));
                if (ty - low >= 5 && ty > lv.getSeaLevel() + 4) { score = ty - low; lf = below; }
            }
            if (score > bestScore) { bestScore = score; bx = x; bz = z; by = ty; leaf = lf; }
        }
        if (leaf == null) return null;
        lastCtx = new Ctx(bx, bz, by, bc, leaf, 0);
        return new Site(c.rx(), c.rz(), Kind.RAT_NEST, bx, by, bz);
    }

    // ------------------------------------------------------------------ den caves

    private static final double[][] DIRS = new double[8][];
    static { for (int i = 0; i < 8; i++) DIRS[i] = new double[] {Math.cos(i * Math.PI / 4), Math.sin(i * Math.PI / 4)}; }

    /** Terrain fit for a big cave: sane height, no water/lava at the surface around it, no huge height differences. */
    private static boolean caveTerrain(ServerLevel lv, int x, int y, int z) {
        if (y < 45 || y > 210) return false;
        int lo = y, hi = y;
        for (int rad : new int[] {9, 13}) for (double[] d : DIRS) {
            int px = x + (int) Math.round(d[0] * rad), pz = z + (int) Math.round(d[1] * rad), h = top(lv, px, pz);
            if (!lv.getBlockState(new BlockPos(px, h - 1, pz)).getFluidState().isEmpty()) return false;
            lo = Math.min(lo, h); hi = Math.max(hi, h);
        }
        return hi - lo <= 6;
    }

    /** Entrance heading whose mouth lands closest to the floor level (so the tunnel does not hang in the air or dig a deep trench). */
    private static int chooseDir(ServerLevel lv, int x, int z, int y, long variant) {
        int best = DenCave.defaultDir(variant); double bs = Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            int px = x + (int) Math.round(DIRS[i][0] * (DenCave.MOUTH_DIST + 2)), pz = z + (int) Math.round(DIRS[i][1] * (DenCave.MOUTH_DIST + 2)), h = top(lv, px, pz);
            double sc = Math.abs(h - y) + (lv.getBlockState(new BlockPos(px, h - 1, pz)).getFluidState().isEmpty() ? 0 : 100) + (i == DenCave.defaultDir(variant) ? -0.5 : 0);
            if (sc < bs) { bs = sc; best = i; }
        }
        return best;
    }

    /** Rebuilds an old small den (rev 0) as a cave. Returns the updated site; marks it DECLINED when the place is unfit (player building nearby, water...). */
    private Site upgradeDen(ServerLevel lv, Site old, EcoModel.Candidate c, boolean force) {
        if (EcoProtection.isProtected(OVERWORLD, old.x(), old.z(), EcoModel.MAX_EXTENT)
            || (!force && humanMade(lv, old.x(), old.z()))
            || Math.abs(top(lv, old.x(), old.z()) - old.y()) > 8 || !caveTerrain(lv, old.x(), old.y(), old.z())) {
            Site d = old.withRev(DenCave.DECLINED); sites.update(d); save(); return d;
        }
        Site s = old.withRev(DenCave.revOf(chooseDir(lv, old.x(), old.z(), old.y(), c.variant())));
        sites.update(s);                                    // recorded BEFORE building, like new sites
        BlockJournal.unrecorded(() -> buildCave(lv, s, c.variant()));
        save();
        return s;
    }

    private static Block rockBlock(DenCave.Rock r) {
        return switch (r) {
            case BOULDER -> EcoBlocks.BOULDER; case BOULDER_MOSSY -> EcoBlocks.BOULDER_MOSSY; case STONE -> Blocks.STONE;
            case ANDESITE -> Blocks.ANDESITE; case COARSE_DIRT -> Blocks.COARSE_DIRT; case MOSS_BLOCK -> Blocks.MOSS_BLOCK;
        };
    }

    private static boolean weak(BlockState st) { return free(st) || !st.getFluidState().isEmpty() || st.getBlock() instanceof FallingBlock; }

    /** Builds the 3D cave of a den site (floor level = site y). Trees inside the footprint are cleared; terrain is filled below the floor / carved above it. */
    private void buildCave(ServerLevel lv, Site s, long variant) {
        int x0 = s.x(), z0 = s.z(), y0 = s.y(), floorY = y0 - 1;
        DenCave.Plan plan = DenCave.plan(variant, DenCave.dirOf(s.rev()));
        BlockState air = Blocks.AIR.defaultBlockState();
        for (DenCave.Col c : plan.cols()) {                 // 1) clear trees (logs/leaves) so no trunk is left floating
            int bx = x0 + c.dx(), bz = z0 + c.dz();
            for (int y = y0 - 6; y <= y0 + 30; y++) {
                BlockPos p = new BlockPos(bx, y, bz); BlockState st = lv.getBlockState(p);
                if (st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES)) put(lv, p, air);
            }
        }
        for (DenCave.Col c : plan.cols()) {                 // 2) columns
            int bx = x0 + c.dx(), bz = z0 + c.dz(), g = top(lv, bx, bz), topY;
            if (c.hollow() > 0) {
                for (int y = Math.max(g, floorY - 8); y < floorY; y++) { BlockPos p = new BlockPos(bx, y, bz); if (weak(lv.getBlockState(p))) put(lv, p, rockBlock(DenCave.rock(variant, c.dx(), y - y0, c.dz(), false)).defaultBlockState()); }
                BlockPos fp = new BlockPos(bx, floorY, bz);
                DenCave.Floor f = DenCave.floor(variant, c.dx(), c.dz());
                if (f == DenCave.Floor.GRAVEL && free(lv.getBlockState(fp.below()))) f = DenCave.Floor.TRAMPLED;   // gravel over a void would fall
                put(lv, fp, (switch (f) { case HOLLOW -> EcoBlocks.DEN_HOLLOW; case TRAMPLED -> EcoBlocks.DEN_TRAMPLED; case EARTH -> EcoBlocks.DEN_EARTH; case GRAVEL -> Blocks.GRAVEL; }).defaultBlockState());
                for (int dy = 0; dy < c.hollow(); dy++) {
                    BlockPos p = new BlockPos(bx, y0 + dy, bz); BlockState st = lv.getBlockState(p);
                    if (st.isAir() || st.is(Blocks.BEDROCK)) continue;
                    put(lv, p, st.getFluidState().isEmpty() ? air : Blocks.STONE.defaultBlockState());
                }
                for (int dy = c.hollow(); dy <= c.top(); dy++) {
                    BlockPos p = new BlockPos(bx, y0 + dy, bz);
                    if (dy == c.hollow() || weak(lv.getBlockState(p))) put(lv, p, rockBlock(DenCave.rock(variant, c.dx(), dy, c.dz(), dy == c.top())).defaultBlockState());
                }
                topY = c.top() >= c.hollow() ? y0 + c.top() : y0 + c.hollow() - 1;
            } else {
                for (int y = Math.max(g, y0 - 8); y < y0; y++) { BlockPos p = new BlockPos(bx, y, bz); if (weak(lv.getBlockState(p))) put(lv, p, rockBlock(DenCave.rock(variant, c.dx(), y - y0, c.dz(), false)).defaultBlockState()); }
                for (int dy = 0; dy <= c.top(); dy++) {
                    BlockPos p = new BlockPos(bx, y0 + dy, bz);
                    if (weak(lv.getBlockState(p))) put(lv, p, rockBlock(DenCave.rock(variant, c.dx(), dy, c.dz(), dy == c.top())).defaultBlockState());
                }
                topY = y0 + c.top();
            }
            clearPlant(lv, new BlockPos(bx, topY + 1, bz));
        }
        for (DenCave.Deco d : plan.decos()) {               // 3) bedding and bones
            BlockPos p = new BlockPos(x0 + d.dx(), y0, z0 + d.dz());
            if (!lv.getBlockState(p).isAir() || lv.getBlockState(p.below()).isAir()) continue;
            BlockState st = d.kind() == DenCave.DecoKind.MOSS_CARPET ? Blocks.MOSS_CARPET.defaultBlockState() : Blocks.BONE_BLOCK.defaultBlockState();
            if (st.canSurvive(lv, p)) put(lv, p, st);
        }
    }

    // ------------------------------------------------------------------ commands

    private static boolean admin(CommandSourceStack src) { return (src.getServer() != null && src.getServer().isSingleplayer()) || Commands.hasPermission(Commands.LEVEL_ADMINS).test(src); }
    private static String kindWord(Kind k) { return switch (k) { case WOLGARM_DEN -> "guarida"; case RAT_NEST -> "nido"; case WAGPIG_GROUND -> "territorio"; }; }
    private static String kindName(Kind k) { return switch (k) { case WOLGARM_DEN -> "Guarida de Wolgarm"; case RAT_NEST -> "Nido de Rata de Alas Negras"; case WAGPIG_GROUND -> "Territorio de Wagpig"; }; }

    private LiteralArgumentBuilder<CommandSourceStack> pick(String verb, boolean tp) {
        LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal(verb).executes(ctx -> run(ctx.getSource(), tp, null, 1));
        if (tp) b.then(Commands.argument("n", IntegerArgumentType.integer(1, 100)).executes(ctx -> run(ctx.getSource(), true, null, IntegerArgumentType.getInteger(ctx, "n"))));
        for (Kind k : Kind.values()) {
            LiteralArgumentBuilder<CommandSourceStack> kb = Commands.literal(kindWord(k)).executes(ctx -> run(ctx.getSource(), tp, k, 1));
            if (tp) kb.then(Commands.argument("n", IntegerArgumentType.integer(1, 100)).executes(ctx -> run(ctx.getSource(), true, k, IntegerArgumentType.getInteger(ctx, "n"))));
            b.then(kb);
        }
        return b;
    }

    /** /zeronido lista [guarida|nido|territorio] | tp [tipo] [n] | expandir. Only sites already discovered (generated near a player) exist. */
    private void registerNestCommands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("zeronido")
            .executes(ctx -> { ctx.getSource().sendSuccess(() -> Component.literal("/zeronido lista [guarida|nido|territorio]  |  /zeronido tp [guarida|nido|territorio] [n]  (n = 1 el mas cercano)  |  /zeronido expandir"), false); return 1; })
            .then(pick("lista", false))
            .then(pick("tp", true))
            .then(Commands.literal("expandir").executes(ctx -> expand(ctx.getSource()))));
    }

    private int run(CommandSourceStack src, boolean tp, Kind kind, int n) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (!admin(src)) { src.sendFailure(Component.literal("Solo administradores.")); return 0; }
        if (sites == null) { src.sendFailure(Component.literal("Ecosistema no cargado.")); return 0; }
        ServerPlayer p = src.getPlayerOrException();
        List<Site> list = sites.nearest(p.getX(), p.getZ(), kind, tp ? n : 10);
        if (list.isEmpty()) { src.sendFailure(Component.literal("Todavia no hay sitios descubiertos: se generan al explorar bosque/taiga (a ~250 bloques) con el Santuario validado.")); return 0; }
        if (!tp) {
            StringBuilder sb = new StringBuilder("Sitios cercanos:");
            int i = 1;
            for (Site s : list) sb.append("\n").append(i++).append(". ").append(kindName(s.kind())).append(DenCave.isCave(s.rev()) ? " (cueva)" : "").append("  ").append(s.x()).append(" ").append(s.y()).append(" ").append(s.z())
                .append("  (a ").append((int) Math.hypot(s.x() - p.getX(), s.z() - p.getZ())).append(" bloques)");
            String msg = sb.toString();
            src.sendSuccess(() -> Component.literal(msg), false);
            return list.size();
        }
        if (n > list.size()) { src.sendFailure(Component.literal("Solo hay " + list.size() + " sitios de ese tipo descubiertos.")); return 0; }
        ServerLevel ow = src.getServer().overworld();
        Site s = list.get(n - 1);
        s = prepare(ow, s, false);
        double x = s.x() + 0.5, z = s.z() + 0.5; float yaw = p.getYRot();
        int y;
        if (s.kind() == Kind.WOLGARM_DEN && DenCave.isCave(s.rev())) {          // in front of the cave mouth, looking at it
            double[] dv = DIRS[DenCave.dirOf(s.rev())];
            int mx = s.x() + (int) Math.round(dv[0] * (DenCave.MOUTH_DIST + 6)), mz = s.z() + (int) Math.round(dv[1] * (DenCave.MOUTH_DIST + 6));
            ow.getChunk(mx >> 4, mz >> 4);
            int h = top(ow, mx, mz);
            if (ow.getBlockState(new BlockPos(mx, h - 1, mz)).getFluidState().isEmpty()) { x = mx + 0.5; z = mz + 0.5; y = h; yaw = (float) Math.toDegrees(Math.atan2(dv[0], -dv[1])); }
            else y = s.y();
        } else {
            ow.getChunk(s.x() >> 4, s.z() >> 4);
            y = s.kind() == Kind.RAT_NEST ? ow.getHeight(Heightmap.Types.MOTION_BLOCKING, s.x(), s.z()) : top(ow, s.x(), s.z());
        }
        p.teleportTo(ow, x, y, z, Set.<Relative>of(), yaw, 0.0F, true);
        String msg = kindName(s.kind()) + " en " + s.x() + " " + s.y() + " " + s.z() + (DenCave.isCave(s.rev()) ? " (cueva: entra por la boca de roca)" : "");
        src.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    /** Loads the area of an old den and builds its cave now, so a teleport never lands in the middle of the old patch while it is rebuilt. */
    private Site prepare(ServerLevel ow, Site s, boolean force) {
        if (s.kind() != Kind.WOLGARM_DEN || (!force && s.rev() != 0)) return s;
        for (int cx = (s.x() - 34) >> 4; cx <= (s.x() + 34) >> 4; cx++) for (int cz = (s.z() - 34) >> 4; cz <= (s.z() + 34) >> 4; cz++) ow.getChunk(cx, cz);
        EcoModel.Candidate c = EcoModel.candidate(ow.getSeed(), s.rx(), s.rz());
        if (c == null) return s;
        try { return upgradeDen(ow, s, c, force); } catch (RuntimeException e) { log("cueva: " + e); return s; }
    }

    private int expand(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (!admin(src)) { src.sendFailure(Component.literal("Solo administradores.")); return 0; }
        if (sites == null) { src.sendFailure(Component.literal("Ecosistema no cargado.")); return 0; }
        ServerPlayer p = src.getPlayerOrException();
        List<Site> list = sites.nearest(p.getX(), p.getZ(), Kind.WOLGARM_DEN, 1);
        if (list.isEmpty()) { src.sendFailure(Component.literal("No hay guaridas descubiertas.")); return 0; }
        Site s = list.get(0);
        if (DenCave.isCave(s.rev())) { src.sendFailure(Component.literal("La guarida mas cercana (" + s.x() + " " + s.y() + " " + s.z() + ") ya es una cueva.")); return 0; }
        Site r = prepare(src.getServer().overworld(), s, true);
        if (!DenCave.isCave(r.rev())) { src.sendFailure(Component.literal("No se pudo construir en " + s.x() + " " + s.z() + " (agua, zona protegida o terreno muy irregular).")); return 0; }
        src.sendSuccess(() -> Component.literal("Cueva construida en " + r.x() + " " + r.y() + " " + r.z() + "."), true);
        return 1;
    }

    private static void put(ServerLevel lv, BlockPos p, BlockState s) { lv.setBlock(p, s, FLAGS); }

    /** Removes the plant standing on the ground (and the top half of tall ones). */
    private static void clearPlant(ServerLevel lv, BlockPos up) {
        BlockState s = lv.getBlockState(up);
        if (s.isAir() || !s.canBeReplaced() || !s.getFluidState().isEmpty()) return;
        put(lv, up, Blocks.AIR.defaultBlockState());
        BlockPos up2 = up.above();
        BlockState s2 = lv.getBlockState(up2);
        if (!s2.isAir() && s2.canBeReplaced() && s2.getFluidState().isEmpty()) put(lv, up2, Blocks.AIR.defaultBlockState());
    }

    private static void ground(ServerLevel lv, int x, int z, Block b) {
        int y = top(lv, x, z);
        if (!soil(lv, x, y - 1, z)) return;
        clearPlant(lv, new BlockPos(x, y, z));
        put(lv, new BlockPos(x, y - 1, z), b.defaultBlockState());
    }

    private static void plantOnGround(ServerLevel lv, int x, int z, BlockState st) {
        int y = top(lv, x, z);
        BlockPos up = new BlockPos(x, y, z);
        if (!soil(lv, x, y - 1, z) || !free(lv.getBlockState(up)) || !st.canSurvive(lv, up)) return;
        put(lv, up, st);
    }

    private void apply(ServerLevel lv, Ctx c, Mark m) {
        int x = c.x() + m.dx(), z = c.z() + m.dz();
        if (!lv.hasChunkAt(new BlockPos(x, 64, z))) return;
        switch (m.mat()) {
            case PODZOL -> ground(lv, x, z, EcoBlocks.DEN_EARTH);
            case COARSE -> ground(lv, x, z, EcoBlocks.DEN_TRAMPLED);
            case ROOTED -> ground(lv, x, z, EcoBlocks.DEN_HOLLOW);
            case CRATER -> ground(lv, x, z, EcoBlocks.PIG_CHURNED);
            case MUD -> ground(lv, x, z, EcoBlocks.WALLOW_MUD);
            case PAW -> ground(lv, x, z, EcoBlocks.PAW_MUD);
            case FURROW -> ground(lv, x, z, m.arg() == 0 ? EcoBlocks.PIG_FURROW : EcoBlocks.PIG_CHURNED);
            case CLEAR_PLANT -> { int y = top(lv, x, z); if (soil(lv, x, y - 1, z)) clearPlant(lv, new BlockPos(x, y, z)); }
            case DEAD_BUSH -> plantOnGround(lv, x, z, Blocks.DEAD_BUSH.defaultBlockState());
            case MOSS_CARPET -> plantOnGround(lv, x, z, Blocks.MOSS_CARPET.defaultBlockState());
            case FEATHER -> {
                int y = top(lv, x, z); BlockPos up = new BlockPos(x, y, z), gp = up.below();
                BlockState g = lv.getBlockState(gp);
                if (lv.getBlockState(up).isAir() && g.getFluidState().isEmpty() && g.isFaceSturdy(lv, gp, Direction.UP)) put(lv, up, EcoBlocks.BLACK_FEATHER.defaultBlockState());
            }
            case FALLEN_LOG -> {
                int y = top(lv, x, z); BlockPos up = new BlockPos(x, y, z);
                if (soil(lv, x, y - 1, z) && free(lv.getBlockState(up)))
                    put(lv, up, EcoBlocks.CLAWED_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, m.arg() == 0 ? Direction.Axis.X : Direction.Axis.Z));
            }
            case BOULDER -> {
                int y = top(lv, x, z); BlockPos up = new BlockPos(x, y, z);
                if (!soil(lv, x, y - 1, z) || !free(lv.getBlockState(up))) return;
                Block rock = m.arg() / 10 == 1 ? EcoBlocks.BOULDER_MOSSY : EcoBlocks.BOULDER;
                put(lv, up, rock.defaultBlockState());
                if (m.arg() % 10 == 2 && lv.getBlockState(up.above()).isAir()) put(lv, up.above(), rock.defaultBlockState());
            }
            case SCRATCH -> scratch(lv, x, z);   // also leaves a patch of mud at the foot of that trunk, only if a trunk was really there
            case NEST_LEAF, NEST_MOSS -> {
                int ty = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (Math.abs(ty - c.y()) > 1) return;
                BlockPos p = new BlockPos(x, ty, z), below = p.below();
                if (!lv.getBlockState(p).isAir() || lv.getBlockState(below).isAir() || !lv.getBlockState(below).getFluidState().isEmpty()) return;
                if (m.mat() == EcoModel.Mat.NEST_MOSS) { BlockState lining = EcoBlocks.BLACK_FEATHER.defaultBlockState(); if (lining.canSurvive(lv, p)) put(lv, p, lining); }   // down lining
                else put(lv, p, EcoBlocks.NEST_WEAVE.defaultBlockState());                                                                                                  // woven rim
            }
        }
    }

    /** Claw mark: up to two log blocks of the nearest trunk (within 3 blocks) become {@code clawed_log} (same axis; it is in the logs tag, so leaves never decay). Nothing is removed. */
    private static void scratch(ServerLevel lv, int x, int z) {
        for (int r = 0; r <= 3; r++)
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                int gy = top(lv, x + dx, z + dz), done = 0;
                for (int h = 0; h < 4 && done < 2; h++) {
                    BlockPos p = new BlockPos(x + dx, gy + h, z + dz);
                    BlockState s = lv.getBlockState(p);
                    if (s.is(BlockTags.LOGS) && s.getBlock() != EcoBlocks.CLAWED_LOG && s.hasProperty(RotatedPillarBlock.AXIS)) {
                        put(lv, p, EcoBlocks.CLAWED_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, s.getValue(RotatedPillarBlock.AXIS))); done++;
                    }
                }
                if (done > 0) { ground(lv, x + dx + 1, z + dz, EcoBlocks.WALLOW_MUD); return; }
            }
    }

    // ------------------------------------------------------------------ events

    private AABB box(Site s, int r) { return new AABB(s.x() - r, s.y() - 24, s.z() - r, s.x() + r + 1, s.y() + 24, s.z() + r + 1); }

    private void events(ServerLevel lv, ServerPlayer p, long now) {
        UUID id = p.getUUID();
        MemoryBook b = MemoryService.bookOf(id);
        CycleRecord cyc = b == null ? null : b.current();
        int cid = cyc == null ? -1 : cyc.id;
        Integer seen = cycleSeen.put(id, cid);
        if (seen == null || seen != cid) cycleStart.put(id, now);   // a new cycle (Return by Death) or a new join: quiet again
        if (p.getHealth() < 6.0F) return;
        int scent = MabeastGoals.scentOf(p);
        boolean quiet = EcoRules.quiet(now, cycleStart.getOrDefault(id, now), startTick, lastEvent.getOrDefault(id, Long.MIN_VALUE / 4));
        if (EcoProtection.isProtected(OVERWORLD, p.blockPosition().getX(), p.blockPosition().getZ(), 0)) return;
        int n = 0;
        for (Site s : sites.near(p.getX(), p.getZ(), EcoRules.EVENT_RANGE)) {
            if (n++ >= 3) break;
            if (EcoProtection.isProtected(OVERWORLD, s.x(), s.z(), SITE_EVENT_MARGIN)) continue;   // M3: the whole site area, not only its centre
            State st = states.computeIfAbsent(s.key(), k -> new State());
            double d = Math.hypot(s.x() + 0.5 - p.getX(), s.z() + 0.5 - p.getZ());
            boolean fired = switch (s.kind()) {
                case WOLGARM_DEN -> den(lv, p, s, st, d, now, scent, quiet);
                case RAT_NEST -> nest(lv, p, s, st, d, now, scent, quiet);
                case WAGPIG_GROUND -> pigGround(lv, p, s, st, d, now, quiet);
            };
            if (fired) { lastEvent.put(id, now); break; }
        }
    }

    private boolean den(ServerLevel lv, ServerPlayer p, Site s, State st, double d, long now, int scent, boolean quiet) {
        BlockPos pos = new BlockPos(s.x(), s.y(), s.z());
        if (scent >= 3 && d <= 20 && now >= st.sniffNext) {   // a strong Witch scent makes the old trail easier to perceive
            st.sniffNext = now + 400 + rnd.nextInt(400);
            lv.sendParticles(ParticleTypes.ASH, s.x() + 0.5, s.y() + 0.6, s.z() + 0.5, 6, 1.5, 0.3, 1.5, 0.01);
        }
        if (quiet) return false;
        List<Wolgarm> pack = lv.getEntitiesOfClass(Wolgarm.class, box(s, EcoRules.DEN_POP_RADIUS));
        if (d >= EcoRules.DEN_SPAWN_MIN && d <= EcoRules.DEN_SPAWN_MAX && now >= st.spawnNext && pack.size() < 2
            && lv.getRawBrightness(pos, 0) <= 10 && rnd.nextDouble() < EcoRules.denSpawnChance(scent)) {
            int k = EcoRules.toSpawn(2 + rnd.nextInt(2), pack.size(), EcoRules.DEN_POP), made = 0;
            for (int i = 0; i < k; i++) if (DenCave.isCave(s.rev()) ? spawnCave(lv, MabeastEntities.WOLGARM, s) : spawn(lv, MabeastEntities.WOLGARM, s, 6)) made++;
            st.spawnNext = now + EcoRules.DEN_SPAWN_COOLDOWN + rnd.nextInt(6000);
            return made > 0;
        }
        if (d >= EcoRules.DEN_CUE_MIN && d <= EcoRules.cueRange(EcoRules.DEN_CUE_MAX, scent) && now >= st.cueNext && rnd.nextDouble() < EcoRules.denCueChance(scent)) {
            st.cueNext = now + EcoRules.DEN_CUE_COOLDOWN + rnd.nextInt(2400);
            lv.playSound(null, s.x() + 0.5, s.y(), s.z() + 0.5, MabeastSounds.WOLGARM_AMBIENT, SoundSource.HOSTILE, 0.5F, 0.8F + rnd.nextFloat() * 0.2F);   // a distant call: the pack is there
            return true;
        }
        if (!pack.isEmpty() && d <= 80 && now >= st.moveNext && rnd.nextDouble() < EcoRules.DEN_MOVE) {
            st.moveNext = now + EcoRules.DEN_MOVE_COOLDOWN + rnd.nextInt(2400);
            double ang; double dist;
            if (EcoRules.packDrawnToPlayer(scent)) { ang = Math.atan2(p.getZ() - s.z(), p.getX() - s.x()); dist = Math.max(6, Math.min(EcoRules.DEN_ROAM, d - 14)); }
            else { ang = rnd.nextDouble() * Math.PI * 2; dist = 6 + rnd.nextDouble() * (EcoRules.DEN_ROAM - 6); }
            int tx = (int) Math.round(s.x() + Math.cos(ang) * dist), tz = (int) Math.round(s.z() + Math.sin(ang) * dist);
            if (EcoProtection.isProtected(OVERWORLD, tx, tz, 0) || !lv.hasChunkAt(new BlockPos(tx, 64, tz))) return false;
            int ty = top(lv, tx, tz), moved = 0;
            for (Wolgarm w : pack) {
                if (moved >= EcoRules.DEN_PACK_MAX_MOVERS) break;
                if (w.getTarget() != null) continue;
                w.getNavigation().moveTo(tx + rnd.nextInt(5) - 2, ty, tz + rnd.nextInt(5) - 2, 0.9);
                moved++;
            }
            return moved > 0;
        }
        return false;
    }

    private boolean nest(ServerLevel lv, ServerPlayer p, Site s, State st, double d, long now, int scent, boolean quiet) {
        if (scent >= 3 && d <= 20 && now >= st.sniffNext) {
            st.sniffNext = now + 400 + rnd.nextInt(400);
            lv.sendParticles(ParticleTypes.ASH, s.x() + 0.5, s.y() + 1.0, s.z() + 0.5, 6, 1.0, 0.6, 1.0, 0.02);
        }
        List<BlackWingedRat> rats = lv.getEntitiesOfClass(BlackWingedRat.class, box(s, EcoRules.NEST_POP_RADIUS));
        // rats wheeling around their nest (not counted as a visible event, but rate-limited)
        if (!rats.isEmpty() && d > EcoRules.NEST_PLAYER_CLEAR && now >= st.moveNext && rnd.nextDouble() < EcoRules.NEST_FLY) {
            st.moveNext = now + EcoRules.NEST_FLY_COOLDOWN + rnd.nextInt(400);
            int moved = 0;
            for (BlackWingedRat r : rats) {
                if (moved >= 3) break;
                if (r.getTarget() != null || r.distanceToSqr(s.x(), s.y(), s.z()) > EcoRules.NEST_FLY_RADIUS * EcoRules.NEST_FLY_RADIUS) continue;
                r.getNavigation().moveTo(s.x() + rnd.nextInt(17) - 8, s.y() + 2 + rnd.nextInt(4), s.z() + rnd.nextInt(17) - 8, 1.0);
                moved++;
            }
        }
        if (quiet) return false;
        if (d <= EcoRules.NEST_SPAWN_MAX && d >= 14 && now >= st.spawnNext && rats.size() < 2 && rnd.nextDouble() < EcoRules.NEST_SPAWN) {
            int k = EcoRules.toSpawn(2 + rnd.nextInt(2), rats.size(), EcoRules.NEST_POP), made = 0;
            for (int i = 0; i < k; i++) if (spawnAir(lv, MabeastEntities.RAT, s)) made++;
            st.spawnNext = now + EcoRules.NEST_SPAWN_COOLDOWN + rnd.nextInt(6000);
            return made > 0;
        }
        if (d >= EcoRules.NEST_CUE_MIN && d <= EcoRules.cueRange(EcoRules.NEST_CUE_MAX, scent) && now >= st.cueNext && rnd.nextDouble() < EcoRules.nestCueChance(scent)) {
            st.cueNext = now + EcoRules.NEST_CUE_COOLDOWN + rnd.nextInt(1800);
            lv.sendParticles(ParticleTypes.ASH, s.x() + 0.5, s.y() + 1.5, s.z() + 0.5, 8, 1.5, 1.0, 1.5, 0.03);   // a flutter of dark feathers
            lv.playSound(null, s.x() + 0.5, s.y(), s.z() + 0.5, MabeastSounds.RAT_AMBIENT, SoundSource.AMBIENT, 0.4F, 1.0F);
            return true;
        }
        return false;
    }

    private boolean pigGround(ServerLevel lv, ServerPlayer p, Site s, State st, double d, long now, boolean quiet) {
        if (quiet) return false;
        List<Wagpig> pigs = lv.getEntitiesOfClass(Wagpig.class, box(s, EcoRules.GROUND_POP_RADIUS));
        if (d <= EcoRules.GROUND_WARN_RADIUS && !p.isCreative() && !pigs.isEmpty()) {
            Wagpig pig = pigs.get(0);
            if (now >= st.warnNext) {   // first: a warning (snort, dust, it turns to look)
                st.warnNext = now + EcoRules.GROUND_WARN_COOLDOWN;
                st.alertUntil = now + EcoRules.GROUND_CHARGE_WINDOW;
                lv.playSound(null, pig.getX(), pig.getY(), pig.getZ(), MabeastSounds.WAGPIG_AMBIENT, SoundSource.NEUTRAL, 0.9F, 0.6F);
                lv.sendParticles(ParticleTypes.POOF, pig.getX(), pig.getY() + 0.2, pig.getZ(), 8, 0.5, 0.1, 0.5, 0.02);
                pig.getLookControl().setLookAt(p);
                return true;
            }
            if (now < st.alertUntil && d <= EcoRules.GROUND_CHARGE_RADIUS && pig.getTarget() == null) pig.setTarget(p);   // still inside after the warning: it charges
            return false;
        }
        if (d >= EcoRules.GROUND_SPAWN_MIN && d <= EcoRules.GROUND_SPAWN_MAX && pigs.isEmpty() && now >= st.spawnNext && rnd.nextDouble() < EcoRules.GROUND_SPAWN) {
            st.spawnNext = now + EcoRules.GROUND_SPAWN_COOLDOWN + rnd.nextInt(6000);
            return spawn(lv, MabeastEntities.WAGPIG, s, 4);
        }
        return false;
    }

    // ------------------------------------------------------------------ spawning helpers

    /** On the ground within {@code r} blocks of the site (solid floor, two free blocks above, not in a protected zone). */
    private <T extends Mob> boolean spawn(ServerLevel lv, EntityType<T> type, Site s, int r) {
        for (int i = 0; i < 6; i++) {
            int x = s.x() + rnd.nextInt(2 * r + 1) - r, z = s.z() + rnd.nextInt(2 * r + 1) - r;
            if (!lv.hasChunkAt(new BlockPos(x, 64, z)) || EcoProtection.isProtected(OVERWORLD, x, z, 0)) continue;
            int y = top(lv, x, z);
            BlockPos pos = new BlockPos(x, y, z), g = pos.below();
            if (Math.abs(y - s.y()) > 6 || !lv.getBlockState(g).getFluidState().isEmpty() || !lv.getBlockState(g).isFaceSturdy(lv, g, Direction.UP)) continue;
            if (!free(lv.getBlockState(pos)) || !free(lv.getBlockState(pos.above()))) continue;
            return place(lv, type, x + 0.5, y, z + 0.5);
        }
        return false;
    }

    /** Inside the main chamber of a den cave (radius 3 around the centre is always hollow, 4+ blocks high). */
    private <T extends Mob> boolean spawnCave(ServerLevel lv, EntityType<T> type, Site s) {
        for (int i = 0; i < 6; i++) {
            int x = s.x() + rnd.nextInt(2 * EcoRules.CAVE_SPAWN_RADIUS + 1) - EcoRules.CAVE_SPAWN_RADIUS, z = s.z() + rnd.nextInt(2 * EcoRules.CAVE_SPAWN_RADIUS + 1) - EcoRules.CAVE_SPAWN_RADIUS;
            BlockPos pos = new BlockPos(x, s.y(), z);
            if (lv.getBlockState(pos).isAir() && lv.getBlockState(pos.above()).isAir() && lv.getBlockState(pos.below()).isFaceSturdy(lv, pos.below(), Direction.UP))
                return place(lv, type, x + 0.5, s.y(), z + 0.5);
        }
        return false;
    }

    /** In the air just above a nest (three free blocks). */
    private <T extends Mob> boolean spawnAir(ServerLevel lv, EntityType<T> type, Site s) {
        for (int i = 0; i < 6; i++) {
            int x = s.x() + rnd.nextInt(5) - 2, z = s.z() + rnd.nextInt(5) - 2, y = s.y() + 1 + rnd.nextInt(3);
            if (!lv.hasChunkAt(new BlockPos(x, 64, z)) || EcoProtection.isProtected(OVERWORLD, x, z, 0)) continue;
            BlockPos pos = new BlockPos(x, y, z);
            if (lv.getBlockState(pos).isAir() && lv.getBlockState(pos.above()).isAir())
                return place(lv, type, x + 0.5, y, z + 0.5);
        }
        return false;
    }

    /** Every ecosystem spawn goes through here: never inside (or within 2 blocks of) any protected zone (crystals included). */
    private <T extends Mob> boolean place(ServerLevel lv, EntityType<T> type, double x, double y, double z) {
        if (EcoProtection.isProtected(OVERWORLD, (int) Math.floor(x), (int) Math.floor(z), PLACE_MARGIN)) return false;
        T e = type.create(lv, EntitySpawnReason.COMMAND);
        if (e == null) return false;
        e.setPos(x, y, z);
        e.setYRot(rnd.nextFloat() * 360.0F);
        return lv.addFreshEntity(e);
    }

    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }
    private static void log(String s) { System.out.println("[mzcheckpoint] ecosistema: " + s); }
}
