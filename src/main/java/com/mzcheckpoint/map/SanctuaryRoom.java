package com.mzcheckpoint.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.BlockJournal;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.LevelResource;

/**
 * One-time room pass for the real Sanctuary teleport room (marker mzcheckpoint/sala_migracion4.done, backup mzcheckpoint/backup_migracion4_sala.txt "x y z SNBT"):
 *  (1) removes the OLD mechanisms found by scanning the real map (X -540..-420, Z -1200..-1100: exactly 1 command block, 2 tripwire, 6 tripwire hooks, no other redstone);
 *      the mod's own systems (GardenGateService, TombDoor, SanctuaryDoor) do not use any of them;
 *  (2) dark restyle of the WHOLE room: floor, walls and ceiling stone / stone bricks / mossy / cobble (and their stairs and slabs, same orientation) become deepslate,
 *      bright glow lichen is removed, soul-lantern pilasters line the walls. The pendant pad (MapSanctuary), the doorways and every block that is not in the stone family are never touched.
 * Return by Death never undoes it (BlockJournal.unrecorded).
 */
final class SanctuaryRoom {
    private SanctuaryRoom() {}
    private static final int BX0 = -493, BX1 = -476, BZ0 = -1155, BZ1 = -1138, BY0 = 80, BY1 = 90, BMX0 = -496, BMX1 = -472, BMZ0 = -1158, BMZ1 = -1135, BMY0 = 78, BMY1 = 93;
    /** World coordinates (map's own unless {@link #shift}ed by MapFrame). */
    static volatile int X0 = BX0, X1 = BX1, Z0 = BZ0, Z1 = BZ1, Y0 = BY0, Y1 = BY1;     // room shell incl. walls (interior X -492..-477, Z -1154..-1139)
    static volatile int MX0 = BMX0, MX1 = BMX1, MZ0 = BMZ0, MZ1 = BMZ1, MY0 = BMY0, MY1 = BMY1;   // box searched for the old mechanisms

    static synchronized void shift(int dx, int dy, int dz) {
        X0 = BX0 + dx; X1 = BX1 + dx; Z0 = BZ0 + dz; Z1 = BZ1 + dz; Y0 = BY0 + dy; Y1 = BY1 + dy;
        MX0 = BMX0 + dx; MX1 = BMX1 + dx; MZ0 = BMZ0 + dz; MZ1 = BMZ1 + dz; MY0 = BMY0 + dy; MY1 = BMY1 + dy;
    }

    static boolean isMechanism(BlockState s) {
        return s.is(Blocks.COMMAND_BLOCK) || s.is(Blocks.CHAIN_COMMAND_BLOCK) || s.is(Blocks.REPEATING_COMMAND_BLOCK) || s.is(Blocks.TRIPWIRE) || s.is(Blocks.TRIPWIRE_HOOK)
            || s.is(Blocks.REDSTONE_WIRE) || s.is(Blocks.REPEATER) || s.is(Blocks.COMPARATOR) || s.is(Blocks.LEVER) || s.is(Blocks.REDSTONE_TORCH) || s.is(Blocks.REDSTONE_WALL_TORCH)
            || s.is(Blocks.STONE_PRESSURE_PLATE) || s.is(Blocks.OAK_PRESSURE_PLATE) || s.is(Blocks.STONE_BUTTON) || s.is(Blocks.OAK_BUTTON) || s.is(Blocks.PISTON) || s.is(Blocks.STICKY_PISTON)
            || s.is(Blocks.OBSERVER) || s.is(Blocks.DISPENSER) || s.is(Blocks.DROPPER) || s.is(Blocks.REDSTONE_LAMP) || s.is(Blocks.TARGET);
    }

    /** Pure mapping: replacement block for a stone-family block at (x,y,z), or null to leave it. Keeps stairs / slab properties. */
    static BlockState restyle(BlockState s, int x, int y, int z) {
        int h = Math.floorMod((x * 73856093) ^ (y * 19349663) ^ (z * 83492791), 100);
        if (s.is(Blocks.STONE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.STONE_BRICKS) || s.is(Blocks.MOSSY_STONE_BRICKS) || s.is(Blocks.CRACKED_STONE_BRICKS)) {
            Block b = y == Y0 ? (h < 55 ? Blocks.DEEPSLATE_TILES : h < 80 ? Blocks.POLISHED_DEEPSLATE : Blocks.CRACKED_DEEPSLATE_TILES)
                : (h < 60 ? Blocks.DEEPSLATE_BRICKS : h < 85 ? Blocks.DEEPSLATE_TILES : Blocks.CRACKED_DEEPSLATE_BRICKS);
            return b.defaultBlockState();
        }
        if (s.is(Blocks.STONE_BRICK_STAIRS) || s.is(Blocks.MOSSY_STONE_BRICK_STAIRS) || s.is(Blocks.STONE_STAIRS) || s.is(Blocks.COBBLESTONE_STAIRS) || s.is(Blocks.MOSSY_COBBLESTONE_STAIRS)) return carry(s, Blocks.DEEPSLATE_BRICK_STAIRS);
        if (s.is(Blocks.STONE_BRICK_SLAB) || s.is(Blocks.MOSSY_STONE_BRICK_SLAB) || s.is(Blocks.STONE_SLAB) || s.is(Blocks.COBBLESTONE_SLAB) || s.is(Blocks.MOSSY_COBBLESTONE_SLAB)) return carry(s, Blocks.DEEPSLATE_BRICK_SLAB);
        return null;
    }

    private static BlockState carry(BlockState from, Block to) {
        BlockState r = to.defaultBlockState();
        for (Property<?> p : from.getProperties()) r = copy(r, from, p);
        return r;
    }
    private static <T extends Comparable<T>> BlockState copy(BlockState r, BlockState from, Property<T> p) { return r.hasProperty(p) ? r.setValue(p, from.getValue(p)) : r; }

    static boolean doorway(int x, int y, int z) { return (x == X0 || x == X1) && z >= Z0 + 7 && z <= Z0 + 10 && y >= Y0 + 1 && y <= Y0 + 4; }

    static void runOnce(MinecraftServer server) throws IOException {
        Path dir = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint"), done = dir.resolve("sala_migracion4.done"), backup = dir.resolve("backup_migracion4_sala.txt");
        if (Files.exists(done)) return;
        ServerLevel lv = server.overworld();
        for (int cx = MX0 >> 4; cx <= MX1 >> 4; cx++) for (int cz = MZ0 >> 4; cz <= MZ1 >> 4; cz++) lv.getChunk(cx, cz);
        List<BlockPos> remove = new ArrayList<>(), style = new ArrayList<>(); List<BlockState> to = new ArrayList<>();
        for (int x = MX0; x <= MX1; x++) for (int z = MZ0; z <= MZ1; z++) for (int y = MY0; y <= MY1; y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = lv.getBlockState(p);
            if (isMechanism(s)) { remove.add(p); continue; }
            if (x < X0 || x > X1 || z < Z0 || z > Z1 || y < Y0 || y > Y1 || doorway(x, y, z) || MapSanctuary.kindAt(x, y, z) != null) continue;
            if (s.is(Blocks.GLOW_LICHEN)) { remove.add(p); continue; }
            BlockState n = restyle(s, x, y, z);
            if (n != null) { style.add(p); to.add(n); }
        }
        List<BlockPos> pil = pilasters(lv);
        StringBuilder sb = new StringBuilder();
        for (BlockPos p : remove) sb.append(p.getX()).append(' ').append(p.getY()).append(' ').append(p.getZ()).append(' ').append(NbtUtils.writeBlockState(lv.getBlockState(p))).append('\n');
        for (BlockPos p : style) sb.append(p.getX()).append(' ').append(p.getY()).append(' ').append(p.getZ()).append(' ').append(NbtUtils.writeBlockState(lv.getBlockState(p))).append('\n');
        for (BlockPos p : pil) sb.append(p.getX()).append(' ').append(p.getY()).append(' ').append(p.getZ()).append(' ').append(NbtUtils.writeBlockState(lv.getBlockState(p))).append('\n');
        Files.createDirectories(dir);
        if (!Files.exists(backup)) { Path tmp = dir.resolve("backup_migracion4_sala.tmp"); Files.writeString(tmp, sb); Files.move(tmp, backup, StandardCopyOption.ATOMIC_MOVE); }
        BlockJournal.unrecorded(() -> {
            BlockState air = Blocks.AIR.defaultBlockState();
            for (BlockPos p : remove) lv.setBlock(p, air, Block.UPDATE_CLIENTS);
            for (int i = 0; i < style.size(); i++) lv.setBlock(style.get(i), to.get(i), Block.UPDATE_CLIENTS);
            for (BlockPos p : pil) {                                                       // 3 high chiseled pilaster + soul lantern on top
                for (int k = 0; k < 3; k++) lv.setBlock(p.above(k), Blocks.CHISELED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
                lv.setBlock(p.above(3), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
        Files.writeString(done, remove.size() + " mecanismos/liquen, " + style.size() + " bloques, " + pil.size() + " pilares\n");
        System.out.println("[mzcheckpoint] sala del Santuario: " + remove.size() + " retirados, " + style.size() + " reestilizados, " + pil.size() + " pilares");
    }

    /** Pilaster feet (Y81): interior cells next to the walls with 4 free cells above, away from the doorways and the pad. */
    private static List<BlockPos> pilasters(ServerLevel lv) {
        List<BlockPos> out = new ArrayList<>();
        int[] zs = {Z0 + 2, Z0 + 4, Z1 - 4, Z1 - 2}, xs = {X0 + 2, X0 + 6, X0 + 10, X0 + 14};
        for (int z : zs) { out.add(new BlockPos(X0 + 1, Y0 + 1, z)); out.add(new BlockPos(X1 - 1, Y0 + 1, z)); }
        for (int x : xs) { out.add(new BlockPos(x, Y0 + 1, Z0 + 1)); out.add(new BlockPos(x, Y0 + 1, Z1 - 1)); }
        out.removeIf(p -> MapSanctuary.kindAt(p.getX(), p.getY(), p.getZ()) != null || !lv.getBlockState(p.below()).isSolid()
            || !lv.getBlockState(p).isAir() || !lv.getBlockState(p.above()).isAir() || !lv.getBlockState(p.above(2)).isAir() || !lv.getBlockState(p.above(3)).isAir());
        return out;
    }
}
