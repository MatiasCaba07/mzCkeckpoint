package com.mzcheckpoint.cult;

import com.mzcheckpoint.worldgen.atlas.LugunicaBiomes;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.barrier.BarrierService;
import com.mzcheckpoint.barrier.SanctuaryLocation;
import com.mzcheckpoint.cult.CultPlan.Chest;
import com.mzcheckpoint.cult.CultPlan.Mat;
import com.mzcheckpoint.cult.CultPlan.Plan;
import com.mzcheckpoint.cult.CultPlan.Post;
import com.mzcheckpoint.cult.CultRules.Activity;
import com.mzcheckpoint.cult.CultRules.Rank;
import com.mzcheckpoint.cult.CultRules.SiteType;
import com.mzcheckpoint.cult.CultState.Site;
import com.mzcheckpoint.forest.ForestModel;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.memory.MemoryType;
import com.mzcheckpoint.witch.WitchModel;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

/**
 * The Witch Cult as a world faction (server side). Four pieces, all bounded and cheap:
 *
 * 1. SITES: the map is divided into {@link CultRules#CELL}-block cells; {@link CultRules#candidate} decides deterministically (from the world seed) whether a cell holds a camp, meeting place,
 *    cellar or archive. A site is BUILT once, when a player is between 36 and 110 blocks away and every chunk it touches is loaded; the cell is then marked decided in
 *    {@code <world>/mzcheckpoint/cult/sites.zcc}, so loading chunks again never regenerates anything. Rejected cells (water, steep, wrong biome, near a village or the Sanctuary) are decided too.
 *    All blocks go through {@link BlockJournal#unrecorded}: Return by Death never rewinds a cult site.
 * 2. POPULATION: when a player comes within {@link CultRules#SITE_ACTIVATE_DIST} blocks of a built site, the followers missing from it are spawned (counted by LOCAL query around the site, so
 *    re-created mobs count too) at most once per {@link CultRules#SITE_REPOP_TICKS}. Site followers are persistent, so they never despawn and never duplicate.
 * 3. ENCOUNTERS: every 10 s per player, with probability {@link CultRules#encounterChance} and a per-player cooldown of 11-18 min, a patrol or a document transport appears 30-46 blocks away
 *    (forest/taiga, outside the Sanctuary zone, away from villagers) unless {@link CultRules#CAP_NEAR_PLAYER} followers already live nearby. Encounters are not persistent and discard themselves.
 * 4. CLUES: reading a Gospel/document asks {@link #clueFor} for the nearest site the player has not been told about (flag cult_clue_&lt;id&gt; in the player's MemoryBook).
 *
 * Integration points left for later: {@link #addExclusion} (the village-crystal system can register its protected zones), {@link #nearSite} (Mabeast spawn rules use it so no den appears
 * inside a cult site), {@link CultRules.Rank} (Archbishops would be appended there).
 *
 * UNVERIFIED APIs (no Minecraft jars here): ServerLevel#getSeed/getHeight/hasChunkAt/getBiome/getBlockEntity/addFreshEntity, EntityType#create(Level,EntitySpawnReason),
 * Holder#is(TagKey|ResourceKey), BlockState#canBeReplaced/hasProperty/setValue, BlockStateProperties.{HORIZONTAL_FACING,FACING,AXIS,LIT,CANDLES,HALF},
 * ServerLivingEntityEvents.AFTER_DEATH, ItemEntity(Level,double,double,double,ItemStack), ServerPlayer#teleportTo(ServerLevel,x,y,z,Set,yaw,pitch,boolean) (as StructureService).
 */
public final class CultService implements ModInitializer {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SCAN_TICKS = 40, POPULATE_TICKS = 40, SAVE_TICKS = 20 * 60, CLUE_COOLDOWN = 6000, MAX_CLUE_FLAGS = 60;
    private static final long BUDGET_NANOS = 40_000_000L;

    private static CultService instance;
    private CultState state;
    private Path file;
    private long seed;
    private final Map<UUID, Long> nextEncounter = new HashMap<>();
    private final Map<UUID, Long> lastClue = new HashMap<>();
    private final List<Predicate<BlockPos>> exclusions = new CopyOnWriteArrayList<>();
    private final Random rng = new Random();

    // ---- public hooks --------------------------------------------------------------------------------------
    /** @return the anchor of the nearest built site within {@code r} blocks (horizontal), or null. */
    public static BlockPos siteNear(ServerLevel level, BlockPos pos, int r) {
        if (instance == null || instance.state == null) return null;
        Site s = instance.state.nearest(pos.getX(), pos.getZ(), r);
        return s == null ? null : new BlockPos(s.x, s.y, s.z);
    }
    public static boolean nearSite(ServerLevel level, BlockPos pos, int r) { return siteNear(level, pos, r) != null; }
    /** For future systems (e.g. village crystals): positions where the cult must never build or send encounters. */
    public static void addExclusion(Predicate<BlockPos> zone) { if (instance != null) instance.exclusions.add(zone); else pendingExclusions.add(zone); }
    private static final List<Predicate<BlockPos>> pendingExclusions = new ArrayList<>();

    /** Sanctuary + its forest + registered zones. */
    public static boolean isExcluded(BlockPos pos) {
        SanctuaryLocation loc = BarrierService.location();
        if (loc != null) { double dx = pos.getX() - loc.cx, dz = pos.getZ() - loc.cz, r = ForestModel.RADIUS + 96; if (dx * dx + dz * dz < r * r) return true; }
        if (instance != null) for (Predicate<BlockPos> z : instance.exclusions) { try { if (z.test(pos)) return true; } catch (RuntimeException ignored) { } }
        return false;
    }

    /** Para sitios del Culto construidos por otros sistemas (la cueva de Petelgeuse): botin del cofre. */
    public static void stockChest(ServerLevel level, BlockPos pos, int tier) { if (instance != null) instance.fillChest(level, pos, tier); }

    /** Para sitios del Culto construidos por otros sistemas: un seguidor persistente en su puesto. */
    public static boolean spawnAtPost(ServerLevel level, Rank rank, BlockPos at, BlockPos focus, Activity act, BlockPos home) {
        Cultist c = create(level, rank);
        if (c == null) return false;
        c.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        c.equip(); c.setPersistenceRequired();
        c.assignPost(at, focus, act, home);
        return level.addFreshEntity(c);
    }

    // ---- lifecycle -----------------------------------------------------------------------------------------
    @Override
    public void onInitialize() {
        instance = this;
        exclusions.addAll(pendingExclusions);
        exclusions.add(pos -> com.mzcheckpoint.map.RezeroMap.active() && com.mzcheckpoint.map.MapZones.contains(pos.getX(), pos.getZ(), 0));   // Re:Zero map: no camps on the Sanctuary, tree, mansion, capital...
        ServerLifecycleEvents.SERVER_STARTED.register(server -> safe(() -> load(server)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> safe(this::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { state = null; file = null; nextEncounter.clear(); lastClue.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(server -> safe(() -> tick(server)));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> safe(() -> onDeath(entity, source)));
        CommandRegistrationCallback.EVENT.register((d, ra, env) -> d.register(commands()));
    }

    private static void log(String s) { System.out.println("[ZeroCheckpoint] Culto: " + s); }
    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }

    private void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("cult").resolve("sites.zcc");
        CultState s = null;
        try { if (Files.isRegularFile(file)) s = CultState.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)); }
        catch (Exception e) { log("sites.zcc ilegible: " + e); }
        state = s == null ? new CultState() : s;
        seed = server.overworld().getSeed();
    }

    private void save() {
        if (state == null || file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("sites.zcc.tmp");
            Files.write(tmp, state.write().getBytes(StandardCharsets.UTF_8));
            try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
            state.markClean();
        } catch (Exception e) { log("no se pudo guardar: " + e); }
    }

    // ---- tick ----------------------------------------------------------------------------------------------
    private void tick(MinecraftServer server) {
        if (state == null) return;
        long now = server.getTickCount();
        if (now % SAVE_TICKS == 0 && state.isDirty()) save();
        boolean scan = now % SCAN_TICKS == 0, pop = now % POPULATE_TICKS == 7, enc = now % CultRules.ENCOUNTER_CHECK_TICKS == 13;
        if (!scan && !pop && !enc) return;
        ServerLevel ow = server.overworld();
        long t0 = System.nanoTime();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level() != ow || p.isSpectator() || !p.isAlive()) continue;
            if (System.nanoTime() - t0 > BUDGET_NANOS) break;
            if (scan) scanSites(ow, p);
            if (pop) populateNear(ow, p);
            if (enc) encounter(ow, p, now);
        }
    }

    // ---- sites ---------------------------------------------------------------------------------------------
    private static int variantOf(long seed, long id) { return (int) (CultRules.hash(seed, (int) (id >>> 32), (int) id, 9) & 3); }

    private void scanSites(ServerLevel level, ServerPlayer p) {
        int pcx = CultRules.cellOf(p.getBlockX()), pcz = CultRules.cellOf(p.getBlockZ());
        for (int cx = pcx - 1; cx <= pcx + 1; cx++) for (int cz = pcz - 1; cz <= pcz + 1; cz++) {
            long cell = CultState.cellKey(cx, cz);
            if (state.isDecided(cell)) continue;
            CultRules.Candidate c = CultRules.candidate(seed, cx, cz);
            if (c == null) continue;
            double dx = c.x() - p.getX(), dz = c.z() - p.getZ(), d = Math.sqrt(dx * dx + dz * dz);
            if (d > CultRules.SITE_BUILD_MAX || d < CultRules.SITE_BUILD_MIN) continue;         // not yet, or too close to appear in front of the player
            Plan plan = CultPlan.build(c.type(), variantOf(seed, cell));
            if (!chunksLoaded(level, c.x(), c.z(), plan)) continue;                              // wait: nothing is decided, nothing is built
            int[] y = validate(level, c.type(), c.x(), c.z(), plan, false);
            if (y == null) { state.decide(cell); continue; }                                      // rejected for good
            build(level, plan, c.x(), y[0], c.z());
            Site s = state.add(cell, c.type(), c.x(), y[0], c.z());
            if (s == null) state.decide(cell);
            return;                                                                               // one build per scan keeps ticks short
        }
    }

    private static boolean chunksLoaded(ServerLevel level, int ax, int az, Plan plan) {
        for (int x = Math.floorDiv(ax + plan.minX, 16); x <= Math.floorDiv(ax + plan.maxX, 16); x++)
            for (int z = Math.floorDiv(az + plan.minZ, 16); z <= Math.floorDiv(az + plan.maxZ, 16); z++)
                if (!level.hasChunkAt(new BlockPos(x * 16 + 8, 64, z * 16 + 8))) return false;
        return true;
    }

    /** Ground top (the solid block under the open air), ignoring trees and plants. Chunk must be loaded. */
    private static int groundY(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        for (int i = 0; i < 24 && y > level.getMinY(); i++, y--) {
            BlockState s = level.getBlockState(new BlockPos(x, y, z));
            if (s.isAir() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.canBeReplaced()) continue;
            return y;
        }
        return Integer.MIN_VALUE;
    }

    /** @return {anchorY} (world y of local y 0) or null when the place is unsuitable. {@code force} skips biome / exclusion / village checks (admin command). */
    private int[] validate(ServerLevel level, SiteType type, int ax, int az, Plan plan, boolean force) {
        int r = Math.max(plan.clearRadius, 3);
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE; int[] hs = new int[25]; int n = 0, trunks = 0;
        for (int dx = -r; dx <= r; dx += r / 2 + (r % 2)) for (int dz = -r; dz <= r; dz += r / 2 + (r % 2)) {
            int g = groundY(level, ax + dx, az + dz);
            if (g == Integer.MIN_VALUE) return null;
            BlockPos gp = new BlockPos(ax + dx, g, az + dz);
            if (!level.getBlockState(gp).getFluidState().isEmpty() || !level.getBlockState(gp.above()).getFluidState().isEmpty()) return null;
            if (level.getBlockState(gp.above()).is(BlockTags.LOGS)) trunks++;
            min = Math.min(min, g); max = Math.max(max, g); if (n < hs.length) hs[n++] = g;
        }
        if (max - min > 2 || trunks > 3) return null;
        java.util.Arrays.sort(hs, 0, n);
        int gy = hs[n / 2];
        if (gy < level.getSeaLevel() + 1 || gy > 180) return null;
        if (force) return new int[] {gy + 1};
        BlockPos pos = new BlockPos(ax, gy, az);
        if (isExcluded(pos) || state.anyWithin(ax, az, CultRules.SITE_SPACING)) return null;
        if (com.mzcheckpoint.map.RezeroMap.active() && (com.mzcheckpoint.map.MapZones.contains(ax, az, r + 8) || com.mzcheckpoint.map.MapGuard.humanMade(level, ax, az, r + 8))) return null;   // never over the map's builds
        var b = level.getBiome(pos);
        if (com.mzcheckpoint.map.RezeroMap.active() && !(b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_TAIGA) || LugunicaBiomes.is(b, Biomes.DARK_FOREST))) return null;   // map: camps only in forests
        if (!CultRules.biomeAllowed(type, b.is(BiomeTags.IS_FOREST), b.is(BiomeTags.IS_TAIGA), LugunicaBiomes.is(b, Biomes.SWAMP) || b.is(Biomes.MANGROVE_SWAMP), LugunicaBiomes.is(b, Biomes.DARK_FOREST))) return null;
        if (!level.getEntities((Entity) null, new AABB(pos).inflate(64), e -> e.getType() == EntityType.VILLAGER).isEmpty()) return null;
        return new int[] {gy + 1};
    }

    // ---- placing -------------------------------------------------------------------------------------------
    private static BlockState stateOf(Mat m, int facing) {
        Block b = switch (m) {
            case AIR -> Blocks.AIR; case PODZOL -> Blocks.PODZOL; case COARSE_DIRT -> Blocks.COARSE_DIRT; case COBBLE -> Blocks.COBBLESTONE;
            case MOSSY_COBBLE -> Blocks.MOSSY_COBBLESTONE; case STONE_BRICKS -> Blocks.STONE_BRICKS; case MOSSY_BRICKS -> Blocks.MOSSY_STONE_BRICKS;
            case DEEPSLATE_BRICKS -> Blocks.DEEPSLATE_BRICKS; case COBBLED_DEEPSLATE -> Blocks.COBBLED_DEEPSLATE; case DEEPSLATE_TILES -> Blocks.DEEPSLATE_TILES;
            case SPRUCE_PLANKS -> Blocks.SPRUCE_PLANKS; case DARK_OAK_PLANKS -> Blocks.DARK_OAK_PLANKS; case DARK_OAK_LOG -> Blocks.DARK_OAK_LOG;
            case SPRUCE_LOG -> Blocks.SPRUCE_LOG; case SPRUCE_FENCE -> Blocks.SPRUCE_FENCE; case SPRUCE_STAIRS -> Blocks.SPRUCE_STAIRS;
            case BLACK_WOOL -> Blocks.BLACK_WOOL; case GRAY_WOOL -> Blocks.GRAY_WOOL; case RED_WOOL -> Blocks.RED_WOOL; case RED_CARPET -> Blocks.RED_CARPET;
            case GRAY_CARPET -> Blocks.GRAY_CARPET; case CAMPFIRE -> Blocks.CAMPFIRE; case BARREL -> Blocks.BARREL; case CHEST -> Blocks.CHEST;
            case LECTERN -> Blocks.LECTERN; case BOOKSHELF -> Blocks.BOOKSHELF; case CRAFTING -> Blocks.CRAFTING_TABLE; case CAULDRON -> Blocks.CAULDRON;
            case BREWING -> Blocks.BREWING_STAND; case RED_CANDLE -> Blocks.RED_CANDLE; case LANTERN -> Blocks.LANTERN; case SOUL_LANTERN -> Blocks.SOUL_LANTERN;
            case LADDER -> Blocks.LADDER; case TRAPDOOR_TOP -> Blocks.DARK_OAK_TRAPDOOR; case COBWEB -> Blocks.COBWEB;
            case SIGIL -> CultItems.SIGIL != null ? CultItems.SIGIL : Blocks.POLISHED_BLACKSTONE;
            case POLISHED_BLACKSTONE -> Blocks.POLISHED_BLACKSTONE; case BLACKSTONE -> Blocks.BLACKSTONE; case STAIRS_DEEPSLATE -> Blocks.DEEPSLATE_BRICK_STAIRS; case FERN -> Blocks.FERN;
        };
        BlockState s = b.defaultBlockState();
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        if (facing >= 0) {
            if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) s = s.setValue(BlockStateProperties.HORIZONTAL_FACING, dirs[facing & 3]);
            else if (s.hasProperty(BlockStateProperties.AXIS) && (m == Mat.DARK_OAK_LOG || m == Mat.SPRUCE_LOG))
                s = s.setValue(BlockStateProperties.AXIS, (facing & 1) == 1 ? Direction.Axis.X : Direction.Axis.Z);
        }
        if (m == Mat.BARREL && s.hasProperty(BlockStateProperties.FACING)) s = s.setValue(BlockStateProperties.FACING, Direction.UP);
        if (m == Mat.RED_CANDLE) { if (s.hasProperty(BlockStateProperties.CANDLES)) s = s.setValue(BlockStateProperties.CANDLES, 3); if (s.hasProperty(BlockStateProperties.LIT)) s = s.setValue(BlockStateProperties.LIT, true); }
        if (m == Mat.TRAPDOOR_TOP && s.hasProperty(BlockStateProperties.HALF)) s = s.setValue(BlockStateProperties.HALF, Half.TOP);
        return s;
    }

    private void build(ServerLevel level, Plan plan, int ax, int ay, int az) {
        BlockJournal.unrecorded(() -> {
            int r = plan.clearRadius;
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                for (int y = 0; y <= 14; y++) {                          // trees and plants inside the clearing, whole trunks included
                    BlockPos p = new BlockPos(ax + dx, ay + y, az + dz);
                    BlockState st = level.getBlockState(p);
                    if (!st.isAir() && st.getFluidState().isEmpty() && (st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) || st.canBeReplaced())) level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
                }
            }
            for (CultPlan.Put u : plan.puts) level.setBlock(new BlockPos(ax + u.x(), ay + u.y(), az + u.z()), stateOf(u.m(), u.facing()), FLAGS);
            for (Chest c : plan.chests) fillChest(level, new BlockPos(ax + c.x(), ay + c.y(), az + c.z()), c.tier());
        });
        log("sitio " + plan.type + " construido en " + ax + "," + ay + "," + az);
    }

    private ItemStack doc(Random r) { GospelText.Kind[] d = {GospelText.Kind.DOC_ORDERS, GospelText.Kind.DOC_LEDGER, GospelText.Kind.DOC_MAP}; return new ItemStack(CultItems.item(d[r.nextInt(3)])); }
    private ItemStack gospel(Random r, int max) { return new ItemStack(CultItems.item(GospelText.Kind.values()[r.nextInt(max)])); }

    private void fillChest(ServerLevel level, BlockPos pos, int tier) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof Container c) || CultItems.item(GospelText.Kind.GOSPEL_I) == null) return;
        List<ItemStack> loot = new ArrayList<>();
        Random r = rng;
        loot.add(new ItemStack(Items.BREAD, 2 + r.nextInt(3))); loot.add(new ItemStack(Items.RED_CANDLE, 1 + r.nextInt(3)));
        loot.add(new ItemStack(Items.PAPER, 2 + r.nextInt(5))); loot.add(new ItemStack(Items.COAL, 2 + r.nextInt(4)));
        if (r.nextInt(2) == 0) loot.add(new ItemStack(Items.BONE, 1 + r.nextInt(3)));
        if (r.nextInt(2) == 0) loot.add(new ItemStack(Items.IRON_NUGGET, 3 + r.nextInt(6)));
        if (tier >= 2) { loot.add(new ItemStack(Items.IRON_INGOT, 1 + r.nextInt(3))); loot.add(new ItemStack(Items.AMETHYST_SHARD, 1 + r.nextInt(4))); loot.add(new ItemStack(Items.INK_SAC, 2 + r.nextInt(3))); }
        if (tier >= 3) { loot.add(new ItemStack(Items.GOLD_NUGGET, 4 + r.nextInt(8))); loot.add(new ItemStack(Items.LAPIS_LAZULI, 2 + r.nextInt(5))); }
        if (r.nextDouble() < (tier == 1 ? 0.35 : tier == 2 ? 0.75 : 0.9)) loot.add(doc(r));
        if (tier == 1 && r.nextDouble() < 0.14) loot.add(gospel(r, 1));
        if (tier == 2 && r.nextDouble() < 0.6) loot.add(gospel(r, 2));
        if (tier == 3) loot.add(gospel(r, r.nextDouble() < 0.4 ? 3 : 2));
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < c.getContainerSize(); i++) slots.add(i);
        java.util.Collections.shuffle(slots, r);
        for (int i = 0; i < loot.size() && i < slots.size(); i++) c.setItem(slots.get(i), loot.get(i));
    }

    // ---- population ----------------------------------------------------------------------------------------
    private void populateNear(ServerLevel level, ServerPlayer p) {
        for (Site s : state.all()) {
            double d2 = s.dist2(p.getX(), p.getZ());
            if (d2 > (double) CultRules.SITE_ACTIVATE_DIST * CultRules.SITE_ACTIVATE_DIST || Math.abs(p.getY() - s.y) > 45) continue;
            if (level.getGameTime() < s.repopAt || !level.hasChunkAt(new BlockPos(s.x, s.y, s.z))) continue;
            Plan plan = CultPlan.build(s.type, variantOf(seed, s.id));
            if (!chunksLoaded(level, s.x, s.z, plan)) continue;
            populate(level, s, plan);
        }
    }

    private void populate(ServerLevel level, Site s, Plan plan) {
        int[] want = CultRules.population(s.type, CultRules.unit(CultRules.hash(seed, (int) (s.id >>> 32), (int) s.id, 11)));
        int[] have = new int[4];
        AABB box = new AABB(s.x - 26, s.y - 14, s.z - 26, s.x + 26, s.y + 12, s.z + 26);
        for (Cultist c : level.getEntitiesOfClass(Cultist.class, box, Cultist::isAlive)) have[c.rank().ordinal()]++;
        List<Rank> need = new ArrayList<>();
        for (int i = 3; i >= 0; i--) for (int k = have[i]; k < want[i]; k++) need.add(Rank.values()[i]);   // leaders get the best posts first
        if (need.isEmpty()) return;
        int pi = 0; BlockPos home = new BlockPos(s.x, s.y, s.z);
        for (Rank rank : need) {
            if (pi >= plan.posts.size()) pi = 0;                                 // more followers than posts: share posts, they still stand near
            Post post = plan.posts.get(pi++);
            Cultist c = create(level, rank);
            if (c == null) continue;
            BlockPos at = new BlockPos(s.x + post.x(), s.y + post.y(), s.z + post.z());
            BlockPos look = new BlockPos(s.x + post.lx(), s.y + post.ly(), s.z + post.lz());
            c.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            float yaw = (float) (Math.toDegrees(Math.atan2(-(look.getX() - at.getX()), look.getZ() - at.getZ())));
            c.setYRot(yaw); c.setYHeadRot(yaw);
            c.equip(); c.setPersistenceRequired();
            c.assignPost(at, look, post.act(), home);
            level.addFreshEntity(c);
        }
        s.repopAt = level.getGameTime() + CultRules.SITE_REPOP_TICKS;
        state.markDirty();
    }

    private static Cultist create(ServerLevel level, Rank r) {
        EntityType<? extends Cultist> t = CultEntities.type(r, r != Rank.CHAMPION && instance != null && instance.rng.nextBoolean());   // men and women among the followers
        Entity e = t.create(level, EntitySpawnReason.COMMAND);
        return e instanceof Cultist c ? c : null;
    }

    // ---- encounters ----------------------------------------------------------------------------------------
    private void encounter(ServerLevel level, ServerPlayer p, long now) {
        if (nextEncounter.getOrDefault(p.getUUID(), 0L) > level.getGameTime()) return;
        MemoryBook book = MemoryService.bookOf(p.getUUID());
        int scent = book == null ? 0 : WitchModel.levelOf(book.scent());
        boolean night = level.getDayTime() % 24000L >= 13000L;
        if (rng.nextDouble() > CultRules.encounterChance(scent, night)) return;
        AABB near = p.getBoundingBox().inflate(128);
        if (level.getEntitiesOfClass(Cultist.class, near, Cultist::isAlive).size() >= CultRules.CAP_NEAR_PLAYER) return;
        BlockPos spot = pickSpot(level, p);
        if (spot == null) return;
        spawnGroup(level, spot, CultRules.pickEncounter(scent, rng.nextDouble()), scent, null);
        nextEncounter.put(p.getUUID(), level.getGameTime() + CultRules.ENCOUNTER_COOLDOWN_MIN + rng.nextInt(CultRules.ENCOUNTER_COOLDOWN_SPREAD));
    }

    private BlockPos pickSpot(ServerLevel level, ServerPlayer p) {
        boolean map = com.mzcheckpoint.map.RezeroMap.active();   // Re:Zero map: patrols appear ON the roads (dirt_path), wherever they are
        for (int i = 0; i < (map ? 32 : 8); i++) {
            double a = rng.nextDouble() * Math.PI * 2, d = 30 + rng.nextDouble() * (map ? 40 : 16);
            int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
            BlockPos c = new BlockPos(x, 64, z);
            if (!level.hasChunkAt(c) || isExcluded(c)) continue;
            var b = level.getBiome(c);
            if (!map && !CultRules.encounterBiome(b.is(BiomeTags.IS_FOREST), b.is(BiomeTags.IS_TAIGA))) continue;
            int g = groundY(level, x, z);
            if (g == Integer.MIN_VALUE) continue;
            BlockPos gp = new BlockPos(x, g, z), at = gp.above();
            if (map && !level.getBlockState(gp).is(Blocks.DIRT_PATH)) continue;
            if (!level.getBlockState(gp).getFluidState().isEmpty() || !level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()) continue;
            if (!level.getEntities((Entity) null, new AABB(at).inflate(64), e -> e.getType() == EntityType.VILLAGER).isEmpty()) continue;
            if (state.anyWithin(x, z, 14)) continue;
            return at;
        }
        return null;
    }

    /** Direction (unit vector) of the longest straight run of dirt_path from {@code at}, or null when there is no road to follow. */
    private double[] roadDir(ServerLevel level, BlockPos at) {
        double[] best = null; int bestRun = 3;
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8, ux = Math.cos(a), uz = Math.sin(a); int run = 0;
            for (int s = 2; s <= 40; s += 2) {
                int x = (int) Math.round(at.getX() + ux * s), z = (int) Math.round(at.getZ() + uz * s);
                if (!level.hasChunkAt(new BlockPos(x, 64, z))) break;
                int g = groundY(level, x, z);
                if (g == Integer.MIN_VALUE || !level.getBlockState(new BlockPos(x, g, z)).is(Blocks.DIRT_PATH)) break;
                run++;
            }
            if (run > bestRun) { bestRun = run; best = new double[] {ux, uz}; }
        }
        return best;
    }

    /** @return members spawned. {@code toward} (optional) = direction the march heads; otherwise random. */
    private int spawnGroup(ServerLevel level, BlockPos at, CultRules.Encounter kind, int scent, BlockPos toward) {
        List<Rank> ranks = new ArrayList<>();
        if (kind == CultRules.Encounter.TRANSPORT) { if (rng.nextDouble() < 0.3) ranks.add(Rank.LEADER); ranks.add(Rank.ADEPT); ranks.add(Rank.COMMON); ranks.add(Rank.COMMON); }
        else { ranks.add(rng.nextDouble() < CultRules.championChance(scent) ? Rank.CHAMPION : rng.nextDouble() < 0.75 ? Rank.LEADER : Rank.ADEPT); int n = CultRules.patrolSize(scent, rng.nextInt(2)); for (int i = 1; i < n; i++) ranks.add(i == 3 && scent >= 3 ? Rank.ADEPT : Rank.COMMON); }
        double ang = rng.nextDouble() * Math.PI * 2;
        double dx = Math.cos(ang), dz = Math.sin(ang);
        if (toward == null && com.mzcheckpoint.map.RezeroMap.active()) { double[] rd = roadDir(level, at); if (rd != null) { dx = rd[0]; dz = rd[1]; } }   // march along the road
        if (toward != null) { double tx = toward.getX() - at.getX(), tz = toward.getZ() - at.getZ(), l = Math.max(1, Math.sqrt(tx * tx + tz * tz)); dx = tx / l; dz = tz / l; }
        else { Site s = state.nearest(at.getX(), at.getZ(), 400); if (s != null && kind == CultRules.Encounter.TRANSPORT) { double tx = s.x - at.getX(), tz = s.z - at.getZ(), l = Math.max(1, Math.sqrt(tx * tx + tz * tz)); dx = tx / l; dz = tz / l; } }
        int made = 0; boolean carrierGiven = false;
        for (Rank r : ranks) {
            Cultist c = create(level, r);
            if (c == null) continue;
            double ox = (rng.nextDouble() - 0.5) * 3, oz = (rng.nextDouble() - 0.5) * 3;
            c.setPos(at.getX() + 0.5 + ox, at.getY(), at.getZ() + 0.5 + oz);
            c.equip();
            boolean carrier = kind == CultRules.Encounter.TRANSPORT && r == Rank.ADEPT && !carrierGiven;
            carrierGiven |= carrier;
            c.assignPatrol(at, kind == CultRules.Encounter.TRANSPORT, dx, dz, carrier);
            level.addFreshEntity(c); made++;
        }
        return made;
    }

    // ---- death drops ---------------------------------------------------------------------------------------
    private void onDeath(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.damagesource.DamageSource src) {
        if (!(e instanceof Cultist c) || !(e.level() instanceof ServerLevel level) || !(src.getEntity() instanceof Player)) return;
        List<ItemStack> drops = new ArrayList<>();
        double docP = switch (c.rank()) { case COMMON -> 0.08; case ADEPT -> 0.22; case LEADER -> 0.6; case CHAMPION -> 0.9; };
        double gosP = switch (c.rank()) { case COMMON -> 0.0; case ADEPT -> 0.06; case LEADER -> 0.25; case CHAMPION -> 0.5; };
        if (c.carriesDocument() || rng.nextDouble() < docP) drops.add(doc(rng));
        if (rng.nextDouble() < gosP) drops.add(gospel(rng, c.rank().ordinal() >= Rank.LEADER.ordinal() ? 3 : 2));
        for (ItemStack s : drops) level.addFreshEntity(new ItemEntity(level, e.getX(), e.getY() + 0.5, e.getZ(), s));
    }

    // ---- gospels -------------------------------------------------------------------------------------------
    public static void openGospel(ServerPlayer p, GospelText.Kind k) {
        if (instance == null) return;
        safe(() -> {
            if (!ServerPlayNetworking.canSend(p, GospelPayload.TYPE)) return;
            MemoryBook b = MemoryService.bookOf(p.getUUID());
            int scent = b == null ? 0 : WitchModel.levelOf(b.scent());
            String clue = instance.clueFor(p, k, b);
            List<String> pages = GospelText.pages(k, scent, clue);
            ServerPlayNetworking.send(p, new GospelPayload(k.itemId, GospelText.title(k), String.join("\u0001", pages)));
            com.mzcheckpoint.soul.SoulService.observe(p, com.mzcheckpoint.soul.SoulObservation.DOCUMENT);
            if (b != null && b.addFlag("cult_read_" + k.itemId))
                b.learn(MemoryType.EVENT, "cult_read_" + k.itemId, "Leíste: " + GospelText.title(k), "minecraft:overworld", 0, 0, 0, false);
        });
    }

    private String clueFor(ServerPlayer p, GospelText.Kind k, MemoryBook b) {
        if (state == null || b == null) return GospelText.noClue(k);
        long nowTick = p.level().getGameTime();
        Long last = lastClue.get(p.getUUID());
        if (last != null && nowTick - last < CLUE_COOLDOWN) return GospelText.noClue(k);
        int known = 0; for (String f : b.flags()) if (f.startsWith("cult_clue_")) known++;
        if (known >= MAX_CLUE_FLAGS) return GospelText.noClue(k);
        Site best = null; double bd = 700.0 * 700.0;
        for (Site s : state.all()) {
            if (b.hasFlag("cult_clue_" + Long.toHexString(s.id))) continue;
            boolean hide = CultRules.isHideout(s.type);
            if (k == GospelText.Kind.DOC_LEDGER && !hide) continue;
            if (k == GospelText.Kind.GOSPEL_III && !hide && state.list().stream().anyMatch(o -> CultRules.isHideout(o.type) && o.dist2(p.getX(), p.getZ()) < 700.0 * 700.0 && !b.hasFlag("cult_clue_" + Long.toHexString(o.id)))) continue;
            double d = s.dist2(p.getX(), p.getZ());
            if (d < bd) { bd = d; best = s; }
        }
        if (best == null) return GospelText.noClue(k);
        b.addFlag("cult_clue_" + Long.toHexString(best.id));
        lastClue.put(p.getUUID(), nowTick);
        String dir = CultRules.direction(best.x - p.getX(), best.z - p.getZ());
        b.learn(MemoryType.EVENT, "cult_clue_" + Long.toHexString(best.id), "Una pista del Culto apunta al " + dir, "minecraft:overworld", 0, 0, 0, false);
        return GospelText.clue(k, best.type, best.x - p.getX(), best.z - p.getZ());
    }

    // ---- /zerocult (single player or admin) ---------------------------------------------------------------
    private static boolean allowed(CommandSourceStack src) {
        return (src.getServer() != null && src.getServer().isSingleplayer()) || Commands.hasPermission(Commands.LEVEL_ADMINS).test(src);
    }
    private static int deny(CommandSourceStack src) { src.sendFailure(Component.literal("Solo en un mundo de un jugador o para administradores.")); return 0; }
    private static void say(CommandSourceStack src, String s) { src.sendSuccess(() -> Component.literal(s), false); }

    private com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> commands() {
        return Commands.literal("zerocult")
            .then(Commands.literal("info").executes(ctx -> {
                CommandSourceStack s = ctx.getSource(); if (!allowed(s)) return deny(s);
                ServerPlayer p = s.getPlayerOrException(); ServerLevel lv = p.level();
                int near = lv.getEntitiesOfClass(Cultist.class, p.getBoundingBox().inflate(128), Cultist::isAlive).size();
                MemoryBook b = MemoryService.bookOf(p.getUUID());
                say(s, "Sitios construidos: " + (state == null ? 0 : state.count()) + " | seguidores a 128 bloques: " + near + "/" + CultRules.CAP_NEAR_PLAYER
                    + " | olor: " + (b == null ? 0 : WitchModel.levelOf(b.scent())) + " | zona del Santuario excluida: " + isExcluded(p.blockPosition())
                    + " | proximo encuentro en " + Math.max(0, (nextEncounter.getOrDefault(p.getUUID(), 0L) - lv.getGameTime()) / 20) + " s");
                return 1;
            }))
            .then(Commands.literal("sites").executes(ctx -> {
                CommandSourceStack s = ctx.getSource(); if (!allowed(s)) return deny(s);
                ServerPlayer p = s.getPlayerOrException();
                if (state == null) { say(s, "Sin datos."); return 0; }
                List<Site> l = state.list(); l.sort((a, b2) -> Double.compare(a.dist2(p.getX(), p.getZ()), b2.dist2(p.getX(), p.getZ())));
                for (int i = 0; i < Math.min(8, l.size()); i++) { Site q = l.get(i); say(s, q.type + " en " + q.x + "," + q.y + "," + q.z + " (" + (int) Math.sqrt(q.dist2(p.getX(), p.getZ())) + " bloques)"); }
                if (l.isEmpty()) say(s, "Aun no se construyo ningun sitio. Camina por bosques/taigas (o usa /zerocult site <tipo>).");
                return 1;
            }))
            .then(Commands.literal("tp").executes(ctx -> {
                CommandSourceStack s = ctx.getSource(); if (!allowed(s)) return deny(s);
                ServerPlayer p = s.getPlayerOrException();
                Site q = state == null ? null : state.nearest(p.getX(), p.getZ(), 100000);
                if (q == null) { s.sendFailure(Component.literal("No hay sitios.")); return 0; }
                p.teleportTo(p.level(), q.x + 0.5, q.y + 1.0, q.z + 8.5, Set.of(), 180.0F, 0.0F, true);
                say(s, "Cerca del sitio " + q.type + " (" + q.x + "," + q.z + ").");
                return 1;
            }))
            .then(Commands.literal("patrol").executes(ctx -> spawnCmd(ctx.getSource(), CultRules.Encounter.PATROL)))
            .then(Commands.literal("transport").executes(ctx -> spawnCmd(ctx.getSource(), CultRules.Encounter.TRANSPORT)))
            .then(Commands.literal("site")
                .then(Commands.literal("camp").executes(ctx -> siteCmd(ctx.getSource(), SiteType.CAMP)))
                .then(Commands.literal("meeting").executes(ctx -> siteCmd(ctx.getSource(), SiteType.MEETING)))
                .then(Commands.literal("cellar").executes(ctx -> siteCmd(ctx.getSource(), SiteType.CELLAR)))
                .then(Commands.literal("archive").executes(ctx -> siteCmd(ctx.getSource(), SiteType.ARCHIVE))))
            .then(Commands.literal("repopulate").executes(ctx -> {
                CommandSourceStack s = ctx.getSource(); if (!allowed(s)) return deny(s);
                ServerPlayer p = s.getPlayerOrException();
                int n = 0; if (state != null) for (Site q : state.all()) if (q.dist2(p.getX(), p.getZ()) < 120 * 120) { q.repopAt = 0; n++; }
                say(s, n + " sitios listos para repoblarse.");
                return 1;
            }))
            .then(Commands.literal("clear").executes(ctx -> {
                CommandSourceStack s = ctx.getSource(); if (!allowed(s)) return deny(s);
                ServerPlayer p = s.getPlayerOrException();
                int n = 0; for (Cultist c : p.level().getEntitiesOfClass(Cultist.class, p.getBoundingBox().inflate(96), Cultist::isAlive)) { c.discard(); n++; }
                say(s, n + " seguidores retirados.");
                return 1;
            }));
    }

    private int spawnCmd(CommandSourceStack s, CultRules.Encounter kind) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (!allowed(s)) return deny(s);
        ServerPlayer p = s.getPlayerOrException(); ServerLevel lv = p.level();
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        double yaw = Math.toRadians(p.getYRot());
        int x = (int) (p.getX() - Math.sin(yaw) * 14), z = (int) (p.getZ() + Math.cos(yaw) * 14);
        if (!lv.hasChunkAt(new BlockPos(x, 64, z))) { s.sendFailure(Component.literal("Chunk no cargado.")); return 0; }
        int g = groundY(lv, x, z);
        if (g == Integer.MIN_VALUE) { s.sendFailure(Component.literal("Sin suelo.")); return 0; }
        int n = spawnGroup(lv, new BlockPos(x, g + 1, z), kind, b == null ? 0 : WitchModel.levelOf(b.scent()), null);
        say(s, n + " seguidores (" + kind + ") aparecieron al frente.");
        return n;
    }

    private int siteCmd(CommandSourceStack s, SiteType t) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (!allowed(s)) return deny(s);
        if (state == null) { s.sendFailure(Component.literal("Mundo no listo.")); return 0; }
        ServerPlayer p = s.getPlayerOrException(); ServerLevel lv = p.level();
        double yaw = Math.toRadians(p.getYRot());
        int x = (int) (p.getX() - Math.sin(yaw) * 22), z = (int) (p.getZ() + Math.cos(yaw) * 22);
        long id = rng.nextLong() | (1L << 62);
        Plan plan = CultPlan.build(t, variantOf(seed, id));
        if (!chunksLoaded(lv, x, z, plan)) { s.sendFailure(Component.literal("Chunks no cargados ahi.")); return 0; }
        if (isExcluded(new BlockPos(x, 64, z))) { s.sendFailure(Component.literal("Zona protegida del Santuario.")); return 0; }
        int[] y = validate(lv, t, x, z, plan, true);
        if (y == null) { s.sendFailure(Component.literal("Terreno inadecuado (agua o pendiente). Prueba otro lugar.")); return 0; }
        build(lv, plan, x, y[0], z);
        state.add(id, t, x, y[0], z);
        say(s, t + " construido en " + x + "," + y[0] + "," + z + ". Acercate: los seguidores aparecen a 52 bloques.");
        return 1;
    }
}
