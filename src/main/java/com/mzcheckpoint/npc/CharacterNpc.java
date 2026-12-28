package com.mzcheckpoint.npc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A plain character NPC (Rem, Ram, Emilia, Reinhard): one class, four entity types (see {@link NpcEntities}). It does NOT spawn naturally: it exists only when
 * summoned by hand ({@code /summon mzcheckpoint:rem} ...). It stands still, looks at nearby players, is invulnerable, silent and never despawns. No dialogue yet.
 * UNVERIFIED APIs: LookAtPlayerGoal(Mob,Class,float), RandomLookAroundGoal(Mob), Mob#setPersistenceRequired, Entity#setInvulnerable, Entity#setSilent.
 */
public final class CharacterNpc extends PathfinderMob {
    public CharacterNpc(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
        setSilent(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    /** "rem", "ram", "emilia" or "reinhard" (the path of the entity type id). */
    public String key() { return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath(); }
}
