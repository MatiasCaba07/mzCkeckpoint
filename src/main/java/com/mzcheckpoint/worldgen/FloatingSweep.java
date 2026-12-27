package com.mzcheckpoint.worldgen;

import com.mzcheckpoint.cave.CaveSite;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import com.mzcheckpoint.worldgen.priestella.PriestellaSite;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Barrido de restos flotando alrededor de las construcciones generadas (regiones, Priestella, cueva y Valdoria). Actua una sola vez y
 * solo en chunks RECIEN GENERADOS (ahi no puede haber nada del jugador), cuando sus 8 vecinos estan cargados. Quita:
 *  - copas, troncos cortados y frutos de arboles (tambien de mods de biomas) sin tronco apoyado en nada;
 *  - pedazos sueltos en el aire de hasta 8000 bloques (tambien trozos de montana cortados), sean del tipo que sean.
 * No toca cofres ni otros bloques con datos, bloques del mod ni hojas puestas a mano (persistentes).
 */
public final class FloatingSweep implements ModInitializer {
    private static final int MARGIN = 48, TREE_LIMIT = 4000, CLUMP_LIMIT = 8000, DEPTH = 160, PER_TICK = 2;

    private record Pending(ServerLevel level, ChunkPos chunk) {}
    private static final Set<Pending> QUEUE = new LinkedHashSet<>();

    @Override
    public void onInitialize() {
        ServerChunkEvents.CHUNK_GENERATE.register((level, chunk) -> {
            if ((level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER) && near(level, chunk.getPos()))
                QUEUE.add(new Pending(level, chunk.getPos()));
        });
        ServerTickEvents.END_SERVER_TICK.register(FloatingSweep::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> QUEUE.clear());
    }

    private static boolean near(ServerLevel level, ChunkPos chunk) {
        MinecraftServer server = level.getServer();
        boolean nether = level.dimension() == Level.NETHER;
        int x = chunk.getMinBlockX() + 8, z = chunk.getMinBlockZ() + 8;
        if (NaturalWorldgen.regionsActive(server)) {
            RegionLayout.ensure(server);
            for (RegionData.Group g : RegionLayout.groups()) {
                RegionPlanner.Placement pl = RegionLayout.placement(g.name());
                if (pl != null && g.nether() == nether && x >= pl.x() - MARGIN && x <= pl.x() + g.w() + MARGIN
                    && z >= pl.z() - MARGIN && z <= pl.z() + g.d() + MARGIN) return true;
            }
        }
        if (nether) return false;
        if (PriestellaSite.covers(server, chunk.x, chunk.z)) return true;
        var cave = CaveSite.get(server);
        if (cave != null && cave.contains(x, z)) return true;
        var valdoria = ValdoriaSite.get(server);
        return valdoria != null && valdoria.contains(x, z, MARGIN);
    }

    private static void tick(MinecraftServer server) {
        int done = 0;
        Iterator<Pending> it = QUEUE.iterator();
        while (it.hasNext() && done < PER_TICK) {
            Pending p = it.next();
            if (!surrounded(p)) continue;
            it.remove();
            // son cambios del mundo, no del ciclo: Return by Death no debe devolver los restos
            com.mzcheckpoint.BlockJournal.unrecorded(() -> sweep(p.level(), p.chunk()));
            done++;
        }
    }

    private static boolean surrounded(Pending p) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (!p.level().hasChunk(p.chunk().x + dx, p.chunk().z + dz)) return false;
        return true;
    }

    private static void sweep(ServerLevel level, ChunkPos chunk) {
        pass(level, chunk, true);    // arboles y frutos sin sosten
        pass(level, chunk, false);   // grupitos sueltos de cualquier bloque
    }

    private static void pass(ServerLevel level, ChunkPos chunk, boolean trees) {
        Set<Long> seen = new HashSet<>(), held = new HashSet<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top; y > Math.max(level.getMinY() + 5, top - DEPTH); y--) {
                    BlockState s = level.getBlockState(pos.set(x, y, z));
                    if (trees ? !tree(s) : empty(s) || !level.getBlockState(pos.set(x, y - 1, z)).isAir()) continue;
                    BlockPos start = new BlockPos(x, y, z);
                    if (seen.contains(start.asLong())) continue;
                    component(level, start, trees, seen, held);
                }
            }
    }

    private static void component(ServerLevel level, BlockPos start, boolean trees, Set<Long> seen, Set<Long> held) {
        int limit = trees ? TREE_LIMIT : CLUMP_LIMIT;
        List<BlockPos> group = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start.asLong());
        boolean supported = false;
        while (!queue.isEmpty() && !supported) {
            BlockPos at = queue.poll();
            group.add(at);
            BlockState s = level.getBlockState(at);
            if (group.size() > limit || kept(s) || trees && s.is(BlockTags.LOGS) && touchesSolid(level, at)) supported = true;
            for (int dx = -1; dx <= 1 && !supported; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = at.offset(dx, dy, dz);
                        if (n.equals(at)) continue;
                        if (!level.hasChunk(n.getX() >> 4, n.getZ() >> 4)) { supported = true; continue; }
                        BlockState ns = level.getBlockState(n);
                        if (trees ? !tree(ns) : empty(ns)) continue;
                        if (held.contains(n.asLong())) supported = true;
                        else if (seen.add(n.asLong())) queue.add(n);
                    }
        }
        if (supported) {
            for (BlockPos p : group) held.add(p.asLong());
            for (BlockPos p : queue) held.add(p.asLong());
            return;
        }
        for (BlockPos p : group) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static boolean empty(BlockState s) { return s.isAir() || s.getBlock() instanceof LiquidBlock; }

    /** Partes de arbol: troncos, hojas, nidos, cacao y, de otros mods, lo que por su nombre es follaje o fruta. */
    private static boolean tree(BlockState s) {
        if (s.isAir()) return false;
        if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(Blocks.BEE_NEST) || s.is(Blocks.COCOA)) return true;
        var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        if (id.getNamespace().equals("minecraft") || id.getNamespace().equals("mzcheckpoint")) return false;
        String n = id.getPath();
        return n.contains("leaves") || n.contains("apple") || n.contains("fruit") || n.contains("branch") || n.contains("blossom");
    }

    private static boolean kept(BlockState s) {
        return s.hasBlockEntity() && !s.is(Blocks.BEE_NEST) || BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("mzcheckpoint")
            || s.is(Blocks.BARRIER) || s.is(Blocks.LIGHT) || s.is(Blocks.END_PORTAL) || s.is(Blocks.NETHER_PORTAL)
            || s.hasProperty(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.PERSISTENT);
    }

    /** Si alguna cara toca un bloque firme que no sea del arbol (suelo, pared). */
    private static boolean touchesSolid(ServerLevel level, BlockPos at) {
        for (Direction d : Direction.values()) {
            BlockState n = level.getBlockState(at.relative(d));
            if (!empty(n) && !tree(n) && n.blocksMotion()) return true;
        }
        return false;
    }
}
