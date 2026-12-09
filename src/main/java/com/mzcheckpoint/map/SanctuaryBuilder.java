package com.mzcheckpoint.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.structure.GardenGateService;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Migration 2 (once per world): builds the pendant chamber pad in the real room of the map. Only the cells of {@link MapSanctuary#cells()} change;
 * their previous blocks are written first to mzcheckpoint/backup_migracion2.txt (one "x y z SNBT" line each). Never runs for worlds without the template marker.
 * UNVERIFIED APIs: NbtUtils#writeBlockState, ServerLevel#getChunk(int,int), Block.UPDATE_CLIENTS.
 */
final class SanctuaryBuilder {
    private SanctuaryBuilder() {}

    static BlockState stateOf(MapSanctuary.Kind k) {
        return switch (k) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case DARK_TILE -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case PILLAR -> Blocks.CHISELED_DEEPSLATE.defaultBlockState();
            case RUNE -> GardenGateService.RUNE.defaultBlockState();
            case GLOWFLOOR -> GardenGateService.GLOWFLOOR.defaultBlockState();
        };
    }

    static void build(MinecraftServer server) throws IOException {
        ServerLevel lv = server.overworld();
        var cells = MapSanctuary.cells();
        for (int cx = (MapSanctuary.GATE_X - 5) >> 4; cx <= (MapSanctuary.GATE_X + 5) >> 4; cx++)
            for (int cz = (MapSanctuary.GATE_Z + 1) >> 4; cz <= (MapSanctuary.GATE_Z + 8) >> 4; cz++) lv.getChunk(cx, cz);
        Path dir = server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint"), backup = dir.resolve("backup_migracion2.txt");
        Files.createDirectories(dir);
        if (!Files.exists(backup)) {                                   // a retry after a crash must not overwrite the true originals
            StringBuilder sb = new StringBuilder();
            for (var c : cells) {
                BlockState old = lv.getBlockState(new BlockPos(c.x(), c.y(), c.z()));
                sb.append(c.x()).append(' ').append(c.y()).append(' ').append(c.z()).append(' ').append(NbtUtils.writeBlockState(old)).append('\n');
            }
            Path tmp = dir.resolve("backup_migracion2.tmp");
            Files.writeString(tmp, sb, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            Files.move(tmp, backup, StandardCopyOption.ATOMIC_MOVE);
        }
        BlockJournal.unrecorded(() -> {                                  // permanent: Return by Death must not undo or redo it
            for (var c : cells) lv.setBlock(new BlockPos(c.x(), c.y(), c.z()), stateOf(c.kind()), Block.UPDATE_CLIENTS);
        });
    }
}
