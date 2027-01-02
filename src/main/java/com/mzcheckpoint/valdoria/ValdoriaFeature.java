package com.mzcheckpoint.valdoria;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Escribe, para el chunk que se decora, solo su parte de Valdoria y del bosque. */
public final class ValdoriaFeature extends Feature<NoneFeatureConfiguration> {
    public ValdoriaFeature() { super(NoneFeatureConfiguration.CODEC); }

    private static final Map<String, BlockState> STATES = new ConcurrentHashMap<>();

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) return false;
        ValdoriaSite.Site site = ValdoriaSite.get(level.getLevel().getServer());
        if (site == null) return false;
        ChunkPos chunk = new ChunkPos(context.origin());
        if (!site.contains(chunk.getMinBlockX() + 8, chunk.getMinBlockZ() + 8, ValdoriaModel.BLEND + 24)) return false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++)
                if (site.contains(x, z, ValdoriaModel.BLEND)) column(level, pos, site, x, z);
        int cx = (chunk.getMinBlockX() - site.x()) >> 4, cz = (chunk.getMinBlockZ() - site.z()) >> 4;
        for (Village.Block b : Village.chunk(cx, cz)) set(level, pos.set(site.x() + b.x(), site.y() + b.y(), site.z() + b.z()), state(b.state()));
        trees(level, pos, site, chunk, cx, cz);
        // la vegetacion de este chunk puede haber llegado a los vecinos ya terminados
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (dx != 0 || dz != 0) trim(level, pos, site, new ChunkPos(chunk.x + dx, chunk.z + dz));
        return true;
    }

    private static void column(WorldGenLevel level, BlockPos.MutableBlockPos pos, ValdoriaSite.Site site, int x, int z) {
        int lx = x - site.x(), lz = z - site.z();
        int above = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int natural = above;
        while (natural > level.getMinY() && !ground(level.getBlockState(pos.set(x, natural, z)))) natural--;
        int water = ValdoriaModel.water(lx, lz), cave = ValdoriaModel.caveCeiling(lx, lz);
        int top = site.y() + ValdoriaModel.height(lx, lz, natural - site.y());
        if (water > 0) {
            int bed = site.y() - water - 1;
            for (int y = Math.max(above, site.y()); y >= site.y(); y--) set(level, pos.set(x, y, z), Blocks.AIR.defaultBlockState());
            for (int y = site.y() - 1; y > bed; y--) set(level, pos.set(x, y, z), Blocks.WATER.defaultBlockState());
            set(level, pos.set(x, bed, z), (ValdoriaModel.hash(lx, lz, 81) % 3 == 0 ? Blocks.CLAY : Blocks.GRAVEL).defaultBlockState());
            for (int y = bed - 1; y > bed - 8 && !ground(level.getBlockState(pos.set(x, y, z))); y--) set(level, pos, Blocks.STONE.defaultBlockState());
            return;
        }
        boolean changed = top != natural;
        String surface = ValdoriaModel.surface(lx, lz);
        if (changed || ValdoriaModel.cleared(lx, lz)) {
            for (int y = Math.max(above, natural); y > top; y--) {
                BlockState s = level.getBlockState(pos.set(x, y, z));
                if (!s.isAir() && !s.is(Blocks.BEDROCK)) set(level, pos, Blocks.AIR.defaultBlockState());
            }
        }
        if (top > natural) {   // relleno: tierra, o roca en el penasco y bajo el cerro
            boolean rocky = ValdoriaModel.mound(lx, lz) > 0;
            for (int y = natural + 1; y < top; y++) set(level, pos.set(x, y, z), (rocky || y < top - 3 ? Blocks.STONE : Blocks.DIRT).defaultBlockState());
        } else if (top < natural) {
            for (int y = top - 1; y > top - 8 && !ground(level.getBlockState(pos.set(x, y, z))); y--) set(level, pos, Blocks.DIRT.defaultBlockState());
        }
        if (surface != null) set(level, pos.set(x, top, z), state(surface));
        else if (changed) set(level, pos.set(x, top, z), Blocks.GRASS_BLOCK.defaultBlockState());
        for (int y = 1; y <= cave; y++) set(level, pos.set(x, site.y() + y, z), Blocks.CAVE_AIR.defaultBlockState());
        if (cave > 0) {
            set(level, pos.set(x, site.y(), z), state(surface == null ? "stone" : surface));
            if (ValdoriaModel.hash(lx, lz, 82) % 29 == 0) set(level, pos.set(x, site.y() + 1, z), state("brown_mushroom"));
            return;
        }
        String plant = ValdoriaModel.plant(lx, lz);
        if (plant != null && level.getBlockState(pos.set(x, top + 1, z)).isAir() && level.getBlockState(pos.set(x, top, z)).is(BlockTags.DIRT))
            set(level, pos.set(x, top + 1, z), state(plant));
    }

    private static void trees(WorldGenLevel level, BlockPos.MutableBlockPos pos, ValdoriaSite.Site site, ChunkPos chunk, int cx, int cz) {
        List<int[]> trees = new ArrayList<>(ValdoriaModel.trees(cx, cz));
        for (int[] g : ValdoriaModel.GIANTS)
            if (Math.abs(g[0] - (cx * 16 + 8)) <= 24 && Math.abs(g[1] - (cz * 16 + 8)) <= 24) trees.add(g);
        var atlas = NaturalWorldgen.atlas(level.getLevel().getServer());
        boolean[] road = new boolean[256];   // en mundos de atlas, ningun arbol sobre el camino que llega al pueblo
        if (atlas != null)
            for (int i = 0; i < 256; i++) road[i] = atlas.column(chunk.getMinBlockX() + (i >> 4), chunk.getMinBlockZ() + (i & 15)).road();
        Trees.Sink sink = (lx, y, lz, text) -> {
            int x = site.x() + lx, z = site.z() + lz;
            if (x >> 4 != chunk.x || z >> 4 != chunk.z || y >= level.getMaxY() || road[(x & 15) << 4 | z & 15]) return;
            BlockState now = level.getBlockState(pos.set(x, y, z));
            boolean leaves = text.contains("_leaves");
            if (leaves ? now.isAir() : now.isAir() || now.is(BlockTags.LEAVES) || now.canBeReplaced() && now.getFluidState().isEmpty())
                set(level, pos, state(text));
        };
        for (int[] t : trees) {
            // misma altura desde cualquier chunk: sale del generador, no de lo que ya este puesto
            int natural = ValdoriaSite.height(level.getLevel(), site.x() + t[0], site.z() + t[1]) - site.y();
            int base = site.y() + ValdoriaModel.height(t[0], t[1], natural) + 1;
            Trees.grow((x, y, z, s) -> sink.set(x, y, z, s), t[0], base, t[1], t[2], t[3]);
        }
    }

    /** Quita solo arboles del terreno que invadan el pueblo o el claro donde aparece el jugador. */
    private static void trim(WorldGenLevel level, BlockPos.MutableBlockPos pos, ValdoriaSite.Site site, ChunkPos chunk) {
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int lx = x - site.x(), lz = z - site.z();
                boolean village = Math.abs(lx) <= ValdoriaModel.VILLAGE && Math.abs(lz) <= ValdoriaModel.VILLAGE;
                if (!village && Math.hypot(lx - ValdoriaModel.SPAWN.x(), lz - ValdoriaModel.SPAWN.z()) >= 16) continue;
                for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > site.y(); y--) {
                    if (Village.has(lx, y - site.y(), lz)) continue;
                    BlockState s = level.getBlockState(pos.set(x, y, z));
                    if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES)) set(level, pos, Blocks.AIR.defaultBlockState());
                }
            }
    }

    /** Suelo firme: ni aire, ni fluido, ni vegetacion. */
    private static boolean ground(BlockState s) {
        return s.blocksMotion() && s.getFluidState().isEmpty() && !s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES)
            && !s.is(Blocks.BROWN_MUSHROOM_BLOCK) && !s.is(Blocks.RED_MUSHROOM_BLOCK) && !s.is(Blocks.MUSHROOM_STEM)
            && !s.is(Blocks.PUMPKIN) && !s.is(Blocks.MELON) && !s.is(Blocks.BEE_NEST);
    }

    private static BlockState state(String text) {
        return STATES.computeIfAbsent(text, t -> {
            try { return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, t, false).blockState(); }
            catch (CommandSyntaxException e) { throw new IllegalStateException("[mzcheckpoint] bloque de Valdoria mal escrito: " + t, e); }
        });
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
