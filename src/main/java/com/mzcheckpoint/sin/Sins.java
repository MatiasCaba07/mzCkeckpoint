package com.mzcheckpoint.sin;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mzcheckpoint.cult.Cultist;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.sloth.SlothService;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;

/** Witch Factors: who bears each sin (one holder per world), how they are obtained and the Sage's Box. */
public class Sins implements ModInitializer {
    public static EntityType<WitchFactorEntity> FACTOR;
    public static Item SAGES_BOX;

    /** What a sin gives and takes. Each authority registers itself. */
    public record Sin(Consumer<ServerPlayer> grant, Predicate<ServerPlayer> has) {}

    private static final Map<String, Sin> SINS = new LinkedHashMap<>();
    private static AttachmentType<Map<String, String>> HOLDERS;

    public static void register(String id, Consumer<ServerPlayer> grant, Predicate<ServerPlayer> has) { SINS.put(id, new Sin(grant, has)); }

    public static String holder(MinecraftServer server, String sin) {
        Map<String, String> m = server.overworld().getAttached(HOLDERS);
        return m == null ? null : m.get(sin);
    }

    private static void setHolder(MinecraftServer server, String sin, String uuid) {
        Map<String, String> m = server.overworld().getAttached(HOLDERS);
        m = m == null ? new HashMap<>() : new HashMap<>(m);
        if (uuid == null) m.remove(sin);
        else m.put(sin, uuid);
        server.overworld().setAttached(HOLDERS, m);
    }

    /** One sin per player. */
    public static boolean canHost(ServerPlayer p, String sin) {
        if (!p.isAlive() || p.isSpectator() || !SINS.containsKey(sin)) return false;
        for (Sin s : SINS.values()) if (s.has().test(p)) return false;
        return true;
    }

    public static void grant(ServerPlayer p, String sin) {
        Sin s = SINS.get(sin);
        if (s == null) return;
        setHolder(p.level().getServer(), sin, p.getUUID().toString());
        s.grant().accept(p);
        p.sendSystemMessage(Component.translatable("message.mzcheckpoint.sin_granted", Component.translatable("sin.mzcheckpoint." + sin))
                .withStyle(ChatFormatting.DARK_PURPLE));
    }

    public static void release(ServerLevel level, Vec3 at, String sin) {
        WitchFactorEntity f = new WitchFactorEntity(FACTOR, level);
        f.setSin(sin);
        f.setPos(at.x, at.y, at.z);
        level.addFreshEntity(f);
    }

    @Override
    public void onInitialize() {
        HOLDERS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "sin_holders"),
                b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING)));
        register("sloth", SlothService::grant, SlothService::isSloth);

        Identifier fid = Identifier.fromNamespaceAndPath("mzcheckpoint", "witch_factor");
        ResourceKey<EntityType<?>> fk = ResourceKey.create(Registries.ENTITY_TYPE, fid);
        FACTOR = Registry.register(BuiltInRegistries.ENTITY_TYPE, fk,
                EntityType.Builder.of(WitchFactorEntity::new, MobCategory.MISC).sized(0.6F, 0.8F).clientTrackingRange(8).build(fk));
        FabricDefaultAttributeRegistry.register(FACTOR, Mob.createMobAttributes());

        ResourceKey<Item> bk = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", "sages_box"));
        SAGES_BOX = Registry.register(BuiltInRegistries.ITEM, bk, new SagesBoxItem(new Item.Properties().setId(bk).stacksTo(1).rarity(Rarity.UNCOMMON)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> e.accept(SAGES_BOX));

        // the Cult's six-armed champion carries Sloth's factor while nobody bears it, and Greed's once somebody does
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof Cultist.Champion) || !(entity.level() instanceof ServerLevel level)) return;
            for (String sin : SINS.keySet())
                if (holder(level.getServer(), sin) == null) {
                    release(level, entity.position().add(0, 1, 0), sin);
                    break;
                }
        });
        registerCommand();
    }

    private void registerCommand() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("zerosin").requires(RezeroMap::admin)
                .then(Commands.literal("otorgar").then(Commands.argument("pecado", StringArgumentType.word())
                    .suggests((c, b) -> { SINS.keySet().forEach(b::suggest); return b.buildFuture(); })
                    .executes(c -> {
                        String sin = StringArgumentType.getString(c, "pecado");
                        if (!SINS.containsKey(sin)) return 0;
                        grant(c.getSource().getPlayerOrException(), sin);
                        return 1;
                    })))
                .then(Commands.literal("liberar").then(Commands.argument("pecado", StringArgumentType.word())
                    .suggests((c, b) -> { SINS.keySet().forEach(b::suggest); return b.buildFuture(); })
                    .executes(c -> {
                        String sin = StringArgumentType.getString(c, "pecado");
                        if (!SINS.containsKey(sin)) return 0;
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        setHolder(p.level().getServer(), sin, null);
                        release((ServerLevel) p.level(), p.position().add(p.getLookAngle().scale(5)).add(0, 1, 0), sin);
                        return 1;
                    })))
                .then(Commands.literal("compatibilidad").then(Commands.argument("n", IntegerArgumentType.integer(0, 100))
                    .executes(c -> {
                        SlothService.setCompatibility(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n"));
                        return 1;
                    })))
                .then(Commands.literal("destruccion").then(Commands.argument("activa", BoolArgumentType.bool())
                    .executes(c -> {
                        SlothService.setDestruction(c.getSource().getServer(), BoolArgumentType.getBool(c, "activa"));
                        c.getSource().sendSuccess(() -> Component.literal("Destrucción de Sekhmet: " + BoolArgumentType.getBool(c, "activa")), true);
                        return 1;
                    })))));
    }
}
