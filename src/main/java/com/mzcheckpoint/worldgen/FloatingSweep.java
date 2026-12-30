package com.mzcheckpoint.worldgen;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.cave.CaveSite;
import com.mzcheckpoint.ecosystem.EcoProtection;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import com.mzcheckpoint.worldgen.priestella.PriestellaSite;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Restos que quedan en el aire alrededor de las construcciones generadas: árboles cortados, copas sueltas y pedazos de
 * terreno. Ante la duda, conserva. Solo se borra un grupo de bloques unidos (26 vecinos) si cumple TODO esto:
 * <ul>
 * <li>está hecho solo de materiales naturales (tierra, piedra, arena, plantas, troncos sin pelar, hojas no persistentes);</li>
 * <li>no toca ningún otro bloque: ni tablas, ladrillos, vallas, faroles, cofres, mecanismos, bloques del mod ni líquidos;</li>
 * <li>es chico (ver {@link #TREE_LIMIT} y {@link #CLUMP_LIMIT}) y no llega a un chunk sin cargar;</li>
 * <li>ningún bloque está dentro de lo que una plantilla coloca a propósito, a más de {@link RegionFilter#TREES} columnas
 *     de su borde. En el borde sí se limpia, porque ahí el generador recorta árboles y terreno.</li>
 * </ul>
 * Automático: solo en chunks recién generados cerca de regiones, Priestella o Valdoria, cuando sus 8 vecinos están
 * cargados; los pendientes se guardan en el mundo. No toca el Santuario, la cueva ni zonas protegidas.
 * A mano, para lo ya generado: {@code /rezero limpiar} muestra qué borraría, {@code confirmar} lo borra y
 * {@code deshacer} lo devuelve. Solo el mundo principal y por encima de Y {@link #FLOOR}.
 */
public final class FloatingSweep implements ModInitializer {
    private static final int RING = 64, MARGIN = 48, DEPTH = 160, FLOOR = 55, TREE_LIMIT = 1200, CLUMP_LIMIT = 64;
    private static final int PER_TICK = 2, LOOK = 64, MAX_INHABITED = 1200, MAX_RADIUS = 96, SHOWN = 300;

    private enum Kind { EMPTY, TREE, LOOSE, SOLID }

    /** Chunks recién generados que faltan revisar (se guardan) y, de ellos, los que están cargados. */
    private static final Set<Long> PENDING = new LinkedHashSet<>(), READY = new LinkedHashSet<>();

    private static final class Preview {
        final Map<BlockPos, BlockState> blocks;
        int ticks = 600;
        Preview(Map<BlockPos, BlockState> blocks) { this.blocks = blocks; }
    }

    private static final Map<UUID, Preview> previews = new HashMap<>();
    private static final Map<UUID, Map<BlockPos, BlockState>> undo = new HashMap<>();
    private static int ticks;

    @Override
    public void onInitialize() {
        ServerChunkEvents.CHUNK_GENERATE.register((level, chunk) -> {
            if (level.dimension() != Level.OVERWORLD) return;
            PENDING.add(chunk.getPos().toLong());
            READY.add(chunk.getPos().toLong());
        });
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
            if (level.dimension() == Level.OVERWORLD && PENDING.contains(chunk.getPos().toLong())) READY.add(chunk.getPos().toLong());
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            if (level.dimension() == Level.OVERWORLD) READY.remove(chunk.getPos().toLong());
        });
        ServerTickEvents.END_SERVER_TICK.register(FloatingSweep::tick);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            clear();
            load(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(FloatingSweep::save);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
    }

    private static void clear() {
        PENDING.clear();
        READY.clear();
        previews.clear();
        undo.clear();
        ticks = 0;
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("limpieza.txt");
    }

    private static void load(MinecraftServer server) {
        try {
            if (!Files.isRegularFile(file(server))) return;
            for (String line : Files.readAllLines(file(server))) if (!line.isBlank()) PENDING.add(Long.parseLong(line.trim()));
        } catch (IOException | NumberFormatException e) {
            System.err.println("[mzcheckpoint] no se pudo leer limpieza.txt: " + e);
        }
    }

    private static void save(MinecraftServer server) {
        try {
            Files.createDirectories(file(server).getParent());
            Files.write(file(server), PENDING.stream().map(String::valueOf).toList());
        } catch (IOException e) {
            System.err.println("[mzcheckpoint] no se pudo guardar limpieza.txt: " + e);
        }
    }

    // ------------------------------------------------------------------ automático

    private static void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (++ticks % 6000 == 0) save(server);
        if (ticks % 20 == 0) show(level);
        if (READY.isEmpty()) return;
        int done = 0, looked = 0;
        // copia: consultar el mundo podría cargar chunks y modificar la cola
        for (long key : new ArrayList<>(READY)) {
            if (done >= PER_TICK || looked++ >= LOOK) break;
            READY.remove(key);
            ChunkPos pos = new ChunkPos(key);
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null) continue; // vuelve a entrar cuando se cargue
            if (!surrounded(level, pos)) {
                READY.add(key); // al final de la fila
                continue;
            }
            PENDING.remove(key);
            if (!allowed(server, chunk)) continue;
            done++;
            // son cambios del mundo, no del ciclo: Return by Death no debe devolver los restos
            BlockJournal.unrecorded(() -> remove(level, analyze(level, List.of(pos))));
        }
    }

    private static boolean surrounded(ServerLevel level, ChunkPos pos) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (level.getChunkSource().getChunkNow(pos.x + dx, pos.z + dz) == null) return false;
        return true;
    }

    /** true solo si el chunk es nuevo, está cerca de algo generado por el mod y no toca nada protegido. */
    private static boolean allowed(MinecraftServer server, LevelChunk chunk) {
        try {
            if (chunk.getInhabitedTime() > MAX_INHABITED) return false;
            if (chunk.getAllReferences().values().stream().anyMatch(set -> !set.isEmpty())) return false;
            ChunkPos pos = chunk.getPos();
            int minX = pos.getMinBlockX(), minZ = pos.getMinBlockZ(), x = minX + 8, z = minZ + 8;
            boolean near = false;
            if (NaturalWorldgen.regionsActive(server)) {
                RegionLayout.ensure(server);
                for (RegionData.Group g : RegionLayout.groups()) {
                    RegionPlanner.Placement pl = RegionLayout.placement(g.name());
                    if (pl == null || g.nether()) continue;
                    // el Santuario completo queda fuera, con sus árboles
                    if (g.name().equals("sanctuary") && touches(minX, minZ, pl, g, 16)) return false;
                    near |= touches(minX, minZ, pl, g, RING);
                }
            }
            near |= PriestellaSite.covers(server, pos.x, pos.z);
            ValdoriaSite.Site valdoria = ValdoriaSite.get(server);
            near |= valdoria != null && valdoria.contains(x, z, MARGIN);
            if (!near) return false;
            CaveSite.Site cave = CaveSite.get(server);
            if (cave != null)
                for (int dx = -32; dx <= 48; dx += 16)
                    for (int dz = -32; dz <= 48; dz += 16)
                        if (cave.contains(minX + dx, minZ + dz)) return false;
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

    // ------------------------------------------------------------------ detección (no cambia nada)

    /** Los bloques sin soporte que empiezan en esos chunks, con su estado actual. */
    private static Map<BlockPos, BlockState> analyze(ServerLevel level, List<ChunkPos> chunks) {
        Map<BlockPos, BlockState> gone = new LinkedHashMap<>();
        pass(level, chunks, true, gone);    // árboles y copas sin tronco apoyado
        pass(level, chunks, false, gone);   // pedazos sueltos, contando ya sin lo anterior
        return gone;
    }

    private static void pass(ServerLevel level, List<ChunkPos> chunks, boolean trees, Map<BlockPos, BlockState> gone) {
        Set<BlockPos> seen = new HashSet<>(), held = new HashSet<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (ChunkPos chunk : chunks)
            for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
                for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    for (int y = top; y > Math.max(Math.max(level.getMinY() + 5, FLOOR), top - DEPTH); y--) {
                        Kind kind = kind(level.getBlockState(pos.set(x, y, z)));
                        if (trees ? kind != Kind.TREE : kind != Kind.TREE && kind != Kind.LOOSE) continue;
                        if (!trees && !empty(level, pos.set(x, y - 1, z), gone)) continue;
                        BlockPos start = new BlockPos(x, y, z);
                        if (!seen.contains(start) && !gone.containsKey(start)) component(level, start, trees, seen, held, gone);
                    }
                }
    }

    private static boolean empty(ServerLevel level, BlockPos pos, Map<BlockPos, BlockState> gone) {
        return gone.containsKey(pos) || level.getBlockState(pos).isAir();
    }

    private static void component(ServerLevel level, BlockPos start, boolean trees, Set<BlockPos> seen, Set<BlockPos> held,
                                  Map<BlockPos, BlockState> gone) {
        int limit = trees ? TREE_LIMIT : CLUMP_LIMIT;
        List<BlockPos> group = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        boolean keep = false;
        while (!queue.isEmpty() && !keep) {
            BlockPos at = queue.poll();
            group.add(at);
            BlockState state = level.getBlockState(at);
            if (group.size() > limit || designed(level.getServer(), at) || trees && state.is(BlockTags.LOGS) && grounded(level, at))
                keep = true;
            for (int dx = -1; dx <= 1 && !keep; dx++)
                for (int dy = -1; dy <= 1 && !keep; dy++)
                    for (int dz = -1; dz <= 1 && !keep; dz++) {
                        BlockPos n = at.offset(dx, dy, dz);
                        if (n.equals(at) || gone.containsKey(n)) continue;
                        if (level.getChunkSource().getChunkNow(n.getX() >> 4, n.getZ() >> 4) == null) {
                            keep = true;
                            continue;
                        }
                        BlockState s = level.getBlockState(n);
                        if (s.isAir()) continue;
                        Kind kind = kind(s);
                        // una construcción, un líquido o algo que no es natural: lo que lo toca no se borra
                        if (kind == Kind.SOLID || kind == Kind.EMPTY || !s.getFluidState().isEmpty()) keep = true;
                        else if (trees && kind != Kind.TREE) continue;
                        else if (held.contains(n)) keep = true;
                        else if (seen.add(n)) queue.add(n);
                    }
        }
        if (keep) {
            held.addAll(group);
            held.addAll(queue);
            return;
        }
        for (BlockPos p : group) gone.put(p, level.getBlockState(p));
    }

    /** Un tronco apoyado: alguna cara toca un bloque firme que no es parte de un árbol. */
    private static boolean grounded(ServerLevel level, BlockPos at) {
        for (Direction d : Direction.values()) {
            BlockState n = level.getBlockState(at.relative(d));
            if (kind(n) != Kind.TREE && n.blocksMotion()) return true;
        }
        return false;
    }

    private static Kind kind(BlockState s) {
        if (s.isAir() || s.getBlock() instanceof LiquidBlock) return Kind.EMPTY;
        var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        String name = id.getPath();
        // cofres, carteles y demás bloques con datos (menos los nidos), bloques del mod y bloques invisibles
        if (s.hasBlockEntity() && !s.is(Blocks.BEE_NEST) || id.getNamespace().equals("mzcheckpoint")
            || s.is(Blocks.BARRIER) || s.is(Blocks.LIGHT) || s.is(Blocks.STRUCTURE_VOID) || s.is(Blocks.FIRE)) return Kind.SOLID;
        // hojas puestas a mano o por una construcción, y troncos pelados: son arquitectura
        if (s.hasProperty(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.PERSISTENT) || name.startsWith("stripped_")) return Kind.SOLID;
        if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(Blocks.BEE_NEST) || s.is(Blocks.COCOA) || s.is(Blocks.MUSHROOM_STEM)
            || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK)) return Kind.TREE;
        if (!id.getNamespace().equals("minecraft")
            && (name.contains("leaves") || name.contains("apple") || name.contains("fruit") || name.contains("branch") || name.contains("blossom")))
            return Kind.TREE;
        if (RegionCleanup.dependent(s) || RegionCleanup.aquatic(s) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT)
            || s.is(BlockTags.SAND) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || s.is(BlockTags.COAL_ORES) || s.is(BlockTags.IRON_ORES)
            || s.is(BlockTags.COPPER_ORES) || s.is(BlockTags.GOLD_ORES) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE)
            || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.CALCITE) || s.is(Blocks.DRIPSTONE_BLOCK) || s.is(Blocks.MOSS_BLOCK))
            return Kind.LOOSE;
        return Kind.SOLID;
    }

    /** true si ahí una plantilla coloca bloques a propósito, lejos de su borde: lo que flote ahí es parte del diseño. */
    private static boolean designed(MinecraftServer server, BlockPos pos) {
        if (!NaturalWorldgen.regionsActive(server)) return false;
        try {
            RegionLayout.ensure(server);
            for (RegionData.Group g : RegionLayout.groups()) {
                RegionPlanner.Placement pl = RegionLayout.placement(g.name());
                if (pl == null || g.nether()) continue;
                for (RegionData.Structure s : g.structures()) {
                    int rx = pos.getX() - pl.x() - s.rx(), rz = pos.getZ() - pl.z() - s.rz();
                    if (rx < 0 || rz < 0 || rx >= s.sx() || rz >= s.sz()) continue;
                    int depth = RegionTerrain.depth(s.id(), rx, rz);
                    Integer base = pl.y().get(s.id());
                    // los caminos se colocan sin recorte: no tienen borde que limpiar
                    if (depth == 0 || base == null || !s.id().equals("augria_roads") && depth <= RegionFilter.TREES) continue;
                    if (pos.getY() >= base && pos.getY() <= RegionTerrain.topAt(g, pl, pos.getX(), pos.getZ())) return true;
                }
            }
            return false;
        } catch (RuntimeException e) {
            return true; // ante la duda, conserva
        }
    }

    private static void remove(ServerLevel level, Map<BlockPos, BlockState> blocks) {
        blocks.forEach((pos, state) -> {
            if (level.getBlockState(pos) == state)
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
    }

    // ------------------------------------------------------------------ a mano

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("limpiar")
            .executes(ctx -> preview(ctx.getSource(), 48))
            .then(Commands.argument("radio", IntegerArgumentType.integer(8, MAX_RADIUS))
                .executes(ctx -> preview(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "radio"))))
            .then(Commands.literal("confirmar").executes(ctx -> confirm(ctx.getSource())))
            .then(Commands.literal("deshacer").executes(ctx -> restore(ctx.getSource())));
    }

    private static int preview(CommandSourceStack source, int radius) {
        ServerPlayer p = source.getPlayer();
        if (p == null || p.level().dimension() != Level.OVERWORLD) {
            source.sendFailure(Component.literal("Solo para un jugador en el mundo principal."));
            return 0;
        }
        ServerLevel level = source.getServer().overworld();
        List<ChunkPos> chunks = new ArrayList<>();
        for (int cx = (p.getBlockX() - radius) >> 4; cx <= (p.getBlockX() + radius) >> 4; cx++)
            for (int cz = (p.getBlockZ() - radius) >> 4; cz <= (p.getBlockZ() + radius) >> 4; cz++)
                if (level.getChunkSource().getChunkNow(cx, cz) != null) chunks.add(new ChunkPos(cx, cz));
        Map<BlockPos, BlockState> found = analyze(level, chunks);
        previews.put(p.getUUID(), new Preview(found));
        show(level);
        source.sendSuccess(() -> Component.literal(found.isEmpty() ? "No encontré bloques sin soporte en " + radius + " bloques."
            : found.size() + " bloques sin soporte (marcados con chispas). Revisa y usa /rezero limpiar confirmar."), false);
        return found.size();
    }

    private static void show(ServerLevel level) {
        previews.values().removeIf(preview -> (preview.ticks -= 20) < 0);
        for (Preview preview : previews.values()) {
            int n = 0;
            for (BlockPos pos : preview.blocks.keySet()) {
                if (n++ >= SHOWN) break;
                level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    private static int confirm(CommandSourceStack source) {
        ServerPlayer p = source.getPlayer();
        Preview preview = p == null ? null : previews.remove(p.getUUID());
        if (preview == null || preview.blocks.isEmpty()) {
            source.sendFailure(Component.literal("No hay nada para confirmar: usa antes /rezero limpiar."));
            return 0;
        }
        ServerLevel level = source.getServer().overworld();
        undo.put(p.getUUID(), preview.blocks);
        BlockJournal.unrecorded(() -> remove(level, preview.blocks));
        source.sendSuccess(() -> Component.literal("Quité " + preview.blocks.size() + " bloques. /rezero limpiar deshacer los devuelve."), true);
        return preview.blocks.size();
    }

    private static int restore(CommandSourceStack source) {
        ServerPlayer p = source.getPlayer();
        Map<BlockPos, BlockState> blocks = p == null ? null : undo.remove(p.getUUID());
        if (blocks == null) {
            source.sendFailure(Component.literal("No hay ninguna limpieza para deshacer."));
            return 0;
        }
        ServerLevel level = source.getServer().overworld();
        BlockJournal.unrecorded(() -> blocks.forEach((pos, state) -> {
            if (level.getBlockState(pos).isAir()) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }));
        source.sendSuccess(() -> Component.literal("Devolví los bloques de la última limpieza."), true);
        return blocks.size();
    }
}
