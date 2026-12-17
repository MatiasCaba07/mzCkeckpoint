package com.mzcheckpoint.garden;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import com.mzcheckpoint.cinematic.PropMath;
import com.mzcheckpoint.echidna.TeaCeremony;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Props that move during the Garden cinematics: the parasol (sways in a breeze) and the two chairs (slide on cue).
 *
 * While at least one cinematic owns the show, the real blocks of those props are swapped for block_display entities of the same blocks
 * (same place, same state, identity transform: the picture does not change) and the displays are animated with interpolated transformations.
 * When the last owner releases, the displays settle back to identity and the real blocks are placed again, so the Garden ends exactly as it
 * was generated. Nothing here changes GardenPlan, the generation, the portal, the doors or the Sanctuary.
 *
 * Safety: a flag file in the world folder exists while the blocks are swapped; if the server died in the middle, the next start puts the
 * blocks back and removes the displays. A watchdog ends the show on its own after 40 s. Displays are created and animated with vanilla commands
 * (the same route TreeFallVisual uses), so no Display entity API is needed.
 * UNVERIFIED in game: the exact origin of a block_display (assumed: the block spans from the entity position to +1 on every axis).
 */
public final class GardenProps {
    private GardenProps() {}

    private static final String TAG = "mzc_prop";
    private static final int KEY_TICKS = 20, WATCHDOG_TICKS = 20 * 40, SETTLE_TICKS = 12;
    private static final double PIVOT_X = 0.5, PIVOT_Y = GardenPlan.SURFACE_Y + 6.0, PIVOT_Z = 0.5 + GardenPlan.TABLE_DZ;

    private enum State { IDLE, ACTIVE, ENDING }
    private static State state = State.IDLE;
    private static final Set<UUID> owners = new HashSet<>();
    private static MinecraftServer server;
    private static long startTick, endTick;
    private static final List<Item> items = new ArrayList<>();

    private record Item(BlockPos pos, BlockState bs, String id, boolean sway) {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] props del Jardin: " + t); } });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { try { owners.clear(); state = State.IDLE; items.clear(); repairAfterCrash(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] props del Jardin (reparar): " + t); } });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { try { if (state != State.IDLE) finish(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] props del Jardin (cierre): " + t); } });
    }

    // ------------------------------------------------------------------ API
    /** A cinematic asks for the show. Idempotent per owner. */
    public static void acquire(MinecraftServer srv, UUID owner) {
        try {
            owners.add(owner);
            server = srv;
            if (state == State.ENDING) { state = State.ACTIVE; return; }            // the displays are still there: keep going
            if (state == State.ACTIVE) return;
            ServerLevel gl = srv.getLevel(GardenService.DIM);
            BlockPos probe = new BlockPos(0, GardenPlan.SURFACE_Y + 1, GardenPlan.TABLE_DZ);
            if (gl == null || !gl.hasChunkAt(probe) || !gl.getBlockState(probe).is(GardenBlocks.TABLE)) { owners.remove(owner); return; }   // Garden not built here: nothing to animate
            begin(srv, gl);
        } catch (Throwable t) { System.out.println("[mzcheckpoint] props del Jardin (inicio): " + t); owners.remove(owner); }
    }

    /** The cinematic is over (any way out). Idempotent. */
    public static void release(UUID owner) {
        if (!owners.remove(owner) || !owners.isEmpty() || state != State.ACTIVE || server == null) return;
        state = State.ENDING; endTick = server.getTickCount() + SETTLE_TICKS;
        for (Item it : items) if (it.sway) settle(it); else slide(it, 0, SETTLE_TICKS);
    }

    /** Slides a chair away from the table by {@code off} blocks over {@code ticks} (0 = back under the table). Player's chair = true. */
    public static void chair(boolean playerSide, double off, int ticks) {
        if (state != State.ACTIVE || server == null) return;
        BlockPos want = playerSide ? TeaCeremony.PLAYER_CHAIR : TeaCeremony.ECHIDNA_CHAIR;
        for (Item it : items) if (!it.sway && it.pos.equals(want)) slide(it, off, ticks);
    }

    public static boolean active() { return state != State.IDLE; }

    // ------------------------------------------------------------------ show
    private static void begin(MinecraftServer srv, ServerLevel gl) {
        items.clear();
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) for (int dy = 1; dy <= 9; dy++) {
            GardenPlan.Kind k = GardenPlan.kindAt(dx, dy, dz);
            BlockPos pos = new BlockPos(dx, GardenPlan.SURFACE_Y + dy, dz);
            BlockState want = switch (k) {
                case LACE -> GardenBlocks.LACE.defaultBlockState();
                case TIP -> GardenBlocks.TIP.defaultBlockState();
                case CHAIR_EAST -> GardenBlocks.CHAIR.defaultBlockState().setValue(GardenBlocks.ChairBlock.FACING, Direction.EAST);
                case CHAIR_WEST -> GardenBlocks.CHAIR.defaultBlockState().setValue(GardenBlocks.ChairBlock.FACING, Direction.WEST);
                default -> null;
            };
            if (want == null || !gl.getBlockState(pos).is(want.getBlock())) continue;
            boolean sway = k == GardenPlan.Kind.LACE || k == GardenPlan.Kind.TIP;
            items.add(new Item(pos, want, "mzc_" + (items.size()), sway));
        }
        if (items.isEmpty()) return;
        writeFlag(srv, true);                                                         // from here on the blocks may be missing: the flag lets a restart repair them
        for (Item it : items) {
            gl.setBlock(it.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            summon(it);
        }
        state = State.ACTIVE; startTick = srv.getTickCount();
    }

    private static void tick(MinecraftServer srv) {
        if (state == State.IDLE) return;
        long now = srv.getTickCount();
        if (state == State.ENDING) { if (now >= endTick) finish(srv); return; }
        long age = now - startTick;
        if (age > WATCHDOG_TICKS) { owners.clear(); finish(srv); return; }
        if (age % KEY_TICKS == 0) {
            double[] q = PropMath.quat(PropMath.sway(age + KEY_TICKS));              // the keyframe the displays glide toward during the next second
            for (Item it : items) if (it.sway) merge(it, tf(q, it.pos), KEY_TICKS);
        }
    }

    /** Displays gone, blocks back, flag removed. */
    private static void finish(MinecraftServer srv) {
        ServerLevel gl = srv.getLevel(GardenService.DIM);
        if (gl != null) for (Item it : items) gl.setBlock(it.pos, it.bs, Block.UPDATE_CLIENTS);
        cmd("kill @e[tag=" + TAG + "]");
        items.clear(); owners.clear(); state = State.IDLE;
        writeFlag(srv, false);
    }

    /** After a crash in the middle of a show: put back everything the plan has at those places and clear stale displays. */
    private static void repairAfterCrash(MinecraftServer srv) {
        Path f = flag(srv);
        if (!Files.exists(f)) return;
        ServerLevel gl = srv.getLevel(GardenService.DIM);
        if (gl != null) for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) for (int dy = 1; dy <= 9; dy++) {
            BlockState want = switch (GardenPlan.kindAt(dx, dy, dz)) {
                case LACE -> GardenBlocks.LACE.defaultBlockState();
                case TIP -> GardenBlocks.TIP.defaultBlockState();
                case CHAIR_EAST -> GardenBlocks.CHAIR.defaultBlockState().setValue(GardenBlocks.ChairBlock.FACING, Direction.EAST);
                case CHAIR_WEST -> GardenBlocks.CHAIR.defaultBlockState().setValue(GardenBlocks.ChairBlock.FACING, Direction.WEST);
                default -> null;
            };
            BlockPos pos = new BlockPos(dx, GardenPlan.SURFACE_Y + dy, dz);
            if (want != null && gl.getBlockState(pos).isAir()) gl.setBlock(pos, want, Block.UPDATE_CLIENTS);
        }
        server = srv;
        cmd("kill @e[tag=" + TAG + "]");
        writeFlag(srv, false);
        System.out.println("[mzcheckpoint] props del Jardin: se repararon tras un cierre en plena cinematica");
    }

    // ------------------------------------------------------------------ displays (vanilla commands)
    private static String num(double v) { return String.format(Locale.ROOT, "%.4f", v); }

    private static String name(Item it) {
        String n = BuiltInRegistries.BLOCK.getKey(it.bs.getBlock()).toString();
        if (it.bs.getBlock() == GardenBlocks.CHAIR) return "{Name:\"" + n + "\",Properties:{facing:\"" + it.bs.getValue(GardenBlocks.ChairBlock.FACING).getName() + "\"}}";
        return "{Name:\"" + n + "\"}";
    }

    private static void summon(Item it) {
        // decimals on purpose: a whole number in /summon is centred on the block (x+0.5, z+0.5), and a block_display grows from its corner
        cmd("summon block_display " + it.pos.getX() + ".0 " + it.pos.getY() + ".0 " + it.pos.getZ() + ".0"
            + " {Tags:[\"" + TAG + "\",\"" + it.id + "\"],block_state:" + name(it) + ",interpolation_duration:" + KEY_TICKS
            + ",transformation:" + tfString(0, 0, 0, new double[] { 0, 0, 0, 1 }) + "}");
    }

    private static String tfString(double tx, double ty, double tz, double[] q) {
        return "{left_rotation:[" + num(q[0]) + "f," + num(q[1]) + "f," + num(q[2]) + "f," + num(q[3]) + "f],right_rotation:[0f,0f,0f,1f],translation:["
            + num(tx) + "f," + num(ty) + "f," + num(tz) + "f],scale:[1f,1f,1f]}";
    }

    private static String tf(double[] q, BlockPos o) {
        double[] t = PropMath.pivotTranslation(q, new double[] { PIVOT_X, PIVOT_Y, PIVOT_Z }, new double[] { o.getX(), o.getY(), o.getZ() });
        return tfString(t[0], t[1], t[2], q);
    }

    private static void merge(Item it, String transformation, int ticks) {
        cmd("data merge entity @e[tag=" + it.id + ",limit=1] {start_interpolation:0,interpolation_duration:" + Math.max(1, ticks) + ",transformation:" + transformation + "}");
    }

    private static void settle(Item it) { merge(it, tfString(0, 0, 0, new double[] { 0, 0, 0, 1 }), SETTLE_TICKS - 2); }

    private static void slide(Item it, double off, int ticks) {
        double dir = it.pos.equals(TeaCeremony.PLAYER_CHAIR) ? -1 : 1;                // away from the table: the player's chair is west of it, Echidna's east
        merge(it, tfString(dir * off, 0, 0, new double[] { 0, 0, 0, 1 }), ticks);
    }

    private static void cmd(String c) {
        if (server == null) return;
        try { server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "execute in " + GardenService.DIM_ID + " run " + c); }
        catch (Throwable t) { System.out.println("[mzcheckpoint] props del Jardin: comando " + t); }
    }

    // ------------------------------------------------------------------ crash flag
    private static Path flag(MinecraftServer srv) { return srv.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint_garden_props.flag"); }

    private static void writeFlag(MinecraftServer srv, boolean on) {
        try { if (on) Files.writeString(flag(srv), "show"); else Files.deleteIfExists(flag(srv)); }
        catch (Throwable t) { System.out.println("[mzcheckpoint] props del Jardin (marca): " + t); }
    }
}
