package com.mzcheckpoint.spirit;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mzcheckpoint.map.RezeroMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Puck and Beatrice, the only spirits left from the hahueuh port, as plain allies. The powers, mana, spells, protections and
 * pacts were removed (2026-12-27). {@code /zeroaliado puck|beatrice|despedir} calls or sends away the caller's own ally.
 */
public class SpiritService implements ModInitializer {
    public static EntityType<SpiritEntity> PUCK, BEATRICE;
    private static final Map<UUID, List<SpiritEntity>> SUMMONED = new HashMap<>();

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }

    private static EntityType<SpiritEntity> entity(String name, float width, float height) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
        EntityType<SpiritEntity> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.of(SpiritEntity::new, MobCategory.MISC).sized(width, height).clientTrackingRange(8).build(key));
        FabricDefaultAttributeRegistry.register(type, SpiritEntity.attributes());
        return type;
    }

    @Override
    public void onInitialize() {
        PUCK = entity("puck", 0.4F, 0.7F);
        BEATRICE = entity("beatrice", 0.5F, 1.2F);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> SUMMONED.clear());
        command();
    }

    private static List<SpiritEntity> summoned(ServerPlayer p) {
        List<SpiritEntity> list = SUMMONED.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        list.removeIf(e -> e == null || e.isRemoved());
        return list;
    }

    private static void dismiss(ServerPlayer p) {
        for (SpiritEntity e : summoned(p)) e.discard();
        SUMMONED.remove(p.getUUID());
    }

    private static void call(ServerPlayer p, EntityType<SpiritEntity> type) {
        dismiss(p);                                              // one ally at a time per player
        ServerLevel level = (ServerLevel) p.level();
        SpiritEntity e = new SpiritEntity(type, level);
        e.bind(p);
        e.setPos(p.getX(), p.getY() + 1.5, p.getZ());
        level.addFreshEntity(e);
        SUMMONED.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(e);
    }

    private static void command() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("zeroaliado").requires(RezeroMap::admin)
                .then(Commands.argument("quien", StringArgumentType.word())
                    .suggests((c, b) -> { b.suggest("puck"); b.suggest("beatrice"); b.suggest("despedir"); return b.buildFuture(); })
                    .executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        String who = StringArgumentType.getString(c, "quien");
                        switch (who) {
                            case "puck" -> call(p, PUCK);
                            case "beatrice" -> call(p, BEATRICE);
                            case "despedir" -> dismiss(p);
                            default -> { c.getSource().sendFailure(Component.literal("Opciones: puck, beatrice, despedir.")); return 0; }
                        }
                        c.getSource().sendSuccess(() -> Component.literal(who.equals("despedir") ? "Tu aliado se retira." : "Tu aliado acude."), false);
                        return 1;
                    }))));
    }
}
