package com.mzcheckpoint.mabeast;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mzcheckpoint.structure.StructureService;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;

/**
 * PACK_HUNT: the special event of a Wolgarm pack that is really fighting a player. A hunt exists only while (a) its leader is alive and loaded and (b) some member keeps a target;
 * it is transient (never saved: the saved facts are the leader flag, the pack id and the retreat flag on each wolf), so a reload or a Return by Death rewind can never leave
 * a stuck hunt - at worst the hunt is rebuilt from the next fight. While it lives, the leader calls reinforcements ({@link PackLogic}: every 25 s, up to 8 alive, bounded by the
 * Wolgarm population near the player) at 18-28 blocks from the player, on valid ground, away from the Sanctuary, reachable by path, never in the player's face.
 * Leader death (any cause) -> {@link #onLeaderDeath}: the hunt is removed (no more calls) and every wolf of the pack retreats. Leader lost without dying (despawn, unload,
 * rewind) -> the hunt just ends and the pack returns to normal behaviour. UNVERIFIED APIs: ServerLevel#getEntity(UUID)/getEntities(EntityTypeTest,Predicate)/getPlayerByUUID,
 * Level#getHeight/hasChunkAt/noCollision(Entity), BlockState#isFaceSturdy, PathNavigation#createPath(Entity,int), Entity#setPos, ServerTickEvents.END_SERVER_TICK.
 */
public final class PackHunt {
    private PackHunt() {}

    private static final class Hunt {
        final UUID pack; final ResourceKey<Level> dim; UUID player; int since, idle;
        Hunt(UUID pack, ResourceKey<Level> dim, UUID player) { this.pack = pack; this.dim = dim; this.player = player; }
    }

    private static final Map<UUID, Hunt> HUNTS = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(PackHunt::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(s -> HUNTS.clear());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> HUNTS.clear());
    }

    public static boolean active(UUID pack) { return pack != null && HUNTS.containsKey(pack); }

    /** The (valid, survival) player of this pack's hunt, or null. */
    public static Player playerOf(ServerLevel sl, UUID pack) {
        Hunt h = pack == null ? null : HUNTS.get(pack);
        return h == null ? null : valid(sl.getPlayerByUUID(h.player));
    }

    private static Player valid(Player p) { return p != null && p.isAlive() && !p.isCreative() && !p.isSpectator() ? p : null; }

    /** A pack member close to the player and hunting him = real hostility: open (or refresh) the hunt of its pack. Only in the Overworld. */
    public static void engage(ServerLevel sl, Wolgarm member, Player p) {
        if (sl.dimension() != Level.OVERWORLD || member.packId() == null || valid(p) == null) return;
        if (!(sl.getEntity(member.packId()) instanceof Wolgarm l) || !l.isAlive() || !l.isLeader() || l.isRetreating()) return;
        Hunt h = HUNTS.computeIfAbsent(member.packId(), k -> new Hunt(k, sl.dimension(), p.getUUID()));
        if (valid(sl.getPlayerByUUID(h.player)) == null) h.player = p.getUUID();
        h.idle = 0;
    }

    private static void tick(MinecraftServer server) {
        if (HUNTS.isEmpty()) return;
        for (Iterator<Hunt> it = HUNTS.values().iterator(); it.hasNext();) {
            Hunt h = it.next();
            ServerLevel sl = server.getLevel(h.dim);
            if (sl == null || !(sl.getEntity(h.pack) instanceof Wolgarm l) || !l.isAlive() || !l.isLeader() || l.isRetreating()) { it.remove(); continue; }   // leader lost: hunt over
            h.since++;
            if ((server.getTickCount() + l.getId()) % 20 != 0) continue;
            Player pl = valid(sl.getPlayerByUUID(h.player));
            if (pl == null) {                                                                                  // the player died / left: pick another nearby survival player or end
                pl = null;
                for (Player q : sl.players()) if (valid(q) != null && q.distanceTo(l) <= 64 && (pl == null || q.distanceTo(l) < pl.distanceTo(l))) pl = q;
                if (pl == null) { it.remove(); continue; }
                h.player = pl.getUUID();
            }
            List<Wolgarm> members = sl.getEntitiesOfClass(Wolgarm.class, l.getBoundingBox().inflate(96), w -> w.isAlive() && h.pack.equals(w.packId()) && !w.isRetreating());
            boolean fighting = false; int reinforcements = 0;
            for (Wolgarm w : members) { if (w != l && w.getTarget() != null) fighting = true; if (w.isReinforcement()) reinforcements++; }
            h.idle = fighting ? 0 : h.idle + 20;
            if (h.idle >= PackLogic.HUNT_IDLE_END) { it.remove(); continue; }                                  // the prey got away
            int near = sl.getEntitiesOfClass(Wolgarm.class, new AABB(pl.blockPosition()).inflate(MabeastRules.POP_RADIUS), Wolgarm::isAlive).size();
            if (sl.dimension() == Level.OVERWORLD && PackLogic.reinforceDue(h.since, reinforcements, near)) {
                int spawned = callReinforcements(sl, l, pl, PackLogic.reinforceCount(reinforcements, near));
                h.since = spawned > 0 ? 0 : PackLogic.REINFORCE_INTERVAL - 100;                               // no valid ground: try again in 5 s
            }
        }
    }

    private static int callReinforcements(ServerLevel sl, Wolgarm leader, Player pl, int count) {
        sl.playSound(null, leader.blockPosition(), MabeastSounds.WOLGARM_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.7F);       // the leader's call: his existing growl, deep and loud
        int spawned = 0;
        for (int i = 0; i < count; i++) { Wolgarm w = trySpawn(sl, pl, leader.packId()); if (w != null) spawned++; }
        return spawned;
    }

    private static Wolgarm trySpawn(ServerLevel sl, Player pl, UUID pack) {
        for (int a = 0; a < PackLogic.SPAWN_ATTEMPTS; a++) {
            double ang = sl.random.nextDouble() * Math.PI * 2, dist = PackLogic.SPAWN_MIN + sl.random.nextDouble() * (PackLogic.SPAWN_MAX - PackLogic.SPAWN_MIN);
            int x = (int) Math.floor(pl.getX() + Math.cos(ang) * dist), z = (int) Math.floor(pl.getZ() + Math.sin(ang) * dist);
            if (!sl.hasChunkAt(new BlockPos(x, 64, z))) continue;
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (Math.abs(y - pl.getY()) > 12 || nearSanctuary(pos) || !solidGround(sl, pos)) continue;
            // M3: protection crystals are absolute: no reinforcement appears inside (or within 3 blocks of) an active perimeter
            if (com.mzcheckpoint.crystal.CrystalService.intersectsProtected(sl, x - 3, z - 3, x + 3, z + 3)) continue;
            if (sl.getNearestPlayer(x + 0.5, y, z + 0.5, PackLogic.SPAWN_PLAYER_CLEARANCE, false) != null) continue;      // never on top of anybody
            Wolgarm w = new Wolgarm(MabeastEntities.WOLGARM, sl);
            w.setPos(x + 0.5, y, z + 0.5);
            if (!sl.noCollision(w)) continue;                                                                 // not inside blocks / cramped places
            try { Path p = w.getNavigation().createPath(pl, 0); if (p == null || !p.canReach()) continue; } catch (RuntimeException e) { /* no path check available: accept the ground check */ }
            w.joinPack(pack, true);
            w.setTarget(pl);
            if (sl.addFreshEntity(w)) return w;
        }
        return null;
    }

    /** M4: a stalking pack (leader + members) out of sight, 48-64 blocks away. No target is set: they follow the scent with their own brain. Returns how many were spawned (0 if no valid ground was found). */
    public static int spawnStalkingPack(ServerLevel sl, Player pl, int members) {
        BlockPos spot = findSpot(sl, pl, 48, 64, 32.0);
        if (spot == null) return 0;
        Wolgarm leader = new Wolgarm(MabeastEntities.WOLGARM, sl);
        leader.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        leader.makeLeader();
        if (!sl.addFreshEntity(leader)) return 0;
        int n = 1;
        for (int i = 0; i < members; i++) {
            Wolgarm w = new Wolgarm(MabeastEntities.WOLGARM, sl);
            w.setPos(spot.getX() + 0.5 + sl.random.nextInt(5) - 2, spot.getY(), spot.getZ() + 0.5 + sl.random.nextInt(5) - 2);
            if (!sl.noCollision(w)) continue;
            w.joinPack(leader.getUUID(), false);
            if (sl.addFreshEntity(w)) n++;
        }
        return n;
    }

    /** Valid ground for an event spawn (loaded chunk, solid, near the player's height, outside the Sanctuary and the crystal perimeters, no player within {@code clear}). Null if none. */
    public static BlockPos findSpot(ServerLevel sl, Player pl, double min, double max, double clear) {
        for (int a = 0; a < PackLogic.SPAWN_ATTEMPTS; a++) {
            double ang = sl.random.nextDouble() * Math.PI * 2, dist = min + sl.random.nextDouble() * (max - min);
            int x = (int) Math.floor(pl.getX() + Math.cos(ang) * dist), z = (int) Math.floor(pl.getZ() + Math.sin(ang) * dist);
            if (!sl.hasChunkAt(new BlockPos(x, 64, z))) continue;
            int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (Math.abs(y - pl.getY()) > 16 || nearSanctuary(pos) || !solidGround(sl, pos)) continue;
            if (com.mzcheckpoint.crystal.CrystalService.intersectsProtected(sl, x - 6, z - 6, x + 6, z + 6)) continue;
            if (sl.getNearestPlayer(x + 0.5, y, z + 0.5, clear, false) != null) continue;
            return pos;
        }
        return null;
    }

    private static boolean solidGround(ServerLevel sl, BlockPos pos) {
        BlockPos below = pos.below();
        return sl.getBlockState(below).isFaceSturdy(sl, below, Direction.UP) && sl.getFluidState(pos).isEmpty() && sl.getFluidState(below).isEmpty();
    }

    /** The Sanctuary and its surroundings are protected: no hunt reinforcement within 48 blocks of its lectern. */
    private static boolean nearSanctuary(BlockPos pos) {
        try {
            BlockPos l = StructureService.lecternPos();
            return l != null && (double) (l.getX() - pos.getX()) * (l.getX() - pos.getX()) + (double) (l.getZ() - pos.getZ()) * (l.getZ() - pos.getZ()) < 48.0 * 48.0;
        } catch (RuntimeException e) { return false; }
    }

    /** The leader died: no more calls, every living wolf of his pack (members and reinforcements) retreats. */
    public static void onLeaderDeath(ServerLevel sl, Wolgarm leader) {
        UUID pack = leader.packId();
        HUNTS.remove(pack == null ? leader.getUUID() : pack);
        List<? extends Wolgarm> all = sl.getEntities(EntityTypeTest.forClass(Wolgarm.class), w -> w != leader && w.isAlive() && pack != null && pack.equals(w.packId()));
        for (Wolgarm w : all) w.startRetreat();
        com.mzcheckpoint.events.WorldEventService.leaderSlain(sl, leader.blockPosition());   // M4: the forest quiets down for a day
        if (!all.isEmpty()) sl.playSound(null, leader.blockPosition(), MabeastSounds.WOLGARM_HURT, SoundSource.HOSTILE, 2.5F, 1.5F);   // the pack's whimper: the retreat signal
    }
}
