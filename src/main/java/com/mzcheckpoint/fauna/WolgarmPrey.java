package com.mzcheckpoint.fauna;

import java.util.Comparator;
import java.util.List;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/**
 * Interaction between a Mabeast and the fauna: a Wolgarm with nothing else to do hunts the deer, hares and partridges near it (not companions, not the fox, the
 * frog or the dragon, and never while a player is close enough to deserve its attention). It only picks the target; the Wolgarm's own melee goal does the biting.
 * Added to Wolgarm as one extra low-priority target goal; nothing else of the Wolgarm changes.
 */
public final class WolgarmPrey extends Goal {
    private final PathfinderMob wolf; private int next;
    public WolgarmPrey(PathfinderMob wolf) { this.wolf = wolf; }

    @Override
    public boolean canUse() {
        if (wolf.tickCount < next || wolf.getTarget() != null) return false;
        next = wolf.tickCount + 60 + wolf.getRandom().nextInt(60);
        if (!wolf.level().getEntitiesOfClass(Player.class, wolf.getBoundingBox().inflate(24), p -> !p.isSpectator()).isEmpty()) return false;
        List<FaunaEntity> prey = wolf.level().getEntitiesOfClass(FaunaEntity.class, wolf.getBoundingBox().inflate(14),
            f -> f.isAlive() && !f.bonded() && (f.species == Species.FOREST_DEER || f.species == Species.MOSS_HARE || f.species == Species.STRIPED_PARTRIDGE));
        if (prey.isEmpty()) return false;
        wolf.setTarget(prey.stream().min(Comparator.comparingDouble(wolf::distanceToSqr)).get());
        return true;
    }

    @Override public boolean canContinueToUse() { return false; }
}
