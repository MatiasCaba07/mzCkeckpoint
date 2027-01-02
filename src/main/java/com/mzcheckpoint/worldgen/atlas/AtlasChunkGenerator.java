package com.mzcheckpoint.worldgen.atlas;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * Terreno propio: cada chunk se escribe a partir del {@link Atlas}, sin ruido vainilla, oceanos ni cuevas al azar (las cuevas son las del atlas). Solo se genera lo que se carga.
 * La decoracion (arboles, plantas, minerales y las features del mod) sigue siendo la de los biomas.
 */
public final class AtlasChunkGenerator extends ChunkGenerator {
    public static final MapCodec<AtlasChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i ->
        i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.source)).apply(i, AtlasChunkGenerator::new));

    private final BiomeSource source;

    public AtlasChunkGenerator(BiomeSource source) {
        super(source);
        if (!(source instanceof AtlasBiomeSource)) throw new IllegalArgumentException("mzcheckpoint:atlas necesita la fuente de biomas mzcheckpoint:atlas");
        this.source = source;
    }

    private Atlas atlas() { return ((AtlasBiomeSource) source).atlas(); }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        Atlas atlas = atlas();
        ChunkPos pos = chunk.getPos();
        Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx++)
            for (int dz = 0; dz < 16; dz++) {
                int x = pos.getMinBlockX() + dx, z = pos.getMinBlockZ() + dz;
                Atlas.Column c = atlas.column(x, z);
                Atlas.Landmark mark = atlas.landmark(x, z);
                for (int y = Atlas.MIN_Y, end = highest(c, mark); y <= end; y++) {
                    BlockState state = block(c, mark, x, y, z);
                    if (state.isAir()) continue;
                    chunk.setBlockState(at.set(x, y, z), state);
                    floor.update(dx, y, dz, state);
                    surface.update(dx, y, dz, state);
                }
            }
        return CompletableFuture.completedFuture(chunk);
    }

    private static BlockState block(Atlas.Column c, Atlas.Landmark mark, int x, int y, int z) {
        if (mark != null && y >= mark.y()) {
            BlockState state = AtlasLandmarks.block(mark, x - mark.x(), y - mark.y(), z - mark.z());
            if (state != null) return state;
        }
        return block(c, x, y, z);
    }

    private static int highest(Atlas.Column c, Atlas.Landmark mark) {
        int y = highest(c);
        return mark == null ? y : Math.max(y, mark.y() + AtlasLandmarks.HEIGHT);
    }

    private static int highest(Atlas.Column c) {
        int y = Math.max(c.top(), c.water());
        if (c.deck() != Atlas.NONE) y = Math.max(y, c.deck() + (c.rail() ? 1 : 0));
        if (c.post()) y = Math.max(y, c.top() + 3);
        return y;
    }

    /** Unica definicion de la columna: la usan la generacion y las consultas sin generar chunks. */
    private static BlockState block(Atlas.Column c, int x, int y, int z) {
        int top = c.top();
        if (y == Atlas.MIN_Y) return Blocks.BEDROCK.defaultBlockState();
        if (c.caveFloor() != Atlas.NONE && y > c.caveFloor() && y <= c.caveRoof() && y <= top) return Blocks.CAVE_AIR.defaultBlockState();
        if (y < 0 && y <= top - 4) return Blocks.DEEPSLATE.defaultBlockState();
        if (y < top - 3) return Blocks.STONE.defaultBlockState();
        if (y < top) return (c.surface() == Atlas.Surface.SAND ? Blocks.SANDSTONE
            : c.surface() == Atlas.Surface.ROCK || c.surface() == Atlas.Surface.SNOW ? Blocks.STONE : Blocks.DIRT).defaultBlockState();
        if (y == top) return (switch (c.surface()) {
            case LAND -> Blocks.GRASS_BLOCK;   // hay terreno seco nivelado en y=61, bajo la cota del agua
            case SAND -> Blocks.SAND;
            case SNOW -> Blocks.SNOW_BLOCK;
            case ROCK -> Blocks.STONE;
            case RIVERBED, BRIDGE -> Blocks.GRAVEL;
            case ROAD_MAIN -> mix(x, z) < 6 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS;
            case ROAD -> mix(x, z) < 4 ? Blocks.GRAVEL : Blocks.DIRT_PATH;
            case TRAIL -> mix(x, z) < 5 ? Blocks.MOSS_BLOCK : Blocks.COARSE_DIRT;
        }).defaultBlockState();
        if (c.deck() != Atlas.NONE) {
            if (y == c.deck()) return Blocks.STONE_BRICKS.defaultBlockState();
            if (c.rail() && y == c.deck() + 1) return Blocks.STONE_BRICKS.defaultBlockState();   // pretil macizo: sin conexiones que calcular
            // pilares en una rejilla fija; el resto queda libre bajo el tablero
            if (y < c.deck() && Math.floorMod(x, 8) < 2 && Math.floorMod(z, 8) < 2) return Blocks.STONE_BRICKS.defaultBlockState();
        }
        if (c.post() && y <= top + 3) return (y == top + 3 ? Blocks.LANTERN : Blocks.COBBLESTONE_WALL).defaultBlockState();
        return c.water() != Atlas.NONE && y <= c.water() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    private static int mix(int x, int z) {
        long v = x * 341873128712L + z * 132897987541L;
        return (int) Math.floorMod(v ^ (v >>> 17), 16L);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        Atlas.Column c = atlas().column(x, z);
        Atlas.Landmark mark = atlas().landmark(x, z);
        for (int y = highest(c, mark); y >= Atlas.MIN_Y; y--)
            if (type.isOpaque().test(block(c, mark, x, y, z))) return y + 1;
        return Atlas.MIN_Y;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        Atlas.Column c = atlas().column(x, z);
        Atlas.Landmark mark = atlas().landmark(x, z);
        BlockState[] states = new BlockState[highest(c, mark) - Atlas.MIN_Y + 1];
        for (int i = 0; i < states.length; i++) states[i] = block(c, mark, x, Atlas.MIN_Y + i, z);
        return new NoiseColumn(Atlas.MIN_Y, states);
    }

    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {}
    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        ChunkPos pos = region.getCenter();
        Holder<Biome> biome = region.getBiome(pos.getWorldPosition().atY(region.getMaxY()));
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(RandomSupport.generateUniqueSeed()));
        random.setDecorationSeed(region.getSeed(), pos.getMinBlockX(), pos.getMinBlockZ());
        NaturalSpawner.spawnMobsForChunkGeneration(region, biome, pos, random);
    }

    @Override public int getGenDepth() { return Atlas.HEIGHT; }
    @Override public int getSeaLevel() { return Atlas.WATER_TOP + 1; }
    @Override public int getMinY() { return Atlas.MIN_Y; }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
        lines.add("ZeroCheckpoint atlas " + ((AtlasBiomeSource) source).atlasName() + ": " + atlas().biome(pos.getX(), pos.getZ()));
    }
}
