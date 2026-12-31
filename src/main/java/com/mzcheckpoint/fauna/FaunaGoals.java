package com.mzcheckpoint.fauna;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import com.mzcheckpoint.mabeast.Wolgarm;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Behaviour of the fauna. Each goal gates itself (checks every 10-20 ticks, never every tick) and reads the entity's own state, so far-away animals cost nothing
 * beyond vanilla's own entity ticking. Herds are stateless on purpose: the leader is simply the lowest UUID of the species nearby (survives Return by Death,
 * which re-creates mobs with the same UUIDs).
 */
final class FaunaGoals {
    private FaunaGoals() {}

    private static boolean awake(FaunaEntity f) { return FaunaRules.awake(f.species, f.level().getDayTime(), f.level().isRaining()); }

    private static boolean playerNear(FaunaEntity f, double r) {
        for (Player p : f.level().getEntitiesOfClass(Player.class, f.getBoundingBox().inflate(r), q -> !q.isSpectator() && !q.isCreative())) if (f.startled(p) || (f.distanceToSqr(p) < 25 && !f.bonded())) return true;
        return false;
    }

    /** Lowest-UUID adult of the same species within 24 blocks that is not somebody's companion; null for bonded animals and single-animal species. */
    static FaunaEntity leader(FaunaEntity f) {
        if (f.bonded() || f.species.herdMax <= 1) return null;
        FaunaEntity lead = f;
        for (FaunaEntity o : f.level().getEntitiesOfClass(FaunaEntity.class, f.getBoundingBox().inflate(24), q -> q.species == f.species && !q.isBaby() && !q.bonded() && q.isAlive()))
            if (o.getUUID().compareTo(lead.getUUID()) < 0) lead = o;
        return lead;
    }

    private static int roamRadius(Species s) { return switch (s) { case FOREST_DEER -> 20; case MOSS_HARE -> 10; case STRIPED_PARTRIDGE -> 12; case ASH_FOX -> 28; case LAND_DRAGON, DIANA_BLACK, DIANA_SCARLET, DIANA_DESERT -> 24; case WATER_DRAGON -> 16; case GLINT_FROG -> 8; }; }

    private static BlockPos surface(ServerLevel lv, int x, int z) { return new BlockPos(x, lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z); }

    /** A baby stays close to an adult of its own species (the vanilla goal would also accept adults of any other fauna species, which share the class). */
    static final class FollowParent extends Goal {
        private final FaunaEntity f; private FaunaEntity parent;
        FollowParent(FaunaEntity f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (!f.isBaby() || f.tickCount % 10 != 0) return false;
            parent = null; double best = 1e9;
            for (FaunaEntity o : f.level().getEntitiesOfClass(FaunaEntity.class, f.getBoundingBox().inflate(16), q -> q.species == f.species && !q.isBaby() && q.isAlive()))
                if (f.distanceToSqr(o) < best) { best = f.distanceToSqr(o); parent = o; }
            return parent != null && best > 16.0;
        }
        @Override public void start() { f.getNavigation().moveTo(parent, 1.1); }
        @Override public boolean canContinueToUse() { return parent != null && parent.isAlive() && f.distanceToSqr(parent) > 9.0 && !f.getNavigation().isDone(); }
    }

    // ------------------------------------------------------------------ rest / sleep / shelter
    /** Outside its active hours, or in the rain, the animal goes to cover (somewhere it cannot see the sky) and lies down until things change. A scare wakes it. */
    static final class Rest extends Goal {
        private final FaunaEntity f; private BlockPos spot; private int waited;
        Rest(FaunaEntity f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        private boolean should() {
            if (f.bonded() || f.getTarget() != null || f.fear >= 3 || f.isInLove()) return false;
            boolean rain = FaunaRules.seeksShelter(f.species, f.level().isRaining());
            return rain || !awake(f);
        }
        @Override public boolean canUse() { return f.tickCount % 10 == 0 && should() && !playerNear(f, 7); }
        @Override public void start() {
            waited = 0; spot = null;
            if (f.level().isRaining() && f.level() instanceof ServerLevel lv) {
                for (int i = 0; i < 10 && spot == null; i++) {
                    int x = f.getBlockX() + f.getRandom().nextInt(25) - 12, z = f.getBlockZ() + f.getRandom().nextInt(25) - 12;
                    if (!lv.hasChunkAt(new BlockPos(x, 64, z))) continue;
                    BlockPos g = surface(lv, x, z);
                    for (int dy = 0; dy <= 6 && spot == null; dy++) { BlockPos p = g.below(dy); if (!lv.canSeeSky(p.above()) && lv.getBlockState(p.above()).isAir() && lv.getBlockState(p).isFaceSturdy(lv, p, net.minecraft.core.Direction.UP) ) spot = p.above(); }
                }
            }
            if (spot != null) f.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.9);
        }
        @Override public boolean canContinueToUse() { return should() && !playerNear(f, 5); }
        @Override public void tick() {
            waited++;
            if (spot == null || f.getNavigation().isDone() || waited > 400) { f.getNavigation().stop(); f.setMode(FaunaEntity.M_REST); }
        }
        @Override public void stop() { if (f.mode() == FaunaEntity.M_REST) f.setMode(FaunaEntity.M_IDLE); }
    }

    // ------------------------------------------------------------------ foraging
    /** Hungry herbivores look for food nearby: plants they eat (grass, ferns) or, for the partridge, ground to peck. The head goes down while it eats. */
    static final class Forage extends Goal {
        private final FaunaEntity f; private BlockPos food; private int eat, timeout, nextTry;
        Forage(FaunaEntity f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        private boolean edible(ServerLevel lv, BlockPos p) {
            BlockState s = lv.getBlockState(p);
            if (f.species == Species.STRIPED_PARTRIDGE) return s.is(Blocks.GRASS_BLOCK) && lv.getBlockState(p.above()).isAir();
            return s.is(Blocks.SHORT_GRASS) || s.is(Blocks.FERN) || (s.is(Blocks.TALL_GRASS) && s.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER);
        }
        @Override public boolean canUse() {
            if (f.species.diet != Species.Diet.HERBIVORE || f.species == Species.GLINT_FROG || f.sitting() || f.getTarget() != null) return false;
            if (f.tickCount < nextTry || !FaunaRules.hungry(f.hunger) || !awake(f) || f.level().isRaining() || !(f.level() instanceof ServerLevel lv)) return false;
            nextTry = f.tickCount + 60;
            BlockPos best = null; double bd = 1e9;
            for (int i = 0; i < 24; i++) {                                                          // a handful of random samples, never a full scan
                int x = f.getBlockX() + f.getRandom().nextInt(17) - 8, z = f.getBlockZ() + f.getRandom().nextInt(17) - 8;
                if (!lv.hasChunkAt(new BlockPos(x, 64, z))) continue;
                BlockPos g = surface(lv, x, z);
                for (BlockPos p : new BlockPos[] {g, g.below()}) if (edible(lv, p)) { double d = p.distSqr(f.blockPosition()); if (d < bd) { bd = d; best = p; } }
            }
            if (best == null) { f.forageFails++; return false; }
            food = best; return true;
        }
        @Override public void start() { eat = 0; timeout = 0; f.getNavigation().moveTo(food.getX() + 0.5, food.getY(), food.getZ() + 0.5, 0.9); }
        @Override public boolean canContinueToUse() { return timeout < 260 && awake(f) && f.getTarget() == null && !f.level().isRaining(); }
        @Override public void tick() {
            timeout++;
            if (f.distanceToSqr(food.getX() + 0.5, food.getY(), food.getZ() + 0.5) > 4.5) { if (f.getNavigation().isDone() && timeout % 40 == 0) f.getNavigation().moveTo(food.getX() + 0.5, food.getY(), food.getZ() + 0.5, 0.9); return; }
            f.getNavigation().stop(); f.setMode(FaunaEntity.M_HEAD_DOWN);
            f.getLookControl().setLookAt(food.getX() + 0.5, food.getY(), food.getZ() + 0.5);
            if (++eat >= 40 && f.level() instanceof ServerLevel lv) {
                f.hunger = FaunaRules.eat(f.hunger, 40); f.forageFails = 0;
                // only wild plants are eaten, one at a time and only sometimes, and never inside a protected zone
                if (f.species != Species.STRIPED_PARTRIDGE && edible(lv, food) && f.getRandom().nextInt(100) < 40 && !FaunaService.protectedAt(lv, food.getX(), food.getZ(), 2)) lv.destroyBlock(food, false);
                eat = 0; timeout = 999;
            }
        }
        @Override public void stop() { if (f.mode() == FaunaEntity.M_HEAD_DOWN) f.setMode(FaunaEntity.M_IDLE); }
    }

    // ------------------------------------------------------------------ territory and wandering
    /** Free wandering inside the animal's own range (centre = {@link FaunaEntity#home}); if it drifted out, it heads back. Animals that follow an owner do not wander. */
    static final class Roam extends Goal {
        private final FaunaEntity f;
        Roam(FaunaEntity f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (f.bonded() || f.sitting() || f.home == null || f.tickCount % 20 != 0 || f.getRandom().nextInt(4) != 0 || !(f.level() instanceof ServerLevel)) return false;
            return awake(f);
        }
        @Override public void start() {
            ServerLevel lv = (ServerLevel) f.level(); int r = roamRadius(f.species);
            double dx = f.getX() - f.home.getX(), dz = f.getZ() - f.home.getZ();
            int tx, tz;
            if (dx * dx + dz * dz > (double) r * r) { double d = Math.sqrt(dx * dx + dz * dz); tx = (int) (f.getX() - dx / d * Math.min(d, 24)); tz = (int) (f.getZ() - dz / d * Math.min(d, 24)); }   // head back home
            else { tx = f.home.getX() + f.getRandom().nextInt(2 * r + 1) - r; tz = f.home.getZ() + f.getRandom().nextInt(2 * r + 1) - r; }
            if (!lv.hasChunkAt(new BlockPos(tx, 64, tz))) return;
            BlockPos g = surface(lv, tx, tz);
            if (!lv.getFluidState(g.below()).isEmpty() && f.species != Species.GLINT_FROG && f.species != Species.WATER_DRAGON) return;     // no swimming trips for land animals
            f.getNavigation().moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0.75);
        }
        @Override public boolean canContinueToUse() { return !f.getNavigation().isDone(); }
    }

    /** Herd members stay with their leader (lowest UUID nearby) and share its territory, so when the leader moves the herd moves. */
    static final class FollowHerd extends Goal {
        private final FaunaEntity f;
        FollowHerd(FaunaEntity f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (f.tickCount % 20 != 0 || f.species.herdMax <= 1 || f.sitting()) return false;
            FaunaEntity l = leader(f);
            if (l == null || l == f) return false;
            if (l.home != null) f.home = l.home;
            return f.distanceToSqr(l) > 100.0;
        }
        @Override public void start() { FaunaEntity l = leader(f); if (l != null) f.getNavigation().moveTo(l, 1.0); }
        @Override public boolean canContinueToUse() { return !f.getNavigation().isDone(); }
    }

    /** When the range is crowded, food is not found for a long time, or the herd lives in fear, the leader picks a new range in a suitable biome and walks there. */
    static final class Migrate extends Goal {
        private final FaunaEntity f; private int next, walked;
        Migrate(FaunaEntity f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE)); next = 1200 + f.getRandom().nextInt(2400); }
        @Override public boolean canUse() {
            if (f.tickCount < next || f.tickCount % 100 != 0 || f.bonded() || f.sitting() || f.isBaby() || !(f.level() instanceof ServerLevel lv)) return false;
            next = f.tickCount + 2400;
            if (leader(f) != f && f.species.herdMax > 1) return false;                                // only the leader decides; the herd follows
            int adults = lv.getEntitiesOfClass(FaunaEntity.class, f.getBoundingBox().inflate(48), q -> q.species == f.species && !q.isBaby()).size();
            return FaunaRules.shouldMigrate(adults, f.species.cellCap * 2, f.forageFails, f.fear);
        }
        @Override public void start() {
            ServerLevel lv = (ServerLevel) f.level(); walked = 0;
            for (int i = 0; i < 12; i++) {
                double a = f.getRandom().nextDouble() * Math.PI * 2, d = FaunaRules.MIGRATE_MIN + f.getRandom().nextInt(FaunaRules.MIGRATE_MAX - FaunaRules.MIGRATE_MIN + 1);
                int x = (int) (f.getX() + Math.cos(a) * d), z = (int) (f.getZ() + Math.sin(a) * d);
                if (!lv.hasChunkAt(new BlockPos(x, 64, z)) || FaunaService.protectedAt(lv, x, z, 8)) continue;
                BlockPos g = surface(lv, x, z);
                if (!lv.getFluidState(g.below()).isEmpty() || FaunaService.fit(lv, g, f.species) < 50) continue;
                f.home = g; f.forageFails = 0; f.fear = 0;
                f.getNavigation().moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0.85);
                return;
            }
        }
        @Override public boolean canContinueToUse() { return ++walked < 600 && !f.getNavigation().isDone(); }
    }

    // ------------------------------------------------------------------ predator
    /** A hungry predator that is awake looks for small prey nearby (never a player) and sets it as target; the melee goal does the rest. */
    static final class Hunt extends Goal {
        private final FaunaEntity f; private int next;
        Hunt(FaunaEntity f) { this.f = f; }
        @Override public boolean canUse() {
            if (f.tickCount < next || f.bonded() || f.getTarget() != null || f.isBaby() || !(f.level() instanceof ServerLevel lv)) return false;
            if (!FaunaRules.hungry(f.hunger) || !awake(f)) return false;
            next = f.tickCount + 40;
            int r = FaunaRules.starving(f.hunger) ? 24 : 16;
            List<FaunaEntity> prey = lv.getEntitiesOfClass(FaunaEntity.class, f.getBoundingBox().inflate(r), q -> q != f && q.isAlive() && FaunaRules.hunts(f.species, q.species) && !q.bonded());
            if (prey.isEmpty()) return false;
            f.setTarget(prey.stream().min(Comparator.comparingDouble(f::distanceToSqr)).get());
            return true;
        }
        @Override public boolean canContinueToUse() { return false; }
    }

    /** Territorial animals warn first (head up, mouth open, ground stomped) and only attack if the intruder keeps coming; they lose interest outside their range. */
    static final class Territory extends Goal {
        private final FaunaEntity f; private int warn;
        Territory(FaunaEntity f) { this.f = f; setFlags(EnumSet.of(Flag.LOOK)); }
        private Player intruder() {
            if (f.bonded() || f.home == null) return null;
            for (Player p : f.level().getEntitiesOfClass(Player.class, f.getBoundingBox().inflate(f.species.alertRadius + 2), q -> !q.isSpectator() && !q.isCreative() && f.startled(q)))
                if (p.blockPosition().distSqr(f.home) < 30 * 30) return p;
            return null;
        }
        @Override public boolean canUse() { return !f.passive && f.tickCount % 10 == 0 && f.getTarget() == null && !f.isBaby() && intruder() != null; }
        @Override public void start() { warn = 0; f.setMode(FaunaEntity.M_ALERT); f.getNavigation().stop(); }
        @Override public boolean canContinueToUse() { Player p = intruder(); return p != null && f.getTarget() == null; }
        @Override public void tick() {
            Player p = intruder();
            if (p == null) return;
            f.getLookControl().setLookAt(p, 30.0F, 30.0F);
            warn++;
            if (warn % 30 == 0) f.playSound(FaunaSounds.get(f.species, FaunaSounds.Ev.STEP), 1.0F, 0.8F);   // the stomp (the warning roar is played by setMode(M_ALERT))
            if (f.distanceToSqr(p) < FaunaRules.attackRadius(f.species) * FaunaRules.attackRadius(f.species) && warn > 40) f.setTarget(p);
        }
        @Override public void stop() { if (f.mode() == FaunaEntity.M_ALERT) f.setMode(FaunaEntity.M_IDLE); }
    }

    /** Wary species stop and watch (head up, still) when a stranger, a Wolgarm or a fight (creature being hurt) is near but not yet close enough to make them flee; the flee goals (higher priority) take over if it comes closer. */
    static final class Watch extends Goal {
        private final FaunaEntity f; private LivingEntity who; private int left, next;
        Watch(FaunaEntity f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        private double radius(Player p) {
            int t = f.trustWith != null && f.trustWith.equals(p.getUUID()) ? f.trust : 0;
            return FaunaRules.alertRadius(f.species, f.boldness(), t, p.isShiftKeyDown(), p.isSprinting());
        }
        @Override public boolean canUse() {
            if (f.tickCount % 10 != 0 || f.tickCount < next || f.getTarget() != null || f.bonded() || f.mode() == FaunaEntity.M_REST || f.mode() == FaunaEntity.M_SIT) return false;
            LivingEntity best = null; double bd = Double.MAX_VALUE;
            for (Player p : f.level().getEntitiesOfClass(Player.class, f.getBoundingBox().inflate(f.species.alertRadius * 2.4), q -> !q.isSpectator() && !q.isCreative())) {
                double r = radius(p), d = f.distanceToSqr(p);
                if (r > 0.5 && d >= r * r && d < r * r * 3.2 && d < bd && f.hasLineOfSight(p)) { best = p; bd = d; }
            }
            // Noise: no sound events are available to mods, so "hearing" is approximated by the signs of a fight nearby: a creature hurt in the last ticks within 12 blocks (not another fauna being scared off).
            if (best == null) for (LivingEntity c : f.level().getEntitiesOfClass(LivingEntity.class, f.getBoundingBox().inflate(12), q -> q != f && !(q instanceof FaunaEntity) && q.hurtTime > 0)) { double d = f.distanceToSqr(c); if (d < bd) { best = c; bd = d; } }
            if (best == null) for (Wolgarm w : f.level().getEntitiesOfClass(Wolgarm.class, f.getBoundingBox().inflate(20))) { double d = f.distanceToSqr(w); if (d < bd) { best = w; bd = d; } }
            who = best; return who != null;
        }
        @Override public void start() { f.getNavigation().stop(); f.setMode(FaunaEntity.M_ALERT); left = 35 + f.getRandom().nextInt(35); next = f.tickCount + 300; }
        @Override public boolean canContinueToUse() { return left > 0 && who != null && who.isAlive() && f.distanceToSqr(who) < 36 * 36; }
        @Override public void tick() { left--; f.getLookControl().setLookAt(who, 40.0F, 40.0F); }
        @Override public void stop() { who = null; if (f.mode() == FaunaEntity.M_ALERT) f.setMode(FaunaEntity.M_IDLE); }
    }

    // ------------------------------------------------------------------ bond
    private static Player ownerOf(FaunaEntity f) {
        UUID o = f.owner();
        return o == null || !(f.level() instanceof ServerLevel lv) ? null : lv.getPlayerByUUID(o);
    }

    /** A bonded companion keeps close to its owner (unless told to stay) and catches up, or appears beside them, when left far behind. */
    static final class FollowOwner extends Goal {
        private final FaunaEntity f; private final double start, speed;
        FollowOwner(FaunaEntity f, double start, double speed) { this.f = f; this.start = start; this.speed = speed; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            Player o = ownerOf(f);
            return o != null && !f.stay && f.getTarget() == null && f.tickCount % 10 == 0 && f.distanceToSqr(o) > start * start;
        }
        @Override public boolean canContinueToUse() { Player o = ownerOf(f); return o != null && !f.stay && f.getTarget() == null && f.distanceToSqr(o) > 9.0; }
        @Override public void tick() {
            Player o = ownerOf(f);
            if (o == null) return;
            if (f.distanceToSqr(o) > 40 * 40 && f.tickCount % 20 == 0 && o.onGround()) { f.setPos(o.getX() + 1.5, o.getY(), o.getZ() + 1.5); f.getNavigation().stop(); return; }
            if (f.tickCount % 10 == 0) f.getNavigation().moveTo(o, speed);
        }
    }

    /** A bonded companion fights whoever hurts its owner or whoever the owner is fighting (never another player or a fellow companion). */
    static final class DefendOwner extends Goal {
        private final FaunaEntity f;
        DefendOwner(FaunaEntity f) { this.f = f; }
        private LivingEntity enemy(Player o) {
            LivingEntity e = o.getLastHurtByMob();
            if (e == null || o.tickCount - o.getLastHurtByMobTimestamp() > 100) e = o.getLastHurtMob();
            if (e == null || !e.isAlive() || e == f || e instanceof Player || (e instanceof FaunaEntity q && q.bonded())) return null;
            return e;
        }
        @Override public boolean canUse() { Player o = ownerOf(f); return o != null && !f.stay && f.tickCount % 10 == 0 && f.getTarget() == null && enemy(o) != null && f.distanceToSqr(o) < 24 * 24; }
        @Override public void start() { Player o = ownerOf(f); if (o != null) f.setTarget(enemy(o)); }
        @Override public boolean canContinueToUse() { return false; }
    }
}
