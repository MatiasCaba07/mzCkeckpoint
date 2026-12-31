package com.mzcheckpoint.npc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
 * summoned by hand ({@code /summon mzcheckpoint:rem} ...). It stands still, looks at nearby players, is invulnerable, silent and never despawns. Its only dialogue is the story of {@link MathersMansion}.
 * UNVERIFIED APIs: LookAtPlayerGoal(Mob,Class,float), RandomLookAroundGoal(Mob), Mob#setPersistenceRequired, Entity#setInvulnerable, Entity#setSilent.
 */
public final class CharacterNpc extends PathfinderMob {
    private static final String[] GUARD_LINES = {
        "Guardia Real: Bienvenido a la capital. Circule con tranquilidad.",
        "Guardia Real: Los dragones de la entrada son mansos. No los moleste y no le harán nada.",
        "Guardia Real: Todo en orden por aquí. Que tenga buen día.",
        "Guardia Real: Si busca a alguien, pregunte en la ciudad. Yo debo seguir de ronda."};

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

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND && MathersMansion.talk(p, this))
            return InteractionResult.SUCCESS;
        if (key().equals("royal_guard") && hand == InteractionHand.MAIN_HAND) {                      // guardia de la entrada: una frase al azar
            if (!level().isClientSide()) player.displayClientMessage(net.minecraft.network.chat.Component.literal(GUARD_LINES[random.nextInt(GUARD_LINES.length)]), false);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    /** "rem", "ram", "emilia" or "reinhard" (the path of the entity type id). */
    public String key() { return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath(); }
}
