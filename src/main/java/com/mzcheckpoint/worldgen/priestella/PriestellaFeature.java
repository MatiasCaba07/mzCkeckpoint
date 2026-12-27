package com.mzcheckpoint.worldgen.priestella;

import java.util.concurrent.atomic.LongAdder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Escribe el terreno de PriestellaTerrain en el chunk que se esta decorando. Actua en el preset priestella_proto y, lejos del origen, en RezeroMap (ver PriestellaSite). */
public final class PriestellaFeature extends Feature<NoneFeatureConfiguration> {
    public PriestellaFeature() { super(NoneFeatureConfiguration.CODEC); }

    /** Tiempo por chunk, solo con -Dmzcheckpoint.diag=true (mediciones de P8). */
    private static final boolean DIAG = Boolean.getBoolean("mzcheckpoint.diag");
    private static final LongAdder NANOS = new LongAdder(), CHUNKS = new LongAdder();

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var server = level.getLevel().getServer();
        if (level.getLevel().dimension() != Level.OVERWORLD) return false;
        PriestellaSite.Origin origin = PriestellaSite.origin(server);
        if (origin == null) return false;
        ChunkPos chunk = new ChunkPos(context.origin());
        // lejos de la ciudad no hay nada que hacer
        if (Math.hypot(chunk.getMinBlockX() + 8 - origin.x(), chunk.getMinBlockZ() + 8 - origin.z())
            > PriestellaPlan.LAKE_RADIUS + PriestellaTerrain.REACH + 64) return false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        long start = DIAG ? System.nanoTime() : 0;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) placed |= column(level, pos, origin, x, z);
        // la vegetacion de este chunk puede haber llegado a los vecinos ya terminados
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            if (dx != 0 || dz != 0) trim(level, pos, origin, new ChunkPos(chunk.x + dx, chunk.z + dz));
        if (DIAG && placed) {
            NANOS.add(System.nanoTime() - start);
            CHUNKS.increment();
            System.out.println("[mzcheckpoint] priestella chunk " + chunk.x + "," + chunk.z + " total " + CHUNKS.sum() + " media "
                + NANOS.sum() / CHUNKS.sum() / 1_000 + " us");
        }
        return placed;
    }

    private static boolean column(WorldGenLevel level, BlockPos.MutableBlockPos pos, PriestellaSite.Origin origin, int x, int z) {
        int localX = x - origin.x(), localZ = z - origin.z();
        if (PriestellaTerrain.distance(localX, localZ) > PriestellaTerrain.REACH) return false;
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int natural = surface;
        while (natural > level.getMinY() && !ground(level.getBlockState(pos.set(x, natural, z)))) natural--;
        PriestellaTerrain.Column c = PriestellaTerrain.column(localX, localZ, natural);
        if (c.kind() == PriestellaTerrain.Kind.NATURAL) return false;
        terrain(level, pos, x, z, surface, natural, c);
        for (PriestellaBuild.Span s : PriestellaBuild.column(localX, localZ))
            for (int y = s.y0(); y <= s.y1(); y++) set(level, pos.set(x, y, z), block(s.material(), s.facing()));
        return true;
    }

    private static void terrain(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int surface, int natural, PriestellaTerrain.Column c) {
        int top = c.top();
        boolean ramp = c.kind() == PriestellaTerrain.Kind.RAMPA;

        // arriba: aire o el agua del tramo. En la rampa se respeta el agua natural bajo el nivel del mar
        int high = Math.max(surface, c.highest());
        for (int y = high; y > top; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            int fluid = c.fluid(y);
            if (fluid != PriestellaTerrain.DRY) set(level, pos, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, fluid));
            else if (ramp && y < PriestellaTerrain.DIKE_TOP && !state.getFluidState().isEmpty()) continue;
            else if (!state.isAir() && !state.is(Blocks.BEDROCK)) set(level, pos, Blocks.AIR.defaultBlockState());
        }
        if (ramp && top == natural) return;

        // abajo: macizo hasta BASE (cuevas y acuiferos incluidos) y, por debajo, hasta dar con suelo
        for (int y = top; y > level.getMinY(); y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (y == top) set(level, pos, cover(c.cover(), top));
            else if (ramp && y <= natural) break;
            else if (!ground(state)) set(level, pos, (ramp && y > top - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
            else if (y < PriestellaTerrain.BASE) break;
        }
    }

    private static Direction direction(PriestellaBuild.Facing facing) {
        return switch (facing) {
            case NORTE -> Direction.NORTH;
            case SUR -> Direction.SOUTH;
            case ESTE -> Direction.EAST;
            default -> Direction.WEST;
        };
    }

    private static BlockState block(PriestellaBuild.Material material, PriestellaBuild.Facing facing) {
        if (material == PriestellaBuild.Material.ESCALERA_MANO)
            return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, direction(facing));
        if (material == PriestellaBuild.Material.PUERTA || material == PriestellaBuild.Material.PUERTA_ALTA)
            return Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, direction(facing))
                .setValue(DoorBlock.HALF, material == PriestellaBuild.Material.PUERTA ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
        if (facing != PriestellaBuild.Facing.NINGUNO) {
            Block stairs = switch (material) {
                case TEJA_ROJA -> Blocks.BRICK_STAIRS;
                case TEJA_GRANATE -> Blocks.MANGROVE_STAIRS;
                case TEJA_VIOLETA -> Blocks.CRIMSON_STAIRS;
                case TEJA_VERDE -> Blocks.DARK_PRISMARINE_STAIRS;
                case PELDANO -> Blocks.STONE_BRICK_STAIRS;
                case SILLA -> Blocks.SPRUCE_STAIRS;
                case TEJA_OSCURA -> Blocks.DEEPSLATE_TILE_STAIRS;
                default -> Blocks.ACACIA_STAIRS;
            };
            return stairs.defaultBlockState().setValue(StairBlock.FACING, direction(facing));
        }
        return switch (material) {
            case MURO_BLANCO -> Blocks.WHITE_CONCRETE.defaultBlockState();
            case MURO_CREMA -> Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            case MURO_AMARILLO -> Blocks.BAMBOO_PLANKS.defaultBlockState();
            case MURO_ROSA -> Blocks.CHERRY_PLANKS.defaultBlockState();
            case MURO_OCRE -> Blocks.YELLOW_TERRACOTTA.defaultBlockState();
            case MURO_CALIZA, MURALLA -> Blocks.CALCITE.defaultBlockState();
            case TEJA_NARANJA -> Blocks.ACACIA_PLANKS.defaultBlockState();
            case TEJA_ROJA -> Blocks.BRICKS.defaultBlockState();
            case TEJA_GRANATE -> Blocks.MANGROVE_PLANKS.defaultBlockState();
            case TEJA_VIOLETA -> Blocks.CRIMSON_PLANKS.defaultBlockState();
            case TEJA_VERDE -> Blocks.DARK_PRISMARINE.defaultBlockState();
            case TIERRA -> Blocks.DIRT.defaultBlockState();
            case LUZ -> Blocks.SEA_LANTERN.defaultBlockState();
            case ALFOMBRA -> Blocks.RED_CARPET.defaultBlockState();
            case LANA -> Blocks.WHITE_WOOL.defaultBlockState();
            case LIBRERO -> Blocks.BOOKSHELF.defaultBlockState();
            case SILLA -> Blocks.SPRUCE_STAIRS.defaultBlockState();
            case MADERA -> Blocks.SPRUCE_PLANKS.defaultBlockState();
            case PELDANO -> Blocks.STONE_BRICK_STAIRS.defaultBlockState();
            case AIRE -> Blocks.AIR.defaultBlockState();
            case CUPULA -> Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
            case CRISTAL_VERDE -> Blocks.LIME_STAINED_GLASS.defaultBlockState();
            case LOSA -> Blocks.OAK_SLAB.defaultBlockState();
            case GRAVA -> Blocks.GRAVEL.defaultBlockState();
            case ARENA -> Blocks.SAND.defaultBlockState();
            case ROCA -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            case MADERA_CLARA -> Blocks.BAMBOO_MOSAIC.defaultBlockState();
            case MADERA_OSCURA -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
            case PAPEL -> Blocks.WHITE_STAINED_GLASS.defaultBlockState();
            case TEJA_OSCURA -> Blocks.DEEPSLATE_TILES.defaultBlockState();
            case COJIN -> Blocks.GREEN_CARPET.defaultBlockState();
            case PLAZA -> Blocks.CUT_SANDSTONE.defaultBlockState();
            case PLAZA_BANDA -> Blocks.BROWN_TERRACOTTA.defaultBlockState();
            case POSTE_VERDE -> Blocks.WARPED_FENCE.defaultBlockState();
            case REMATE, PUENTE -> Blocks.SMOOTH_QUARTZ.defaultBlockState();
            case VENTANA -> Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
            case POSTIGO -> Blocks.DARK_PRISMARINE.defaultBlockState();
            case PUERTA, PUERTA_ALTA -> Blocks.SPRUCE_DOOR.defaultBlockState();
            case ESCALERA_MANO -> Blocks.LADDER.defaultBlockState();
            case FLOR_ROJA -> Blocks.POPPY.defaultBlockState();
            case FLOR_AMARILLA -> Blocks.DANDELION.defaultBlockState();
            case FLOR_AZUL -> Blocks.CORNFLOWER.defaultBlockState();
            case TOLDO_ROJO -> Blocks.RED_WOOL.defaultBlockState();
            case TOLDO_AZUL -> Blocks.BLUE_WOOL.defaultBlockState();
            case CHIMENEA -> Blocks.WHITE_TERRACOTTA.defaultBlockState();
            case BANDA -> Blocks.STONE_BRICKS.defaultBlockState();
            case AGUJA -> Blocks.DEEPSLATE_TILES.defaultBlockState();
            case CRISTAL -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            case BARANDA -> Blocks.DIORITE_WALL.defaultBlockState();
            case MUELLE -> Blocks.POLISHED_DIORITE.defaultBlockState();
            case COMPUERTA -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
            case CESPED -> Blocks.GRASS_BLOCK.defaultBlockState();
            case CAMINO -> Blocks.POLISHED_ANDESITE.defaultBlockState();
            case AGUA -> Blocks.WATER.defaultBlockState();
            case TRONCO -> Blocks.OAK_LOG.defaultBlockState();
            case HOJAS, SETO -> Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            case POSTE_ROJO -> Blocks.MANGROVE_FENCE.defaultBlockState();
            case POSTE -> Blocks.DARK_OAK_FENCE.defaultBlockState();
            case FAROL -> Blocks.LANTERN.defaultBlockState();
        };
    }

    private static BlockState cover(PriestellaTerrain.Cover cover, int top) {
        return (switch (cover) {
            case TERRAZA, FONDO -> Blocks.SMOOTH_STONE;
            case PASEO -> Blocks.SMOOTH_QUARTZ;
            case MURALLA -> Blocks.STONE_BRICKS;
            case LECHO -> Blocks.SANDSTONE;
            case PASTO -> top >= PriestellaTerrain.DIKE_TOP - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT;
            case DIQUE, NINGUNA -> Blocks.STONE;
        }).defaultBlockState();
    }

    /** Suelo firme: ni aire, ni fluido, ni vegetacion. */
    private static boolean ground(BlockState s) {
        return s.blocksMotion() && s.getFluidState().isEmpty() && !vegetation(s);
    }

    private static boolean vegetation(BlockState s) {
        return s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(Blocks.BEE_NEST) || s.is(Blocks.CACTUS) || s.is(Blocks.BAMBOO)
            || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM)
            || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON);
    }

    /** Quita solo arboles y hongos gigantes por encima de la franja y del dique. */
    private static void trim(WorldGenLevel level, BlockPos.MutableBlockPos pos, PriestellaSite.Origin origin, ChunkPos chunk) {
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int localX = x - origin.x(), localZ = z - origin.z();
                if (PriestellaTerrain.distance(localX, localZ) > PriestellaTerrain.DIKE) continue;
                PriestellaTerrain.Column c = PriestellaTerrain.column(localX, localZ, 0);
                if (c.kind() == PriestellaTerrain.Kind.NATURAL) continue;
                var built = PriestellaBuild.column(localX, localZ);
                for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > Math.max(c.top(), c.highest()); y--) {
                    int at = y;
                    if (built.stream().anyMatch(s -> at >= s.y0() && at <= s.y1())) continue;   // arboles y setos de la ciudad
                    if (vegetation(level.getBlockState(pos.set(x, y, z)))) set(level, pos, Blocks.AIR.defaultBlockState());
                }
            }
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
