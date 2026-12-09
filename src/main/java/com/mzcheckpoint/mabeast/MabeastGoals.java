package com.mzcheckpoint.mabeast;

import java.util.EnumSet;
import java.util.List;
import java.util.function.ToIntFunction;

import com.mzcheckpoint.crystal.CrystalService;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.witch.WitchModel;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Small goals shared by the Mabeasts; the Witch scent is read from the existing memory book (no second scent system). UNVERIFIED APIs: Level#getNearestPlayer(Entity,double), Mob#hasLineOfSight. */
public final class MabeastGoals {
    private MabeastGoals() {}

    /** Witch scent level (0..4) of a player, from the existing MemoryBook. */
    public static int scentOf(Player p) {
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        return b == null ? 0 : WitchModel.levelOf(b.scent());
    }

    private static Player nearest(Mob m, double range) {
        Player p = m.level().getNearestPlayer(m, range);
        // players standing inside an active crystal perimeter are not noticed, followed or approached (see CrystalService)
        return p == null || p.isCreative() || p.isSpectator() || !p.isAlive() || CrystalService.isProtected(p.level(), p.blockPosition()) ? null : p;
    }

    /** Target the nearest player closer than {@code range(scentLevel)} (checked every 10 ticks). */
    public static final class NoticePlayer extends Goal {
        private final Mob mob; private final ToIntFunction<Integer> range; private final boolean needSight; private Player found;
        public NoticePlayer(Mob mob, ToIntFunction<Integer> range, boolean needSight) { this.mob = mob; this.range = range; this.needSight = needSight; setFlags(EnumSet.of(Flag.TARGET)); }
        @Override public boolean canUse() {
            if (mob.getTarget() != null || mob.tickCount % 10 != 0 || (mob instanceof Wolgarm w && w.isRetreating())) return false;
            Player p = nearest(mob, 64);
            if (p == null) return false;
            if (mob.distanceTo(p) > range.applyAsInt(scentOf(p)) || (needSight && !mob.hasLineOfSight(p))) return false;
            found = p; return true;
        }
        @Override public void start() { mob.setTarget(found); }
        @Override public boolean canContinueToUse() { return false; }
    }

    /** Scent >= 3: with no target, walk toward the player's position (follow the trail). */
    public static final class FollowScent extends Goal {
        private final PathfinderMob mob;
        public FollowScent(PathfinderMob mob) { this.mob = mob; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (mob.getTarget() != null || mob.tickCount % 20 != 0 || (mob instanceof Wolgarm w && w.isRetreating())) return false;
            Player p = nearest(mob, 64);
            return p != null && mob.distanceTo(p) > 16 && MabeastRules.wolgarmTracks(scentOf(p));
        }
        @Override public void start() { Player p = nearest(mob, 64); if (p != null) mob.getNavigation().moveTo(p.getX(), p.getY(), p.getZ(), 1.0); }
        @Override public boolean canContinueToUse() { return false; }
    }

    /**
     * The leader of this Wolgarm's pack. Pack-hunt (v9): a Wolgarm that belongs to a saved pack follows exactly that pack's leader (null if he is gone).
     * Otherwise the lowest-UUID Wolgarm within 24 blocks (a lone wolf is its own leader). Shared by the pack goal and the howl/answer sounds.
     */
    public static Wolgarm packLeader(Mob mob) {
        if (mob instanceof Wolgarm me && me.packId() != null && mob.level() instanceof net.minecraft.server.level.ServerLevel sl)
            return sl.getEntity(me.packId()) instanceof Wolgarm l && l.isAlive() && l.isLeader() ? l : null;
        List<Wolgarm> all = mob.level().getEntitiesOfClass(Wolgarm.class, mob.getBoundingBox().inflate(24), w -> w.isAlive());
        Wolgarm lead = null;
        for (Wolgarm w : all) if (lead == null || w.getUUID().compareTo(lead.getUUID()) < 0) lead = w;
        return lead;
    }

    /** Wolgarm pack: the lowest-UUID member leads; the others share its target and stay within ~8 blocks of it. */
    public static final class Pack extends Goal {
        private final PathfinderMob mob;
        public Pack(PathfinderMob mob) { this.mob = mob; setFlags(EnumSet.of(Flag.MOVE)); }
        private Wolgarm leader() { return packLeader(mob); }
        @Override public boolean canUse() {
            if (mob.tickCount % 20 != 0 || (mob instanceof Wolgarm w && w.isRetreating())) return false;
            Wolgarm l = leader();
            if (l == null || l == mob) return false;
            if (mob.getTarget() == null && l.getTarget() != null) mob.setTarget(l.getTarget());
            return mob.getTarget() == null && mob.distanceTo(l) > 8;
        }
        @Override public void start() { Wolgarm l = leader(); if (l != null) mob.getNavigation().moveTo(l, 1.0); }
        @Override public boolean canContinueToUse() { return false; }
    }

    /** Black-Winged Rat: with scent >= 2 it is drawn to the player (keeps ~9+ blocks away, never attacks). */
    public static final class Curiosity extends Goal {
        private final PathfinderMob mob;
        public Curiosity(PathfinderMob mob) { this.mob = mob; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (mob.tickCount % 20 != 0) return false;
            Player p = nearest(mob, 40);
            if (p == null) return false;
            double d = mob.distanceTo(p);
            return d > 9 && d < MabeastRules.ratCuriosity(scentOf(p));
        }
        @Override public void start() { Player p = nearest(mob, 40); if (p != null) mob.getNavigation().moveTo(p.getX(), p.getY() + 3.0, p.getZ(), 0.9); }
        @Override public boolean canContinueToUse() { return false; }
    }

    /**
     * A walkable route to a point 'minD'..'maxD' blocks from {@code threat}, in the half-circle away from it (so it never runs through the player). Samples 8 candidates,
     * keeps only those the navigation can really reach, prefers far-from-threat and near-to-me. Null = no valid route (the leader counts that as a failed escape).
     */
    public static Path escapePath(PathfinderMob m, Vec3 threat, double minD, double maxD) {
        Vec3 away = m.position().subtract(threat);
        RandomSource r = m.getRandom();
        double base = away.horizontalDistanceSqr() < 1.0E-4 ? r.nextDouble() * Math.PI * 2 : Math.atan2(away.z, away.x);
        Path best = null; double bestScore = -1.0E9;
        for (int i = 0; i < 8; i++) {
            double ang = base + (r.nextDouble() - 0.5) * Math.toRadians(140), dist = minD + r.nextDouble() * (maxD - minD);
            int x = (int) Math.floor(threat.x + Math.cos(ang) * dist), z = (int) Math.floor(threat.z + Math.sin(ang) * dist);
            if (!m.level().hasChunkAt(new BlockPos(x, 64, z))) continue;
            int y = m.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            Path p = m.getNavigation().createPath(new BlockPos(x, y, z), 0);
            if (p == null || !p.canReach()) continue;
            double score = dist - 0.4 * Math.sqrt(m.distanceToSqr(x + 0.5, y, z + 0.5));
            if (score > bestScore) { best = p; bestScore = score; }
        }
        return best;
    }

    /** Wolgarm LEADER, states OBSERVE and FLEE (DESPERATE hands over to the normal melee goal). The state itself is decided in {@code Wolgarm#leaderBrain}; this only moves. */
    public static final class LeaderCommand extends Goal {
        private final Wolgarm m; private Player pl; private int repath, stuck; private Vec3 last = Vec3.ZERO;
        public LeaderCommand(Wolgarm m) { this.m = m; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (!m.isLeader() || m.isRetreating() || m.brain() == PackLogic.LeaderState.DESPERATE) return false;
            pl = m.huntPlayer();
            return pl != null && m.distanceTo(pl) <= 64;
        }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public void start() { repath = 0; stuck = 0; last = m.position(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            if (pl == null) return;
            m.getLookControl().setLookAt(pl, 30.0F, 30.0F);                       // he always keeps his eyes on the prey
            double d = m.distanceTo(pl);
            if (m.brain() == PackLogic.LeaderState.FLEE) {
                if (--repath <= 0) {
                    repath = 10;
                    Path p = escapePath(m, pl.position(), PackLogic.FLEE_MIN, PackLogic.FLEE_MAX);
                    if (p == null) m.escapeFailed(); else { m.escapeOk(); m.getNavigation().moveTo(p, 1.4); }
                }
                if (++stuck >= 20) {                                               // physically blocked: no progress while the player is close
                    stuck = 0;
                    if (m.position().distanceTo(last) < 1.0 && d < PackLogic.FLEE_TRIGGER * 1.2) m.escapeFailed();
                    last = m.position();
                }
            } else if (--repath <= 0) {                                            // OBSERVE: hold a spot 16-26 blocks away with a view, shift now and then
                repath = 60 + m.getRandom().nextInt(60);
                boolean ring = d >= PackLogic.OBSERVE_MIN && d <= PackLogic.OBSERVE_MAX && m.hasLineOfSight(pl);
                if (!ring || m.getRandom().nextInt(3) == 0) {
                    Path p = escapePath(m, pl.position(), PackLogic.OBSERVE_MIN + 2, PackLogic.OBSERVE_MAX - 2);
                    if (p != null) m.getNavigation().moveTo(p, 1.0);
                }
            }
        }
    }

    /** Pack retreat after the leader's death: run from the nearest player on normal navigation (never teleport). Despawn is {@code Wolgarm#retreatTick}. */
    public static final class PackRetreat extends Goal {
        private final Wolgarm m; private int repath;
        public PackRetreat(Wolgarm m) { this.m = m; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() { return m.isRetreating(); }
        @Override public boolean canContinueToUse() { return m.isRetreating(); }
        @Override public void start() { repath = 0; }
        @Override public void tick() {
            if (--repath > 0) return;
            repath = 20;
            Player p = m.level().getNearestPlayer(m, 96);
            Vec3 threat = p != null ? p.position() : m.position().add(m.getRandom().nextDouble() - 0.5, 0, m.getRandom().nextDouble() - 0.5);
            Path path = escapePath(m, threat, 38, 50);
            if (path != null) m.getNavigation().moveTo(path, 1.35);
            else { Vec3 away = m.position().subtract(threat); away = away.horizontalDistanceSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize().scale(20); m.getNavigation().moveTo(m.getX() + away.x, m.getY(), m.getZ() + away.z, 1.35); }
        }
    }

    /** Hard guard used by the three Mabeasts' Entity#move override: cancels any step that would enter an active crystal perimeter (server side only). */
    public static net.minecraft.world.phys.Vec3 keepOut(Mob mob, net.minecraft.world.phys.Vec3 m) {
        if (mob.level().isClientSide()) return m;
        double[] r = CrystalService.guardMove(mob.level(), mob.getX(), mob.getZ(), m.x, m.z, mob.getBbWidth() / 2.0 + 0.05);
        return r[0] == m.x && r[1] == m.z ? m : new net.minecraft.world.phys.Vec3(r[0], m.y, r[1]);
    }

    /**
     * Crystal perimeters: a Mabeast inside an active perimeter walks out through the nearest side; one that gets within FLEE_MARGIN blocks of it turns away.
     * Runs at top priority, steers with normal pathfinding (no teleport, no removal, no invisible wall); if there is no path it only gets a small push
     * toward the exit. Also drops any target that stands inside a protected area. Vanilla mobs never get this goal.
     * UNVERIFIED APIs: PathNavigation#moveTo(double,double,double,double) (boolean), Level#getHeight(Heightmap.Types,int,int), Level#hasChunkAt(BlockPos).
     */
    public static final class AvoidPerimeter extends Goal {
        private final PathfinderMob mob; private final double lift; private double[] exit; private int recalc;
        public AvoidPerimeter(PathfinderMob mob, double lift) { this.mob = mob; this.lift = lift; setFlags(EnumSet.of(Flag.MOVE)); }
        public AvoidPerimeter(PathfinderMob mob) { this(mob, 0.0); }

        private void dropProtectedTarget() {
            LivingEntity t = mob.getTarget();
            if (t != null && CrystalService.isProtected(mob.level(), t.blockPosition())) mob.setTarget(null);
        }
        @Override public boolean canUse() {
            if (mob.level().isClientSide() || mob.tickCount % 2 != 0) return false;
            dropProtectedTarget();
            exit = CrystalService.escapeFor(mob.level(), mob.getX(), mob.getZ());
            return exit != null;
        }
        @Override public boolean canContinueToUse() { return exit != null; }
        @Override public void start() { recalc = 0; go(); }
        @Override public void tick() {
            dropProtectedTarget();
            if (++recalc >= 5) { recalc = 0; exit = CrystalService.escapeFor(mob.level(), mob.getX(), mob.getZ()); if (exit != null) go(); }
        }
        @Override public void stop() { exit = null; mob.getNavigation().stop(); }

        private void go() {
            int bx = (int) Math.floor(exit[0]), bz = (int) Math.floor(exit[1]);
            double y = mob.getY();
            if (mob.level().hasChunkAt(new net.minecraft.core.BlockPos(bx, (int) y, bz))) y = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) + lift;
            if (!mob.getNavigation().moveTo(exit[0], y, exit[1], 1.3)) {
                double dx = exit[0] - mob.getX(), dz = exit[1] - mob.getZ(), len = Math.max(1.0E-3, Math.hypot(dx, dz));
                mob.setDeltaMovement(mob.getDeltaMovement().add(dx / len * 0.08, 0.0, dz / len * 0.08));
            }
        }
    }
}
