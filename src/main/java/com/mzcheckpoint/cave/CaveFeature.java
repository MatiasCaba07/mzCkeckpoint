package com.mzcheckpoint.cave;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Escribe, para el chunk que se decora, solo su parte de la cueva de Petelgeuse. */
public final class CaveFeature extends Feature<NoneFeatureConfiguration> {
    public CaveFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) return false;
        CaveSite.Site site = CaveSite.get(level.getLevel().getServer());
        if (site == null) return false;
        ChunkPos chunk = new ChunkPos(context.origin());
        boolean placed = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++)
                if (site.contains(x, z)) placed |= column(level, pos, site, x, z);
        if (!placed) return false;
        for (CaveModel.Item item : CaveModel.ITEMS) {
            int x = site.worldX(item.x(), item.z()), z = site.worldZ(item.x(), item.z());
            if (x >> 4 == chunk.x && z >> 4 == chunk.z) item(level, pos, site, item, x, z);
        }
        for (int[] l : CaveModel.LIGHTS) {
            int x = site.worldX(l[0], l[1]), z = site.worldZ(l[0], l[1]), floor = CaveModel.floor(l[0], l[1]);
            if (floor == Integer.MIN_VALUE || x >> 4 != chunk.x || z >> 4 != chunk.z) continue;
            pos.set(x, site.y() + floor + l[2], z);
            if (level.getBlockState(pos).isAir()) set(level, pos, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, l[3]));
        }
        return true;
    }

    private static boolean column(WorldGenLevel level, BlockPos.MutableBlockPos pos, CaveSite.Site site, int x, int z) {
        int lx = site.localX(x, z), lz = site.localZ(x, z);
        List<CaveModel.Gap> shell = CaveModel.gaps(lx, lz, CaveModel.SHELL);
        int mound = CaveModel.outcrop(lx, lz);
        if (shell.isEmpty() && mound == 0) return false;
        List<CaveModel.Gap> air = CaveModel.gaps(lx, lz, 0);
        int ground = ground(level, pos, x, z), top = site.y() + mound;
        int bottom = level.getMinY() + 1;
        if (mound > 0) {   // penasco que esconde la boca
            for (int y = ground + 1; y <= top; y++) set(level, pos.set(x, y, z), rock(x, y, z, y - site.y()));
            if (top > ground) cover(level, pos, lx, lz, x, top + 1, z);
        }
        int limit = Math.max(ground, mound > 0 ? top : ground);
        for (CaveModel.Gap g : shell)
            for (int y = Math.max(bottom, site.y() + g.y0()); y <= Math.min(limit, site.y() + g.y1()); y++)
                set(level, pos.set(x, y, z), rock(x, y, z, y - site.y()));
        for (CaveModel.Gap g : air) {
            int floor = site.y() + g.y0() - 1;
            if (floor >= bottom) set(level, pos.set(x, floor, z), ground(x, z, g.y0() - 1));
            for (int y = Math.max(bottom, floor + 1); y <= site.y() + g.y1(); y++) set(level, pos.set(x, y, z), Blocks.CAVE_AIR.defaultBlockState());
        }
        // cortina de hojas que tapa a medias la boca
        if (lz >= -9 && lz <= -7 && Math.abs(lx) <= 3 && CaveModel.hash(x, z, 17) % 3 != 0) {
            BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            set(level, pos.set(x, site.y() + 5, z), leaves);
            if (CaveModel.hash(x, z, 18) % 2 == 0 && Math.abs(lx) >= 1) set(level, pos.set(x, site.y() + 4, z), leaves);
        }
        return true;
    }

    /** Primer bloque de terreno desde arriba, sin contar arboles ni plantas. */
    private static int ground(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z) {
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        while (y > level.getMinY()) {
            BlockState s = level.getBlockState(pos.set(x, y, z));
            if (!s.isAir() && !s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES) && !s.canBeReplaced()) break;
            y--;
        }
        return y;
    }

    private static void cover(WorldGenLevel level, BlockPos.MutableBlockPos pos, int lx, int lz, int x, int y, int z) {
        if (!level.getBlockState(pos.set(x, y, z)).isAir()) return;
        int h = CaveModel.hash(lx, lz, 23) % 12;
        if (h < 4) set(level, pos, Blocks.MOSS_CARPET.defaultBlockState());
        else if (h == 4) set(level, pos, Blocks.AZALEA.defaultBlockState());
        else if (h == 5) set(level, pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
    }

    /** Roca mezclada en manchas; mas abajo, piedra profunda. */
    private static BlockState rock(int x, int y, int z, int depth) {
        double n = CaveModel.noise(x + y * 0.7, z - y * 0.9, 5, 61);
        int grain = CaveModel.hash(x * 31 + y, z, 62) % 10;
        Block b;
        if (depth < -26) b = n < 0.34 ? Blocks.DEEPSLATE : n < 0.52 ? Blocks.COBBLED_DEEPSLATE : n < 0.7 ? Blocks.TUFF : grain < 3 ? Blocks.ANDESITE : Blocks.STONE;
        else b = n < 0.38 ? Blocks.STONE : n < 0.56 ? Blocks.ANDESITE : n < 0.72 ? Blocks.COBBLESTONE : grain < 5 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE;
        return b.defaultBlockState();
    }

    private static BlockState ground(int x, int z, int depth) {
        double n = CaveModel.noise(x, z, 4, 71);
        Block b = n < 0.3 ? Blocks.COARSE_DIRT : n < 0.46 ? Blocks.GRAVEL : n < 0.62 ? (depth < -26 ? Blocks.COBBLED_DEEPSLATE : Blocks.COBBLESTONE)
            : depth < -26 ? Blocks.DEEPSLATE : Blocks.STONE;
        return b.defaultBlockState();
    }

    private static void item(WorldGenLevel level, BlockPos.MutableBlockPos pos, CaveSite.Site site, CaveModel.Item item, int x, int z) {
        List<CaveModel.Gap> gaps = CaveModel.gaps(item.x(), item.z(), 0);
        if (gaps.isEmpty()) return;
        int floor = site.y() + gaps.get(0).y0() - 1, ceiling = site.y() + gaps.get(0).y1();
        pos.set(x, floor + item.up(), z);
        switch (item.prop()) {
            case CONTRAFUERTE -> {
                for (int y = floor + 1; y <= ceiling; y++) set(level, pos.set(x, y, z), rock(x, y, z, y - site.y()));
            }
            case FAROL_COLGANTE -> {
                if (ceiling - floor < 5) return;
                BlockState chain = chain();
                set(level, pos.set(x, ceiling, z), chain);
                set(level, pos.set(x, ceiling - 1, z), chain);
                set(level, pos.set(x, ceiling - 2, z), Blocks.SOUL_LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            }
            case CADENA -> set(level, pos, chain());
            case VELAS -> set(level, pos, candles(Blocks.CANDLE, 1 + CaveModel.hash(x, z, 5) % 4));
            case VELAS_ROJAS -> set(level, pos, candles(Blocks.RED_CANDLE, 2 + CaveModel.hash(x, z, 6) % 3));
            case BARRIL -> set(level, pos, Blocks.BARREL.defaultBlockState());
            case COFRE -> set(level, pos, Blocks.CHEST.defaultBlockState());
            case CAJON -> set(level, pos, Blocks.SPRUCE_PLANKS.defaultBlockState());
            case ATRIL -> set(level, pos, Blocks.LECTERN.defaultBlockState());
            case MESA_TRABAJO -> set(level, pos, Blocks.CRAFTING_TABLE.defaultBlockState());
            case CALDERO -> set(level, pos, Blocks.CAULDRON.defaultBlockState());
            case ALQUIMIA -> set(level, pos, Blocks.BREWING_STAND.defaultBlockState());
            case LIBRERO -> set(level, pos, Blocks.BOOKSHELF.defaultBlockState());
            case ALFOMBRA_ROJA -> set(level, pos, Blocks.RED_CARPET.defaultBlockState());
            case CAMASTRO -> set(level, pos, Blocks.GRAY_CARPET.defaultBlockState());
            case PAJA -> set(level, pos, Blocks.HAY_BLOCK.defaultBlockState());
            case ESTANDARTE -> set(level, pos, Blocks.BLACK_BANNER.defaultBlockState());
            case HUESO -> set(level, pos, Blocks.BONE_BLOCK.defaultBlockState());
            case TELARANA -> set(level, pos, Blocks.COBWEB.defaultBlockState());
            case ASIENTO -> set(level, pos, Blocks.COBBLED_DEEPSLATE_SLAB.defaultBlockState());
        }
    }

    private static BlockState candles(Block block, int count) {
        return block.defaultBlockState().setValue(BlockStateProperties.CANDLES, count).setValue(BlockStateProperties.LIT, true);
    }

    /** La cadena cambio de nombre entre versiones: se busca por id. */
    private static BlockState chain() {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("minecraft", "iron_chain")).defaultBlockState();
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
