package com.mzcheckpoint.cult;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;

/**
 * Registers the Witch Cult followers: three ranks in male and female forms, plus the rare six-armed champion. Natural appearance is NOT through biome spawn lists but through {@link CultService} (encounters + sites), so population
 * is controlled by caps/cooldowns instead of vanilla mob caps. Spawn eggs are omitted (as for the Mabeasts); use /zerocult.
 * UNVERIFIED APIs: EntityType.Builder.of(factory, category).sized().clientTrackingRange().build(ResourceKey), FabricDefaultAttributeRegistry.register.
 */
public final class CultEntities implements ModInitializer {
    public static EntityType<Cultist.Common> COMMON;
    public static EntityType<Cultist.Adept> ADEPT;
    public static EntityType<Cultist.Leader> LEADER;
    public static EntityType<Cultist.CommonF> COMMON_F;
    public static EntityType<Cultist.AdeptF> ADEPT_F;
    public static EntityType<Cultist.LeaderF> LEADER_F;
    public static EntityType<Cultist.Champion> CHAMPION;

    /** Entity type for a rank and sex (champions have no female form). */
    public static EntityType<? extends Cultist> type(CultRules.Rank r, boolean female) {
        return switch (r) {
            case COMMON -> female ? COMMON_F : COMMON;
            case ADEPT -> female ? ADEPT_F : ADEPT;
            case LEADER -> female ? LEADER_F : LEADER;
            case CHAMPION -> CHAMPION;
        };
    }

    private static <T extends Monster> EntityType<T> reg(String id, EntityType.Builder<T> b) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, b.build(key));
    }

    @Override
    public void onInitialize() {
        COMMON = reg("cultist", EntityType.Builder.of(Cultist.Common::new, MobCategory.MONSTER).sized(0.6F, 2.0F).clientTrackingRange(8));
        ADEPT = reg("cultist_adept", EntityType.Builder.of(Cultist.Adept::new, MobCategory.MONSTER).sized(0.65F, 2.05F).clientTrackingRange(8));
        LEADER = reg("cultist_leader", EntityType.Builder.of(Cultist.Leader::new, MobCategory.MONSTER).sized(0.7F, 2.2F).clientTrackingRange(8));
        COMMON_F = reg("cultist_female", EntityType.Builder.of(Cultist.CommonF::new, MobCategory.MONSTER).sized(0.6F, 2.0F).clientTrackingRange(8));
        ADEPT_F = reg("cultist_adept_female", EntityType.Builder.of(Cultist.AdeptF::new, MobCategory.MONSTER).sized(0.6F, 2.05F).clientTrackingRange(8));
        LEADER_F = reg("cultist_leader_female", EntityType.Builder.of(Cultist.LeaderF::new, MobCategory.MONSTER).sized(0.65F, 2.2F).clientTrackingRange(8));
        CHAMPION = reg("cultist_champion", EntityType.Builder.of(Cultist.Champion::new, MobCategory.MONSTER).sized(0.95F, 2.7F).clientTrackingRange(10));
        FabricDefaultAttributeRegistry.register(COMMON_F, Cultist.attributes(CultRules.Rank.COMMON));
        FabricDefaultAttributeRegistry.register(ADEPT_F, Cultist.attributes(CultRules.Rank.ADEPT));
        FabricDefaultAttributeRegistry.register(LEADER_F, Cultist.attributes(CultRules.Rank.LEADER));
        FabricDefaultAttributeRegistry.register(CHAMPION, Cultist.attributes(CultRules.Rank.CHAMPION));
        FabricDefaultAttributeRegistry.register(COMMON, Cultist.attributes(CultRules.Rank.COMMON));
        FabricDefaultAttributeRegistry.register(ADEPT, Cultist.attributes(CultRules.Rank.ADEPT));
        FabricDefaultAttributeRegistry.register(LEADER, Cultist.attributes(CultRules.Rank.LEADER));
    }
}
