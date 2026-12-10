package com.mzcheckpoint.map;

import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.structure.GardenGateService;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * What the old integration did to the real room of the Sanctuary (SanctuaryRoom migration 4 + SanctuaryBuilder migration 2), done at generation time for a RezeroMap world,
 * only inside {@code box} (the chunk being decorated) and only where the room is: removes old mechanisms and glow lichen, restyles the stone family to dark deepslate,
 * adds the soul-lantern pilasters and writes the pendant pad of {@link MapSanctuary}. The same rules and functions as the template worlds; idempotent.
 */
public final class SanctuaryGen {
    private SanctuaryGen() {}

    public static void apply(WorldGenLevel lv, BoundingBox box) {
        int x0 = Math.max(box.minX(), SanctuaryRoom.MX0), x1 = Math.min(box.maxX(), SanctuaryRoom.MX1);
        int z0 = Math.max(box.minZ(), SanctuaryRoom.MZ0), z1 = Math.min(box.maxZ(), SanctuaryRoom.MZ1);
        if (x0 > x1 || z0 > z1) return;                                   // the room is not in this chunk
        int y0 = Math.max(box.minY(), SanctuaryRoom.MY0), y1 = Math.min(box.maxY(), SanctuaryRoom.MY1);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = y0; y <= y1; y++) {
            p.set(x, y, z);
            BlockState s = lv.getBlockState(p);
            if (SanctuaryRoom.isMechanism(s)) { lv.setBlock(p, air, Block.UPDATE_CLIENTS); continue; }
            if (x < SanctuaryRoom.X0 || x > SanctuaryRoom.X1 || z < SanctuaryRoom.Z0 || z > SanctuaryRoom.Z1 || y < SanctuaryRoom.Y0 || y > SanctuaryRoom.Y1
                || SanctuaryRoom.doorway(x, y, z) || MapSanctuary.kindAt(x, y, z) != null) continue;
            if (s.is(Blocks.GLOW_LICHEN)) { lv.setBlock(p, air, Block.UPDATE_CLIENTS); continue; }
            BlockState n = SanctuaryRoom.restyle(s, x, y, z);
            if (n != null) lv.setBlock(p, n, Block.UPDATE_CLIENTS);
        }
        for (BlockPos f : pilasters(lv, box)) {                           // 3 high chiseled pilaster + soul lantern on top
            for (int k = 0; k < 3; k++) lv.setBlock(f.above(k), Blocks.CHISELED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
            lv.setBlock(f.above(3), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (MapSanctuary.Cell c : MapSanctuary.cells()) {                // the pendant pad (the lit place), last so nothing above overrides it
            p.set(c.x(), c.y(), c.z());
            if (box.isInside(p)) lv.setBlock(p, SanctuaryBuilder.stateOf(c.kind()), Block.UPDATE_CLIENTS);
        }
    }

    /** Same cells as SanctuaryRoom.pilasters, restricted to this chunk. */
    private static List<BlockPos> pilasters(WorldGenLevel lv, BoundingBox box) {
        int X0 = SanctuaryRoom.X0, X1 = SanctuaryRoom.X1, Z0 = SanctuaryRoom.Z0, Z1 = SanctuaryRoom.Z1, fy = SanctuaryRoom.Y0 + 1;
        List<BlockPos> out = new ArrayList<>();
        int[] zs = {Z0 + 2, Z0 + 4, Z1 - 4, Z1 - 2}, xs = {X0 + 2, X0 + 6, X0 + 10, X0 + 14};
        for (int z : zs) { out.add(new BlockPos(X0 + 1, fy, z)); out.add(new BlockPos(X1 - 1, fy, z)); }
        for (int x : xs) { out.add(new BlockPos(x, fy, Z0 + 1)); out.add(new BlockPos(x, fy, Z1 - 1)); }
        out.removeIf(f -> !box.isInside(f) || MapSanctuary.kindAt(f.getX(), f.getY(), f.getZ()) != null || !lv.getBlockState(f.below()).isSolid()
            || !lv.getBlockState(f).isAir() || !lv.getBlockState(f.above()).isAir() || !lv.getBlockState(f.above(2)).isAir() || !lv.getBlockState(f.above(3)).isAir());
        return out;
    }
}
