package com.mzcheckpoint.cave;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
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
        items(level, pos, site, chunk, CaveModel.ITEMS);
        if (site.wide()) items(level, pos, site, chunk, CaveExpansion.ITEMS);
        List<int[]> lights = new java.util.ArrayList<>(CaveModel.LIGHTS);
        if (site.wide()) lights.addAll(CaveExpansion.LIGHTS);
        for (int[] l : lights) {
            int x = site.worldX(l[0], l[1]), z = site.worldZ(l[0], l[1]), floor = CaveModel.floor(l[0], l[1], site.wide());
            if (floor == Integer.MIN_VALUE || x >> 4 != chunk.x || z >> 4 != chunk.z) continue;
            pos.set(x, site.y() + floor + l[2], z);
            if (level.getBlockState(pos).isAir()) set(level, pos, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, l[3]));
        }
        return true;
    }

    private static void items(WorldGenLevel level, BlockPos.MutableBlockPos pos, CaveSite.Site site, ChunkPos chunk, List<CaveModel.Item> items) {
        for (CaveModel.Item item : items) {
            int x = site.worldX(item.x(), item.z()), z = site.worldZ(item.x(), item.z());
            if (x >> 4 == chunk.x && z >> 4 == chunk.z) item(level, pos, site, item, x, z);
        }
    }

    private static boolean column(WorldGenLevel level, BlockPos.MutableBlockPos pos, CaveSite.Site site, int x, int z) {
        int lx = site.localX(x, z), lz = site.localZ(x, z);
        List<CaveModel.Gap> shell = CaveModel.gaps(lx, lz, CaveModel.SHELL, site.wide());
        int mound = CaveModel.outcrop(lx, lz);
        if (shell.isEmpty() && mound == 0) return false;
        List<CaveModel.Gap> air = CaveModel.gaps(lx, lz, 0, site.wide());
        int ground = ground(level, pos, x, z), top = site.y() + mound;
        int bottom = level.getMinY() + 1;
        if (mound > 0) {   // penasco que esconde la boca
            for (int y = ground + 1; y <= top; y++) set(level, pos.set(x, y, z), rock(x, y, z, y - site.y()));
            if (top > ground) cover(level, pos, lx, lz, x, top + 1, z);
        }
        int limit = Math.max(ground, mound > 0 ? top : ground);
        CaveModel.Room sector = site.wide() ? CaveExpansion.sector(lx, lz) : null;
        for (CaveModel.Gap g : shell)
            for (int y = Math.max(bottom, site.y() + g.y0()); y <= Math.min(limit, site.y() + g.y1()); y++)
                set(level, pos.set(x, y, z), wall(sector, x, y, z, y - site.y()));
        for (CaveModel.Gap g : air) {
            int floor = site.y() + g.y0() - 1;
            if (floor >= bottom) set(level, pos.set(x, floor, z), pavement(sector, x, z, g.y0() - 1));
            for (int y = Math.max(bottom, floor + 1); y <= site.y() + g.y1(); y++) set(level, pos.set(x, y, z), Blocks.CAVE_AIR.defaultBlockState());
        }
        if (site.wide()) {
            water(level, pos, site, lx, lz, x, z, air);
            decks(level, pos, site, lx, lz, x, z);
        }
        // cortina de hojas que tapa a medias la boca
        if (lz >= -9 && lz <= -7 && Math.abs(lx) <= 3 && CaveModel.hash(x, z, 17) % 3 != 0) {
            BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            set(level, pos.set(x, site.y() + 5, z), leaves);
            if (CaveModel.hash(x, z, 18) % 2 == 0 && Math.abs(lx) >= 1) set(level, pos.set(x, site.y() + 4, z), leaves);
        }
        return true;
    }

    /** Lago (con su lecho) y cascadas. El agua queda al ras de la orilla, mas abajo que los pasos que llegan. */
    private static void water(WorldGenLevel level, BlockPos.MutableBlockPos pos, CaveSite.Site site, int lx, int lz, int x, int z, List<CaveModel.Gap> air) {
        int depth = CaveExpansion.water(lx, lz), surface = site.y() + CaveExpansion.LAKE.floor();
        if (depth == 0 || air.isEmpty()) return;
        for (int y = surface - depth - 3; y <= surface - depth; y++) set(level, pos.set(x, y, z), rock(x, y, z, y - site.y()));
        for (int y = surface - depth + 1; y <= surface; y++) set(level, pos.set(x, y, z), Blocks.WATER.defaultBlockState());
        for (int[] f : CaveExpansion.FALLS)
            if (f[0] == lx && f[1] == lz)
                for (int y = surface + 1; y <= site.y() + air.get(0).y1(); y++) set(level, pos.set(x, y, z), Blocks.WATER.defaultBlockState());
    }

    /** Puentes, pasarelas y galeria de madera, con medias losas en las pendientes. */
    private static void decks(WorldGenLevel level, BlockPos.MutableBlockPos pos, CaveSite.Site site, int lx, int lz, int x, int z) {
        for (CaveExpansion.Deck d : CaveExpansion.DECKS) {
            double vx = d.x1() - d.x0(), vz = d.z1() - d.z0(), len = vx * vx + vz * vz;
            double t = Math.max(0, Math.min(1, ((lx - d.x0()) * vx + (lz - d.z0()) * vz) / len));
            double off = Math.hypot(lx - d.x0() - vx * t, lz - d.z0() - vz * t);
            if (off > d.half()) continue;
            double h = d.y0() + (d.y1() - d.y0()) * t;
            int y = site.y() + (int) Math.floor(h);
            set(level, pos.set(x, y, z), Blocks.DARK_OAK_PLANKS.defaultBlockState());
            for (int up = 1; up <= 3; up++) set(level, pos.set(x, y + up, z), Blocks.CAVE_AIR.defaultBlockState());
            if (h - Math.floor(h) >= 0.5) set(level, pos.set(x, y + 1, z), Blocks.DARK_OAK_SLAB.defaultBlockState());
            if (d.rail() && off > d.half() - 1 && t > 0.12 && t < 0.88) {
                BlockState fence = Blocks.DARK_OAK_FENCE.defaultBlockState().setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true);
                set(level, pos.set(x, y + 1, z), fence.rotate(rotation(site.turn())));
                if ((lx & 3) == 0) for (int down = 1; down <= 3; down++) set(level, pos.set(x, y - down, z), Blocks.DARK_OAK_FENCE.defaultBlockState());
            }
        }
    }

    private static Rotation rotation(int turn) {
        return switch (turn) { case 0 -> Rotation.NONE; case 1 -> Rotation.CLOCKWISE_90; case 2 -> Rotation.CLOCKWISE_180; default -> Rotation.COUNTERCLOCKWISE_90; };
    }

    /** Pared segun el sector: la prision y los sitios acondicionados usan piedra trabajada mezclada con roca. */
    private static BlockState wall(CaveModel.Room sector, int x, int y, int z, int depth) {
        int grain = CaveModel.hash(x * 17 + y, z, 81) % 10;
        if (sector == null) return rock(x, y, z, depth);
        if (sector == CaveExpansion.PRISON) return (grain < 4 ? Blocks.STONE_BRICKS : grain < 6 ? Blocks.CRACKED_STONE_BRICKS : grain == 6 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE).defaultBlockState();
        if (sector == CaveExpansion.SANCTUARY) return (grain < 4 ? Blocks.DEEPSLATE : grain < 7 ? Blocks.BLACKSTONE : grain < 8 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.COBBLED_DEEPSLATE).defaultBlockState();
        if (sector == CaveExpansion.SECRET) return (grain < 5 ? Blocks.DEEPSLATE_BRICKS : grain < 7 ? Blocks.DEEPSLATE_TILES : grain < 8 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        return (grain < 4 ? Blocks.STONE : grain < 7 ? Blocks.ANDESITE : grain < 8 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE).defaultBlockState();
    }

    private static BlockState pavement(CaveModel.Room sector, int x, int z, int depth) {
        int grain = CaveModel.hash(x, z, 83) % 10;
        if (sector == null) return ground(x, z, depth);
        if (sector == CaveExpansion.PRISON) return (grain < 6 ? Blocks.STONE_BRICKS : grain < 8 ? Blocks.CRACKED_STONE_BRICKS : Blocks.COBBLESTONE).defaultBlockState();
        if (sector == CaveExpansion.LIBRARY) return (grain < 8 ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_DARK_OAK_WOOD).defaultBlockState();
        if (sector == CaveExpansion.SECRET) return (grain < 7 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES).defaultBlockState();
        return (grain < 6 ? Blocks.POLISHED_BLACKSTONE : grain < 8 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState();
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
        List<CaveModel.Gap> gaps = CaveModel.gaps(item.x(), item.z(), 0, site.wide());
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
            case MURO -> {
                for (int y = floor + 1; y <= ceiling; y++) set(level, pos.set(x, y, z), wall(CaveExpansion.PRISON, x, y, z, y - site.y()));
            }
            case REJA -> {
                for (int y = floor + 1; y <= ceiling; y++) set(level, pos.set(x, y, z), y <= floor + 3 ? bars(site) : Blocks.STONE_BRICKS.defaultBlockState());
            }
            case PUERTA -> {
                BlockState door = Blocks.IRON_DOOR.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, item.dir() == 0 ? Direction.SOUTH : Direction.NORTH).rotate(rotation(site.turn()));
                set(level, pos.set(x, floor + 1, z), door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
                set(level, pos.set(x, floor + 2, z), door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
                set(level, pos.set(x, floor + 3, z), bars(site));
                for (int y = floor + 4; y <= ceiling; y++) set(level, pos.set(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
            }
            // dir 0: la cabecera queda hacia +z local; dir 2: hacia -z
            case CAMA, CAMA_CABECERA -> set(level, pos, Blocks.BROWN_BED.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, item.dir() == 0 ? Direction.SOUTH : Direction.NORTH)
                .setValue(BlockStateProperties.BED_PART, item.prop() == CaveModel.Prop.CAMA ? BedPart.FOOT : BedPart.HEAD)
                .rotate(rotation(site.turn())));
            case MESA -> set(level, pos, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP));
            case SILLA -> set(level, pos, Blocks.DARK_OAK_SLAB.defaultBlockState());
            case ARCA -> set(level, pos, Blocks.CHEST.defaultBlockState().rotate(rotation(site.turn())));
            case ESTANTE -> {
                for (int up = 0; up < 3 && pos.getY() + up < ceiling; up++) set(level, pos.offset(0, up, 0), Blocks.BOOKSHELF.defaultBlockState());
            }
            case ESTANTE_CERRADO -> {
                set(level, pos, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                set(level, pos.offset(0, 1, 0), Blocks.CHISELED_BOOKSHELF.defaultBlockState().rotate(rotation(site.turn())));
                set(level, pos.offset(0, 2, 0), Blocks.DARK_OAK_PLANKS.defaultBlockState());
            }
            case COLUMNA -> {
                for (int y = floor + 1; y <= ceiling; y++)
                    set(level, pos.set(x, y, z), (y == floor + 1 || y == floor + 6 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState());
            }
            case ALTAR -> set(level, pos, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
            case CANDELABRO -> {
                set(level, pos, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
                set(level, pos.offset(0, 1, 0), candles(Blocks.BLACK_CANDLE, 3));
            }
            case HOGAR -> set(level, pos, Blocks.CAMPFIRE.defaultBlockState());
            case FAROL -> set(level, pos, Blocks.LANTERN.defaultBlockState());
            case ESTALAGMITA -> {
                for (int y = floor + 1; y <= floor + 2 + CaveModel.hash(x, z, 7) % 4; y++) set(level, pos.set(x, y, z), rock(x, y, z, y - site.y()));
            }
            case CADENAS -> {
                for (int y = ceiling; y > ceiling - 3 - CaveModel.hash(x, z, 8) % 4 && y > floor + 3; y--) set(level, pos.set(x, y, z), chain());
            }
        }
    }

    private static BlockState bars(CaveSite.Site site) {
        return Blocks.IRON_BARS.defaultBlockState().setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true).rotate(rotation(site.turn()));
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
