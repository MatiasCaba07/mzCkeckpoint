package com.mzcheckpoint.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.lifaus.LifausData;
import com.mzcheckpoint.lifaus.LifausService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Fall of the REAL Great Tree of the map (Whale final phase API: {@link #start}). State is {@link LifausService#beginFall()} / {@link LifausService#completeFall()}
 * (persistent, FALLEN is final and writes fallen.flag), so the tree can never come back or be rebuilt. The tree collapses from the crown down, one layer every
 * {@link #LAYER_TICKS} ticks, removing ONLY blocks proven to belong to the tree ({@link TreeManifest}: positions of the original map connected to the trunk, wood above the stump only), without drops or neighbour updates.
 * Progress (next layer) is stored in mzcheckpoint/lifaus/mapfall.txt every few layers and resumed after a restart. Not a toppling animation (that needs a block snapshot): a controlled collapse.
 * UNVERIFIED APIs: ServerLevel#setChunkForced(int,int,boolean), ServerLevel#getChunk(int,int), ServerLevel#sendParticles, SoundEvents.WOOD_BREAK, Block.UPDATE_CLIENTS, Commands.hasPermission.
 */
public final class MapTreeFall implements ModInitializer {
    static final int LAYER_TICKS = 2, SAVE_EVERY = 8;
    private static int nextY = Integer.MIN_VALUE;           // next layer to clear (descending); MIN_VALUE = idle
    private static boolean resumeChecked, pendingReplica;
    private static int restoreY = Integer.MIN_VALUE;       // /zerowhale reset: next layer to rebuild (ascending); MIN_VALUE = idle
    private static Path file;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { file = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("lifaus").resolve("mapfall.txt"); nextY = Integer.MIN_VALUE; resumeChecked = false; });
        TreeFallVisual.registerPurge();
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { try { TreeFallVisual.clear(s); } catch (Throwable t) { } try { if (nextY != Integer.MIN_VALUE) { save(); force(s.overworld(), false); } } catch (Throwable t) { System.out.println("[mzcheckpoint] caida del arbol (parada): " + t); } });   // forced chunks are saved with the world: release them; the fall resumes (and re-forces) on the next start
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { nextY = Integer.MIN_VALUE; resumeChecked = false; file = null; });
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { FinaleReplica.tick(s); TreeFallVisual.tick(s); tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] caida del arbol: " + t); } });
        CommandRegistrationCallback.EVENT.register((d, r, e) -> d.register(Commands.literal("zeromap")
            .requires(RezeroMap::admin)
            .then(Commands.literal("arbol")
                .then(Commands.literal("caer").executes(ctx -> {
                    boolean ok = start(ctx.getSource().getServer());
                    if (ok) ctx.getSource().sendSuccess(() -> Component.literal("El Gran Arbol empieza a caer."), true);
                    else ctx.getSource().sendFailure(Component.literal("No se puede: mundo sin mapa, el arbol ya cae o ya cayo."));
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("estado").executes(ctx -> {
                    LifausData dd = LifausService.data();
                    ctx.getSource().sendSuccess(() -> Component.literal("Gran Arbol del mapa: " + (dd == null ? "sin datos" : dd.state() + (nextY == Integer.MIN_VALUE ? "" : ", capa " + nextY))), false);
                    return 1;
                })))));
    }

    /** 1.0 = crown still intact, 0.0 = fall finished (for the whale health drain); 1.0 when idle. */
    public static double remainingFraction() { if (TreeFallVisual.active()) return TreeFallVisual.uprightFraction(); return nextY == Integer.MIN_VALUE ? 1.0 : Math.max(0.0, Math.min(1.0, (nextY - MapTree.STUMP_TOP_Y) / (double) (MapTree.Y1 - MapTree.STUMP_TOP_Y))); }
    /** True when the manifest of the tree's blocks is present and valid (otherwise the fall refuses to start). */
    public static boolean available() { return TreeManifest.get() != null; }
    public static boolean isFalling() { return nextY != Integer.MIN_VALUE; }
    /** True while the tilting copy is still in the air (the whale must not die before it lands). */
    public static boolean treeInAir() { return TreeFallVisual.tilting(); }
    public static boolean isRestoring() { return restoreY != Integer.MIN_VALUE; }

    /**
     * Admin reset: rebuilds the tree from the manifest, one layer per LAYER_TICKS, ONLY into air cells (nothing else is ever overwritten, no buildings touched).
     * The manifest stores positions only (not block axis): wood is placed as oak_wood (all six faces are bark, so the look is the same) and leaves as persistent oak_leaves.
     * Idempotent: running it again on a standing tree places nothing. Not persisted across a restart (run the reset again).
     */
    public static boolean restore(MinecraftServer s) {
        if (!RezeroMap.active() || isFalling() || isRestoring() || TreeManifest.get() == null) return false;
        TreeFallVisual.clear(s);
        FinaleReplica.remove(s);                           // the felled tree + corpse go first (exactly the recorded blocks)
        restoreY = MapTree.Y0;
        force(s.overworld(), true);
        return true;
    }

    private static void restoreTick(MinecraftServer s) {
        ServerLevel lv = s.overworld(); TreeManifest man = TreeManifest.get(); int y = restoreY;
        if (man == null) { restoreY = Integer.MIN_VALUE; force(lv, false); return; }
        for (int cx = MapTree.X0 >> 4; cx <= MapTree.X1 >> 4; cx++) for (int cz = MapTree.Z0 >> 4; cz <= MapTree.Z1 >> 4; cz++) lv.getChunk(cx, cz);
        BlockState wood = Blocks.OAK_WOOD.defaultBlockState(), leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        BlockJournal.unrecorded(() -> {
            for (int x = MapTree.X0; x <= MapTree.X1; x++) for (int z = MapTree.Z0; z <= MapTree.Z1; z++) {
                boolean w = man.isWood(x, y, z), l = !w && man.isLeaf(x, y, z);
                if (!w && !l) continue;
                BlockPos p = new BlockPos(x, y, z);
                if (lv.getBlockState(p).isAir()) lv.setBlock(p, w ? wood : leaf, Block.UPDATE_CLIENTS);
            }
        });
        if (y >= MapTree.Y1) { restoreY = Integer.MIN_VALUE; force(lv, false); System.out.println("[mzcheckpoint] Gran Arbol: restaurado (reset del encuentro)"); }
        else restoreY = y + 1;
    }

    /** Whale final phase / admin: starts the fall. False if this is not a map world, the tree is already falling or fallen. */
    public static boolean start(MinecraftServer s) { return start(s, 1, 0); }

    /** @param dirX,dirZ horizontal direction the visible tree tilts towards (the whale); the real blocks come out layer by layer either way. */
    public static boolean start(MinecraftServer s, double dirX, double dirZ) {
        if (!RezeroMap.active() || file == null || isFalling() || TreeManifest.get() == null || !LifausService.beginFall()) return false;     // no valid manifest = nothing may be removed
        nextY = MapTree.Y1;
        resumeChecked = true;
        TreeFallVisual.begin(s, dirX, dirZ);                          // the visible, tilting copy of the tree (temporary display entities; the real blocks go as before)
        force(s.overworld(), true);
        save();
        return true;
    }

    private static void tick(MinecraftServer s) {
        if (!RezeroMap.active() || file == null) return;
        if (restoreY != Integer.MIN_VALUE && s.getTickCount() % LAYER_TICKS == 0) { restoreTick(s); return; }
        if (!resumeChecked) {                                   // after a restart in the middle of the fall (LifausService keeps FALLING in map worlds)
            LifausData d = LifausService.data();
            if (d == null) return;
            resumeChecked = true;
            if (d.state() != LifausData.State.FALLING) force(s.overworld(), false);   // leftover from a crash after the fall ended
            if (d.state() == LifausData.State.FALLING) {
                TreeFallVisual.clear(s);                  // a restart in the middle of the fall: stale ghosts out, the real collapse simply continues
                nextY = readProgress();
                force(s.overworld(), true);
                System.out.println("[mzcheckpoint] Gran Arbol: se reanuda la caida desde la capa " + nextY);
            }
        }
        if (pendingReplica && !TreeFallVisual.tilting()) { pendingReplica = false; FinaleReplica.start(s); }
        if (nextY == Integer.MIN_VALUE) return;
        if (TreeFallVisual.spawning()) return;                       // the tilting copy is being built over the real tree: the real blocks go once it is complete
        boolean ghost = TreeFallVisual.active();

        for (int rep = ghost ? 10 : 4; rep > 0 && nextY != Integer.MIN_VALUE; rep--) layerStep(s);
    }

    private static void layerStep(MinecraftServer s) {
        ServerLevel lv = s.overworld();
        int y = nextY;
        TreeManifest man = TreeManifest.get();
        if (man == null) { nextY = Integer.MIN_VALUE; force(lv, false); System.out.println("[mzcheckpoint] Gran Arbol: sin manifiesto valido, la caida se detiene sin borrar nada"); return; }
        BlockJournal.unrecorded(() -> clearLayer(lv, y, man));
        { java.util.Random r = new java.util.Random(y * 7919L);                      // the tree blows up: chained blasts through the whole crown, top to bottom
            double ex = MapTree.AXIS_X + 0.5 + (r.nextDouble() - 0.5) * 70, ez = MapTree.AXIS_Z + 0.5 + (r.nextDouble() - 0.5) * 70;
            lv.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, true, true, ex, y, ez, 1, 0, 0, 0, 0);
            lv.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, true, true, ex, y, ez, 30, 6, 4, 6, 0.08);
            lv.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, true, true, ex, y, ez, 20, 8, 5, 8, 0.05);
            if (y % 3 == 0) lv.playSound(null, new BlockPos((int) ex, y, (int) ez), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 14.0F, 0.6F + r.nextFloat() * 0.3F); }
        if (y - 1 < MapTree.Y0) {
            nextY = Integer.MIN_VALUE;
            force(lv, false);
            try { Files.deleteIfExists(file); } catch (IOException e) { System.out.println("[mzcheckpoint] mapfall.txt: " + e); }
            sweepResidue(lv);                             // log of the user's game: 282 tree blocks stayed standing over the stump (the 'small tree'): the manifest pass missed them
            logResidue(lv);                               // diagnostic: anything of the tree still standing above the stump (a "small tree" left behind would show here)
            System.out.println("[mzcheckpoint] Gran Arbol: caida completa=" + LifausService.completeFall());
            pendingReplica = true;                         // felled tree + corpse are built once the tilting copy has landed (tick)
        } else {
            nextY = y - 1;
            if (y % SAVE_EVERY == 0) save();
        }
    }

    /** Removes the tree's own block types (oak wood, oak / dark oak leaves) still standing over the stump inside the tree's footprint after the manifest pass. Nothing else is touched. */
    private static void sweepResidue(ServerLevel lv) {
        int n = 0;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = MapTree.X0; x <= MapTree.X1; x++) for (int z = MapTree.Z0; z <= MapTree.Z1; z++) {
            if (!lv.hasChunk(x >> 4, z >> 4)) continue;
            for (int y = MapTree.STUMP_TOP_Y + 1; y <= MapTree.Y1; y++) {
                BlockState st = lv.getBlockState(q.set(x, y, z));
                if (st.is(Blocks.OAK_WOOD) || st.is(Blocks.OAK_LEAVES) || st.is(Blocks.DARK_OAK_LEAVES)) { lv.setBlock(q, air, Block.UPDATE_CLIENTS); n++; }
            }
        }
        System.out.println("[mzcheckpoint] Gran Arbol: barrido final, bloques del arbol retirados: " + n);
    }

    private static void logResidue(ServerLevel lv) {
        int n = 0, x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y0 = Integer.MAX_VALUE, y1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int x = MapTree.X0; x <= MapTree.X1; x++) for (int z = MapTree.Z0; z <= MapTree.Z1; z++) {
            if (!lv.hasChunk(x >> 4, z >> 4)) continue;
            for (int y = MapTree.STUMP_TOP_Y + 1; y <= MapTree.Y1; y++) {
                BlockState st = lv.getBlockState(q.set(x, y, z));
                if (st.is(Blocks.OAK_WOOD) || st.is(Blocks.OAK_LEAVES) || st.is(Blocks.DARK_OAK_LEAVES)) { n++; x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); z0 = Math.min(z0, z); z1 = Math.max(z1, z); }
            }
        }
        System.out.println("[mzcheckpoint] Gran Arbol: restos de madera/hojas sobre el tocon tras la caida: " + n + (n > 0 ? " en x " + x0 + ".." + x1 + ", y " + y0 + ".." + y1 + ", z " + z0 + ".." + z1 : ""));
    }

    private static void clearLayer(ServerLevel lv, int y, TreeManifest man) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int cx = MapTree.X0 >> 4; cx <= MapTree.X1 >> 4; cx++) for (int cz = MapTree.Z0 >> 4; cz <= MapTree.Z1 >> 4; cz++) lv.getChunk(cx, cz);   // loaded (and saved afterwards by the game); the fall is permanent
        int[] n = {0};
        man.clearLayer(new TreeManifest.Grid() {
            @Override public String blockAt(int x, int yy, int z) {
                BlockState st = lv.getBlockState(new BlockPos(x, yy, z));
                if (st.isAir()) return null;
                if (st.is(Blocks.OAK_WOOD)) return "minecraft:oak_wood";
                if (st.is(Blocks.OAK_LEAVES)) return "minecraft:oak_leaves";
                if (st.is(Blocks.DARK_OAK_LEAVES)) return "minecraft:dark_oak_leaves";
                return null;                                   // any other block is never looked at again
            }
            @Override public void clear(int x, int yy, int z) {
                BlockState was = lv.getBlockState(new BlockPos(x, yy, z));
                lv.setBlock(new BlockPos(x, yy, z), air, Block.UPDATE_CLIENTS);
                if ((++n[0] & 63) == 0) lv.sendParticles(ParticleTypes.CLOUD, x + 0.5, yy + 0.5, z + 0.5, 1, 0.3, 0.3, 0.3, 0.02);
                if ((n[0] & 15) == 0 && !was.isAir()) lv.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, was), true, true, x + 0.5, yy + 0.5, z + 0.5, 4, 1.2, 0.6, 1.2, 0.12);   // splinters and leaves tumbling down with the collapsing layer (visual only: nothing is placed)
            }
        }, y);
    }

    /** Keeps the tree's chunks loaded while it falls (otherwise 81 chunks would load/unload every layer); always released at the end. */
    private static void force(ServerLevel lv, boolean on) {
        for (int cx = MapTree.X0 >> 4; cx <= MapTree.X1 >> 4; cx++)
            for (int cz = MapTree.Z0 >> 4; cz <= MapTree.Z1 >> 4; cz++) lv.setChunkForced(cx, cz, on);
    }

    private static int readProgress() {
        try { if (Files.isRegularFile(file)) return Integer.parseInt(Files.readString(file).trim()); } catch (IOException | NumberFormatException e) { System.out.println("[mzcheckpoint] mapfall.txt ilegible: " + e); }
        return MapTree.Y1;                                       // clearing is idempotent: starting over from the crown is safe
    }

    private static void save() {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("mapfall.tmp");
            Files.writeString(tmp, Integer.toString(nextY));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) { System.out.println("[mzcheckpoint] no se pudo guardar mapfall.txt: " + e); }
    }
}
