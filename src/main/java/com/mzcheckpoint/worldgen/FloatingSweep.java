package com.mzcheckpoint.worldgen;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.cave.CaveSite;
import com.mzcheckpoint.ecosystem.EcoProtection;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import com.mzcheckpoint.worldgen.priestella.PriestellaSite;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Limpieza de copas sueltas que deja el recorte de árboles en las regiones generadas. Ante la duda, conserva.
 *
 * Solo borra grupos de hojas vanilla no persistentes cuyos 26 vecinos son aire u hojas del mismo grupo (sin tronco, nido,
 * enredadera, nieve ni ningún otro bloque tocándolos). Nunca borra troncos ni otros bloques.
 * Solo en columnas donde {@link RegionFilter} puede haber recortado árboles, o fuera de las construcciones y hasta
 * {@code RING} bloques de una región: así no toca las estructuras ni sus decoraciones. El Santuario, Priestella, Valdoria,
 * la cueva y las zonas protegidas quedan fuera. Solo en chunks recién generados y sin tiempo habitado; no carga chunks ni
 * lee vecinos: lo que toca el borde del chunk se conserva.
 */
public final class FloatingSweep implements ModInitializer {
    /** Ancho del anillo alrededor de cada región donde puede haber árboles recortados. */
    private static final int RING = 64;
    private static final int DEPTH = 96, LIMIT = 256, PER_TICK = 4, WAIT = 100;

    /** Chunk recién generado y ticks que lleva esperando a estar disponible. */
    private static final Map<ChunkPos, Integer> QUEUE = new LinkedHashMap<>();

    @Override
    public void onInitialize() {
        ServerChunkEvents.CHUNK_GENERATE.register((level, chunk) -> {
            if (level.dimension() == Level.OVERWORLD) QUEUE.put(chunk.getPos(), 0);
        });
        ServerTickEvents.END_SERVER_TICK.register(FloatingSweep::tick);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> QUEUE.clear());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> QUEUE.clear());
    }

    private static void tick(MinecraftServer server) {
        if (QUEUE.isEmpty()) return;
        ServerLevel level = server.overworld();
        int done = 0;
        // copia: consultar el mundo podría generar chunks y modificar la cola
        for (ChunkPos pos : new ArrayList<>(QUEUE.keySet())) {
            if (done >= PER_TICK) break;
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null) {
                if (QUEUE.merge(pos, 1, Integer::sum) > WAIT) QUEUE.remove(pos);
                continue;
            }
            QUEUE.remove(pos);
            if (!allowed(server, chunk)) continue;
            done++;
            // no es parte del ciclo: Return by Death no debe devolver los restos
            BlockJournal.unrecorded(() -> sweep(level, chunk));
        }
    }

    /** true solo si se pudo comprobar que el chunk está en un anillo de región y no toca nada protegido. */
    private static boolean allowed(MinecraftServer server, LevelChunk chunk) {
        try {
            if (chunk.getInhabitedTime() > 0) return false;
            if (chunk.getAllReferences().values().stream().anyMatch(set -> !set.isEmpty())) return false;
            if (!NaturalWorldgen.regionsActive(server)) return false;
            ChunkPos pos = chunk.getPos();
            int minX = pos.getMinBlockX(), minZ = pos.getMinBlockZ(), x = minX + 8, z = minZ + 8;

            RegionLayout.ensure(server);
            boolean ring = false;
            for (RegionData.Group g : RegionLayout.groups()) {
                RegionPlanner.Placement pl = RegionLayout.placement(g.name());
                if (pl == null || g.nether()) continue;
                // el Santuario completo queda fuera, con sus árboles
                if (g.name().equals("sanctuary") && touches(minX, minZ, pl, g, 16)) return false;
                ring |= touches(minX, minZ, pl, g, RING);
            }
            if (!ring) return false;

            if (PriestellaSite.covers(server, pos.x, pos.z)) return false;
            CaveSite.Site cave = CaveSite.get(server);
            if (cave != null)
                for (int dx = -32; dx <= 48; dx += 16)
                    for (int dz = -32; dz <= 48; dz += 16)
                        if (cave.contains(minX + dx, minZ + dz)) return false;
            ValdoriaSite.Site valdoria = ValdoriaSite.get(server);
            if (valdoria != null && valdoria.contains(x, z, 32)) return false;
            return !EcoProtection.isProtected("minecraft:overworld", x, z, 32);
        } catch (RuntimeException e) {
            System.err.println("[mzcheckpoint] limpieza omitida en " + chunk.getPos() + ": " + e);
            return false;
        }
    }

    private static boolean touches(int minX, int minZ, RegionPlanner.Placement pl, RegionData.Group g, int margin) {
        return minX + 15 >= pl.x() - margin && minX <= pl.x() + g.w() + margin
            && minZ + 15 >= pl.z() - margin && minZ <= pl.z() + g.d() + margin;
    }

    private static void sweep(ServerLevel level, LevelChunk chunk) {
        ChunkPos at = chunk.getPos();
        Set<BlockPos> seen = new HashSet<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
                for (int y = top; y > Math.max(level.getMinY() + 1, top - DEPTH); y--) {
                    pos.set(at.getMinBlockX() + lx, y, at.getMinBlockZ() + lz);
                    if (looseLeaf(chunk.getBlockState(pos)) && !seen.contains(pos)) component(level, chunk, pos.immutable(), seen);
                }
            }
    }

    private static void component(ServerLevel level, LevelChunk chunk, BlockPos start, Set<BlockPos> seen) {
        ChunkPos at = chunk.getPos();
        List<BlockPos> group = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        boolean keep = false;
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            group.add(p);
            int lx = p.getX() - at.getMinBlockX(), lz = p.getZ() - at.getMinBlockZ();
            // en el borde no se puede saber qué hay al otro lado sin leer el chunk vecino
            if (lx == 0 || lx == 15 || lz == 0 || lz == 15) keep = true;
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = p.offset(dx, dy, dz);
                        if (n.getX() >> 4 != at.x || n.getZ() >> 4 != at.z) continue;
                        BlockState s = chunk.getBlockState(n);
                        if (s.isAir()) continue;
                        if (!looseLeaf(s)) keep = true;
                        else if (seen.add(n)) queue.add(n);
                    }
        }
        // el grupo se recorre entero aunque se conserve, para no volver a evaluarlo por partes
        if (keep || group.size() > LIMIT) return;
        for (BlockPos p : group) if (!cuttable(p.getX(), p.getZ())) return;
        for (BlockPos p : group) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** false si en la columna hay parte de una construcción: ahí las hojas pueden ser decoración. */
    private static boolean cuttable(int x, int z) {
        try {
            for (RegionData.Group g : RegionLayout.groups()) {
                RegionPlanner.Placement pl = RegionLayout.placement(g.name());
                if (pl == null || g.nether()) continue;
                for (RegionData.Structure s : g.structures()) {
                    int rx = x - pl.x() - s.rx(), rz = z - pl.z() - s.rz();
                    if (rx < 0 || rz < 0 || rx >= s.sx() || rz >= s.sz()) continue;
                    int depth = RegionTerrain.depth(s.id(), rx, rz);
                    if (depth == 0) continue;
                    // los caminos se colocan sin recorte: ahí no hay restos que limpiar
                    if (s.id().equals("augria_roads") || depth > RegionFilter.TREES || !RegionTerrain.treesFree(s.id(), rx, rz)) return false;
                }
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean looseLeaf(BlockState s) {
        return s.is(BlockTags.LEAVES) && s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT)
            && BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("minecraft");
    }
}
