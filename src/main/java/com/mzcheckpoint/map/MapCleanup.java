package com.mzcheckpoint.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import com.mzcheckpoint.BlockJournal;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Migration 3 (once per world, resumable): (1) removes the block statue of the whale of the original map, identified by measurement: every non air block at
 * Y >= 206 inside X 109..335, Z -1350..-1111 (46,424 blocks; they are white/pink/red wool, red terracotta, quartz, glass...), EXCEPT the Great Tree (oak_wood / oak leaves);
 * each removed block is first written to mzcheckpoint/backup_migracion3_ballena.txt ("x y z SNBT"); (2) turns the command blocks of the map off with the game rule
 * (their original commands teleported players across the map and are not part of ZeroCheckpoint). Two chunks every 2 ticks, progress in mzcheckpoint/cleanup3.txt;
 * the world version 3 is written only when everything is done. Nothing outside that box is touched. Return by Death never undoes it (BlockJournal.unrecorded).
 * UNVERIFIED: the game rule names (1.21.11 renamed rules to snake_case), ServerLevel#getMaxY, NbtUtils#writeBlockState.
 */
final class MapCleanup {
    private MapCleanup() {}

    static final int X0 = 109, X1 = 335, Z0 = -1350, Z1 = -1111, Y0 = 206;
    private static final int CX0 = X0 >> 4, CX1 = X1 >> 4, CZ0 = Z0 >> 4, CZ1 = Z1 >> 4, W = CX1 - CX0 + 1, TOTAL = W * (CZ1 - CZ0 + 1);
    private static int next = -1;                       // next chunk index; -1 = idle
    private static Path progress, backup;

    static void stop() { next = -1; }

    static void start(MinecraftServer s) {
        Path d = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint");
        progress = d.resolve("cleanup3.txt"); backup = d.resolve("backup_migracion3_ballena.txt");
        try {
            Files.createDirectories(d);
            next = Files.isRegularFile(progress) ? Integer.parseInt(Files.readString(progress).trim()) : 0;
        } catch (IOException | NumberFormatException e) { next = 0; }                 // clearing is idempotent: starting over is safe
        for (String rule : new String[] {"command_blocks_work", "commandBlocksEnabled"})   // only the name of this version is accepted; the other one just fails
            try { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "gamerule " + rule + " false"); } catch (Throwable ignored) { }
        System.out.println("[mzcheckpoint] limpieza del mapa (ballena de bloques): desde el chunk " + next + " de " + TOTAL);
    }

    static void tick(MinecraftServer s) throws IOException {
        if (next < 0 || s.getTickCount() % 2 != 0) return;
        ServerLevel lv = s.overworld();
        for (int n = 0; n < 2 && next < TOTAL; n++, next++) clearChunk(lv, CX0 + next % W, CZ0 + next / W);
        if (next >= TOTAL) {
            next = -1;
            Files.deleteIfExists(progress);
            RezeroMap.writeVersion(s, 3);
        } else if (next % 16 == 0) Files.writeString(progress, Integer.toString(next));
    }

    /** Every block id measured inside the statue box (X109..335, Z-1350..-1111, Y>=206) of the real map, except air and oak_leaves (the tree crown). */
    public static final java.util.Set<Block> STATUE = java.util.Set.of(
        Blocks.WHITE_WOOL, Blocks.RED_TERRACOTTA, Blocks.PINK_WOOL, Blocks.RED_WOOL, Blocks.MAGENTA_STAINED_GLASS, Blocks.WALL_TORCH, Blocks.SMOOTH_QUARTZ,
        Blocks.LIGHT_GRAY_WOOL, Blocks.RED_CONCRETE, Blocks.RED_CONCRETE_POWDER, Blocks.SMOOTH_QUARTZ_SLAB, Blocks.YELLOW_WOOL, Blocks.BONE_BLOCK, Blocks.NETHERRACK,
        Blocks.QUARTZ_STAIRS, Blocks.RED_STAINED_GLASS, Blocks.STONE, Blocks.RED_STAINED_GLASS_PANE, Blocks.TORCH, Blocks.STONE_SLAB, Blocks.SMOOTH_QUARTZ_STAIRS,
        Blocks.DIORITE_WALL, Blocks.RED_GLAZED_TERRACOTTA, Blocks.RED_CARPET, Blocks.PRISMARINE_WALL, Blocks.BLACK_WOOL, Blocks.STONE_STAIRS);

    /** Backup first, removal after: a crash in between loses nothing (and a repeat finds the blocks still there). */
    private static void clearChunk(ServerLevel lv, int cx, int cz) throws IOException {
        lv.getChunk(cx, cz);
        StringBuilder sb = new StringBuilder();
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        for (int x = Math.max(X0, cx << 4); x <= Math.min(X1, (cx << 4) + 15); x++)
            for (int z = Math.max(Z0, cz << 4); z <= Math.min(Z1, (cz << 4) + 15); z++)
                for (int y = Y0; y <= lv.getMaxY(); y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState st = lv.getBlockState(p);
                    if (!STATUE.contains(st.getBlock())) continue;   // whitelist measured on the real map: air, the Great Tree and anything else stay untouched
                    sb.append(x).append(' ').append(y).append(' ').append(z).append(' ').append(NbtUtils.writeBlockState(st)).append('\n');
                    found.add(p);
                }
        if (found.isEmpty()) return;
        Files.writeString(backup, sb, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockJournal.unrecorded(() -> { for (BlockPos p : found) lv.setBlock(p, air, Block.UPDATE_CLIENTS); });
    }
}
