package com.mzcheckpoint.structure;

import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Set;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.barrier.BarrierService;
import com.mzcheckpoint.barrier.SanctuaryLocation;
import com.mzcheckpoint.structure.SanctuaryPlan.Mat;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 6.3c (server): builds the physical Sanctuary from {@link SanctuaryPlan} at the centre of the barrier.
 *
 * - The floor height is decided ONCE (median of the generator's terrain over the footprint, no chunks loaded) and saved;
 *   from then on every chunk of the footprint is built on its own, once, when it is loaded and a player is near.
 *   Order does not matter (each chunk only writes inside itself), so nothing depends on neighbours being loaded.
 * - Terrain above the floor inside the footprint is cleared (trees included); below it, only gaps are filled (foundation).
 * - Everything goes through {@link BlockJournal#unrecorded}: Return by Death never rewinds the Sanctuary.
 * - File: {@code <world>/mzcheckpoint/realm/structure.zcs}.
 * Anchors for later stages: {@link #lecternPos()}, {@link #gardenGatePos()}, {@link #teaRoomPos()}.
 * Debug (single-player only): /zerosanctuary info | tp
 */
public final class StructureService implements ModInitializer {
    private static final int WORK_TICKS = 4, FLUSH_TICKS = 20 * 60, NEAR = 160;
    private static final long BUDGET_NANOS = 10_000_000L;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static StructureService instance;
    private StructureState state;
    private Path file;

    public static BlockPos lecternPos() { return anchor(SanctuaryPlan.LECTERN); }
    public static BlockPos gardenGatePos() {
        if (com.mzcheckpoint.map.RezeroMap.active()) return new BlockPos(com.mzcheckpoint.map.MapSanctuary.GATE_X, com.mzcheckpoint.map.MapSanctuary.GATE_Y, com.mzcheckpoint.map.MapSanctuary.GATE_Z);   // Re:Zero map: chamber in the real Sanctuary
        return anchor(SanctuaryPlan.GARDEN_GATE);
    }
    public static BlockPos teaRoomPos() { return anchor(SanctuaryPlan.TEA_ROOM); }
    /** @return null until the world is loaded and the floor is decided. */
    private static BlockPos anchor(int[] a) {
        SanctuaryLocation loc = BarrierService.location();
        if (instance == null || instance.state == null || instance.state.floorY() == null || loc == null) return null;
        return new BlockPos(loc.cx + a[0], instance.state.floorY() + a[1], loc.cz + a[2]);
    }

    @Override
    public void onInitialize() {
        instance = this;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> safe(() -> load(server)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> safe(this::save));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { state = null; file = null; });
        ServerTickEvents.END_SERVER_TICK.register(server -> safe(() -> tick(server)));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerosanctuary")
                .then(Commands.literal("info").executes(ctx -> {
                    if (!ctx.getSource().getServer().isSingleplayer()) { ctx.getSource().sendFailure(Component.literal("Solo disponible en mundos de un jugador.")); return 0; }
                    SanctuaryLocation loc = BarrierService.location();
                    String m = state == null || loc == null ? "Todavia no hay datos."
                        : "Centro " + loc.cx + "," + loc.cz + " | piso y=" + state.floorY() + " | chunks construidos " + state.builtCount() + "/" + footprintChunks(loc).length
                            + " | atril " + lecternPos() + " | puerta al Jardin " + gardenGatePos();
                    ctx.getSource().sendSuccess(() -> Component.literal(m), false);
                    return 1;
                }))
                .then(Commands.literal("swatch").executes(ctx -> {
                    if (!ctx.getSource().getServer().isSingleplayer()) { ctx.getSource().sendFailure(Component.literal("Solo disponible en mundos de un jugador.")); return 0; }
                    if (SanctuaryBlocks.STONE == null) { ctx.getSource().sendFailure(Component.literal("Bloques no registrados.")); return 0; }
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerLevel lv = p.level();
                    BlockPos o = p.blockPosition().offset(2, 0, 2);
                    placeSwatch(lv, o);
                    ctx.getSource().sendSuccess(() -> Component.literal("Muestra de materiales colocada en " + o.toShortString() + " (suelo, muro, pilares)."), false);
                    return 1;
                }))
                .then(Commands.literal("tp").executes(ctx -> {
                    if (!ctx.getSource().getServer().isSingleplayer()) { ctx.getSource().sendFailure(Component.literal("Solo disponible en mundos de un jugador.")); return 0; }
                    SanctuaryLocation loc = BarrierService.location();
                    if (state == null || loc == null || state.floorY() == null) { ctx.getSource().sendFailure(Component.literal("Todavia no hay piso decidido (acercate al Santuario).")); return 0; }
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerLevel ow = ctx.getSource().getServer().overworld();
                    p.setDeltaMovement(Vec3.ZERO);
                    p.hurtMarked = true;
                    p.teleportTo(ow, loc.cx + 0.5, state.floorY() + 1.0, loc.cz + SanctuaryPlan.HALF + 6.5, Set.of(), 180.0F, 0.0F, true);
                    ctx.getSource().sendSuccess(() -> Component.literal("Frente a la puerta sur del Santuario."), false);
                    return 1;
                }))));
    }

    private void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("realm").resolve("structure.zcs");
        StructureState s = null;
        try { if (Files.isRegularFile(file)) s = StructureState.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)); }
        catch (Exception e) { log("structure.zcs ilegible: " + e); }
        state = s == null ? new StructureState() : s;
    }

    private void save() {
        if (state == null || file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("structure.zcs.tmp");
            Files.write(tmp, state.write().getBytes(StandardCharsets.UTF_8));
            try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
            state.markClean();
        } catch (Exception e) { log("no se pudo guardar la estructura: " + e); }
    }

    // ------------------------------------------------------------------ tick

    private static int[][] footprintChunks(SanctuaryLocation loc) {
        int x0 = Math.floorDiv(loc.cx - SanctuaryPlan.HALF, 16), x1 = Math.floorDiv(loc.cx + SanctuaryPlan.HALF, 16);
        int z0 = Math.floorDiv(loc.cz - SanctuaryPlan.HALF, 16), z1 = Math.floorDiv(loc.cz + SanctuaryPlan.HALF, 16);
        int[][] out = new int[(x1 - x0 + 1) * (z1 - z0 + 1)][];
        int i = 0;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) out[i++] = new int[] {x, z};
        return out;
    }

    private void tick(MinecraftServer server) {
        if (com.mzcheckpoint.map.RezeroMap.active()) return;   // mapa Re:Zero, Etapa 1: pausado en mundos del mapa hasta adaptarlo
        SanctuaryLocation loc = BarrierService.location();
        if (loc == null || state == null) return;
        long now = server.getTickCount();
        ServerLevel ow = server.overworld();
        if (now % FLUSH_TICKS == 0 && state.isDirty()) save();
        if (now % WORK_TICKS != 0) return;

        boolean near = false;
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if (p.level() == ow && p.isAlive() && Math.hypot(p.getX() - loc.cx, p.getZ() - loc.cz) <= NEAR) { near = true; break; }
        if (!near) return;

        if (state.floorY() == null) {
            state.setFloorY(decideFloor(ow, loc));
            save();                                   // the floor must never be lost: every later chunk depends on it
            log("piso del Santuario en y=" + state.floorY() + " (centro " + loc.cx + "," + loc.cz + ")");
        }
        long deadline = System.nanoTime() + BUDGET_NANOS;
        boolean any = false;
        for (int[] c : footprintChunks(loc)) {
            if (state.isBuilt(c[0], c[1]) || !ow.hasChunkAt(new BlockPos(c[0] * 16 + 8, 64, c[1] * 16 + 8))) continue;
            if (any && System.nanoTime() > deadline) break;
            build(ow, loc, c[0], c[1]);
            any = true;
        }
    }

    /** Median ground height over the footprint, straight from the generator (loads nothing). */
    private static int decideFloor(ServerLevel ow, SanctuaryLocation loc) {
        var gen = ow.getChunkSource().getGenerator();
        var rs = ow.getChunkSource().randomState();
        int[] h = new int[49];
        int n = 0;
        for (int dx = -18; dx <= 18; dx += 6) for (int dz = -18; dz <= 18; dz += 6)
            h[n++] = gen.getBaseHeight(loc.cx + dx, loc.cz + dz, Heightmap.Types.OCEAN_FLOOR_WG, ow, rs);
        Arrays.sort(h, 0, n);
        return Math.max(-20, Math.min(270, h[n / 2]));
    }

    // ------------------------------------------------------------------ building

    private void build(ServerLevel lv, SanctuaryLocation loc, int chx, int chz) {
        long seed = lv.getSeed();
        int floorY = state.floorY();
        state.markBuilt(chx, chz);   // first: a failure half way is better than building (and clearing) twice
        BlockJournal.unrecorded(() -> {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = chx * 16; x < chx * 16 + 16; x++) {
                int lx = x - loc.cx;
                if (Math.abs(lx) > SanctuaryPlan.HALF) continue;
                for (int z = chz * 16; z < chz * 16 + 16; z++) {
                    int lz = z - loc.cz;
                    if (Math.abs(lz) > SanctuaryPlan.HALF) continue;
                    Mat[] col = SanctuaryPlan.column(seed, lx, lz);
                    for (int i = 0; i < col.length; i++) {
                        int ly = i + SanctuaryPlan.LY_MIN, y = floorY + ly;
                        if (y < -63 || y > 318) continue;
                        place(lv, pos.set(x, y, z), col[i], seed, lx, ly, lz);
                    }
                }
            }
        });
    }

    private static void place(ServerLevel lv, BlockPos p, Mat m, long seed, int lx, int ly, int lz) {
        if (m == Mat.KEEP) return;
        BlockState cur = lv.getBlockState(p);
        if (m == Mat.AIR) {
            if (!cur.isAir()) lv.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
            return;
        }
        if (m == Mat.FOUND) {
            if (cur.isAir() || cur.canBeReplaced() || !cur.getFluidState().isEmpty() || cur.is(BlockTags.LEAVES) || cur.is(BlockTags.LOGS))
                lv.setBlock(p, def(SanctuaryBlocks.BRICKS, Blocks.STONE_BRICKS), FLAGS);
            return;
        }
        BlockState s = stateOf(m, seed, lx, ly, lz);
        if (s != null && !cur.equals(s)) lv.setBlock(p, s, FLAGS);
    }

    private static BlockState stateOf(Mat m, long seed, int lx, int ly, int lz) {
        return switch (m) {
            case BRICK -> def(SanctuaryBlocks.BRICKS, Blocks.STONE_BRICKS);
            case MOSSY -> def(SanctuaryBlocks.MOSSY, Blocks.MOSSY_STONE_BRICKS);
            case CRACKED -> def(SanctuaryBlocks.CRACKED, Blocks.CRACKED_STONE_BRICKS);
            case CHISELED -> def(SanctuaryBlocks.CARVED, Blocks.CHISELED_STONE_BRICKS);
            case OVERGROWN -> def(SanctuaryBlocks.OVERGROWN, Blocks.MOSSY_STONE_BRICKS);
            case RELIEF -> def(SanctuaryBlocks.VINE_RELIEF, Blocks.CHISELED_STONE_BRICKS);
            case PILLAR -> def(SanctuaryBlocks.PILLAR, Blocks.POLISHED_ANDESITE);
            case TILE -> def(SanctuaryBlocks.TILES, Blocks.STONE_BRICKS);
            case STAIR_N -> (SanctuaryBlocks.OVERGROWN_STAIRS != null ? SanctuaryBlocks.OVERGROWN_STAIRS : Blocks.MOSSY_STONE_BRICK_STAIRS)
                .defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            case ROOTS -> Blocks.MANGROVE_ROOTS.defaultBlockState();
            case MOSS -> Blocks.MOSS_BLOCK.defaultBlockState();
            case PODZOL -> Blocks.PODZOL.defaultBlockState();
            case BARS -> Blocks.IRON_BARS.defaultBlockState()
                .setValue(BlockStateProperties.NORTH, SanctuaryPlan.at(seed, lx, ly, lz - 1).barsConnect())
                .setValue(BlockStateProperties.SOUTH, SanctuaryPlan.at(seed, lx, ly, lz + 1).barsConnect())
                .setValue(BlockStateProperties.WEST, SanctuaryPlan.at(seed, lx - 1, ly, lz).barsConnect())
                .setValue(BlockStateProperties.EAST, SanctuaryPlan.at(seed, lx + 1, ly, lz).barsConnect());
            case LANTERN_HANG -> Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
            case LANTERN_STAND -> Blocks.LANTERN.defaultBlockState();
            case FERN -> Blocks.FERN.defaultBlockState();
            case DEAD_BUSH -> Blocks.DEAD_BUSH.defaultBlockState();
            case AZALEA -> Blocks.FLOWERING_AZALEA.defaultBlockState();
            case GRAY_CARPET -> Blocks.GRAY_CARPET.defaultBlockState();
            case MOSS_CARPET -> Blocks.MOSS_CARPET.defaultBlockState();
            case COBWEB -> Blocks.COBWEB.defaultBlockState();
            case LECTERN -> Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            case GATE_FILL -> def(GardenGateService.BLOCK, Blocks.SMOOTH_BASALT);
            case SHELF -> Blocks.BOOKSHELF.defaultBlockState();
            case DARK -> Blocks.DEEPSLATE_TILES.defaultBlockState();
            case DARK_TILE -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case DARK_PILLAR -> Blocks.CHISELED_DEEPSLATE.defaultBlockState();
            case RUNE -> def(GardenGateService.RUNE, Blocks.LAPIS_BLOCK);
            case GLOWFLOOR -> def(GardenGateService.GLOWFLOOR, Blocks.LAPIS_BLOCK);
            default -> null;
        };
    }

    /** The custom block's default state (or the vanilla fallback if the custom one is not registered). */
    private static BlockState def(Block custom, Block vanilla) { return (custom != null ? custom : vanilla).defaultBlockState(); }

    /** Debug: 15x7 floor of tiles + a 15x5 wall (stone / bricks / cracked / mossy / carved by columns) + two pillars. Not journaled. */
    private static void placeSwatch(ServerLevel lv, BlockPos o) {
        Block[] wall = {SanctuaryBlocks.STONE, SanctuaryBlocks.BRICKS, SanctuaryBlocks.CRACKED, SanctuaryBlocks.MOSSY, SanctuaryBlocks.CARVED};
        BlockJournal.unrecorded(() -> {
            for (int x = 0; x < 15; x++) {
                for (int z = 0; z < 7; z++) lv.setBlock(o.offset(x, -1, z), SanctuaryBlocks.TILES.defaultBlockState(), FLAGS);
                for (int y = 0; y < 5; y++) lv.setBlock(o.offset(x, y, 7), wall[(x / 3 + (y == 2 ? 4 : 0)) % 5].defaultBlockState(), FLAGS);
            }
            for (int y = 0; y < 5; y++) { lv.setBlock(o.offset(0, y, 3), SanctuaryBlocks.PILLAR.defaultBlockState(), FLAGS); lv.setBlock(o.offset(14, y, 3), SanctuaryBlocks.PILLAR.defaultBlockState(), FLAGS); }
        });
    }

    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }
    private static void log(String s) { System.out.println("[mzcheckpoint] santuario fisico: " + s); }
}
