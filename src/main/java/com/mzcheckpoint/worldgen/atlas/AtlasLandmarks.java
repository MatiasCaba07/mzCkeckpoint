package com.mzcheckpoint.worldgen.atlas;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bloques de las construcciones propias del atlas (coordenadas relativas al centro del piso). Son formas provisionales hechas
 * con bloques vainilla: el arte definitivo puede reemplazarlas aqui sin tocar posiciones ni caminos.
 */
final class AtlasLandmarks {
    private AtlasLandmarks() {}
    static final int HEIGHT = 8;

    /** null: la columna se genera como siempre. */
    static BlockState block(Atlas.Landmark mark, int x, int y, int z) {
        return mark.kind().equals("umbral") ? umbral(x, y, z) : posta(x, y, z);
    }

    private static BlockState posta(int x, int y, int z) {
        if (y == 0) return Blocks.STONE_BRICKS.defaultBlockState();
        if (y == 4) return Blocks.SPRUCE_PLANKS.defaultBlockState();
        if (y > 4) return null;
        if (Math.abs(x) == 3 && Math.abs(z) == 3) return Blocks.SPRUCE_LOG.defaultBlockState();
        if (x == 0 && z == 0) return y == 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : y == 3 ? Blocks.SEA_LANTERN.defaultBlockState() : null;
        return null;
    }

    private static BlockState umbral(int x, int y, int z) {
        int ax = Math.abs(x), az = Math.abs(z);
        if (y == 0) return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        if (y == 7) return Blocks.DEEPSLATE_TILES.defaultBlockState();
        if (y > 7) return null;
        if (ax == 7 || az == 7) {
            if (z == 7 && ax <= 1 && y <= 3) return Blocks.AIR.defaultBlockState();   // puerta sur
            return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        }
        if (ax == 5 && az == 5) return (y == 4 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        if (y == 1) {
            if (az == 2 && ax <= 1) return frame(z < 0 ? Direction.SOUTH : Direction.NORTH);   // los marcos miran hacia dentro
            if (ax == 2 && az <= 1) return frame(x < 0 ? Direction.EAST : Direction.WEST);
        }
        return Blocks.AIR.defaultBlockState();
    }

    private static BlockState frame(Direction facing) {
        return Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, facing);
    }
}
