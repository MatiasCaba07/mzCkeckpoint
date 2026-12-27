package com.mzcheckpoint.protection;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mzcheckpoint.arsenal.DragonSword;
import com.mzcheckpoint.magic.MagicService;
import com.mzcheckpoint.magic.Spell;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.power.PowerService;
import com.mzcheckpoint.power.PowerState;
import com.mzcheckpoint.spirit.SpiritService;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Who carries which protection: the birth roll, the unique ones and {@code /zerobendicion}. */
public class Protections implements ModInitializer {
    private static AttachmentType<Boolean> ROLLED;
    private static AttachmentType<Map<String, String>> UNIQUE;

    @Override
    public void onInitialize() {
        ROLLED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "protection_rolled"),
                b -> b.persistent(Codec.BOOL).copyOnDeath());
        UNIQUE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "protection_holders"),
                b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING)));
        for (Protection p : Protection.values()) PowerService.PASSIVES.add(p.id());

        // born once: 25 % receive one, and every further one is 10 points less likely
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (player.getAttachedOrElse(ROLLED, false)) return;
            player.setAttached(ROLLED, true);
            for (int chance = 25; chance > 0 && player.getRandom().nextInt(100) < chance; chance -= 10) roll(player);
        });
        command();
    }

    public static boolean has(LivingEntity e, Protection protection) {
        return e instanceof ServerPlayer p && PowerService.has(p, protection.id());
    }

    private static String holder(MinecraftServer server, Protection p) {
        Map<String, String> m = server.overworld().getAttached(UNIQUE);
        return m == null ? null : m.get(p.id());
    }

    private static void setHolder(MinecraftServer server, Protection p, String uuid) {
        Map<String, String> m = server.overworld().getAttached(UNIQUE);
        m = m == null ? new HashMap<>() : new HashMap<>(m);
        if (uuid == null) m.remove(p.id());
        else m.put(p.id(), uuid);
        server.overworld().setAttached(UNIQUE, m);
    }

    /** A random protection the player does not have (unique ones only while free). */
    public static Protection roll(ServerPlayer player) {
        for (int attempt = 0; attempt < 40; attempt++) {
            Protection.Rarity tier = Protection.tier(player.getRandom().nextInt(24));
            List<Protection> pool = new ArrayList<>();
            for (Protection p : Protection.values())
                if (p.rarity == tier && !has(player, p) && (!p.unique || holder(player.level().getServer(), p) == null)) pool.add(p);
            if (pool.isEmpty()) continue;
            Protection chosen = pool.get(player.getRandom().nextInt(pool.size()));
            grant(player, chosen);
            return chosen;
        }
        return null;
    }

    public static void grant(ServerPlayer player, Protection p) {
        PowerState s = PowerService.state(player);
        if (p.unique) {
            String old = holder(player.level().getServer(), p);
            if (old != null && !old.equals(player.getStringUUID())) {
                ServerPlayer previous = player.level().getServer().getPlayerList().getPlayer(UUID.fromString(old));
                if (previous != null) revoke(previous, p);
            }
            setHolder(player.level().getServer(), p, player.getStringUUID());
        }
        if (!s.grant(p.id())) return;
        ProtectionActives.give(player, s, p);
        if (p == Protection.SWORD_SAINT && !player.getInventory().contains(new ItemStack(DragonSword.REID)))
            player.getInventory().add(new ItemStack(DragonSword.REID));
        if (p == Protection.GATHERING_SPIRITS) SpiritService.awaken(player);
        if (p == Protection.SORCERY)
            for (Spell spell : Spell.values()) MagicService.learn(player, spell);
        player.sendSystemMessage(Component.translatable("message.mzcheckpoint.protection.granted",
                Component.translatable("protection.mzcheckpoint." + p.name().toLowerCase(Locale.ROOT)))
                .withStyle(p.rarity == Protection.Rarity.DIVINE ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD));
        PowerService.sync(player);
    }

    public static void revoke(ServerPlayer player, Protection p) {
        PowerState s = PowerService.state(player);
        s.revoke(p.id());
        ProtectionActives.take(s, p);
        if (p.unique && player.getStringUUID().equals(holder(player.level().getServer(), p))) setHolder(player.level().getServer(), p, null);
        ProtectionPassives.clear(player);
        PowerService.sync(player);
    }

    private static void command() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("zerobendicion").requires(RezeroMap::admin)
                .then(Commands.literal("otorgar").then(Commands.argument("nombre", StringArgumentType.word())
                    .suggests((c, b) -> { for (Protection p : Protection.values()) b.suggest(p.name().toLowerCase(Locale.ROOT)); return b.buildFuture(); })
                    .executes(c -> {
                        Protection p = Protection.byName(StringArgumentType.getString(c, "nombre"));
                        if (p == null) return 0;
                        grant(c.getSource().getPlayerOrException(), p);
                        return 1;
                    })))
                .then(Commands.literal("quitar").then(Commands.argument("nombre", StringArgumentType.word())
                    .executes(c -> {
                        Protection p = Protection.byName(StringArgumentType.getString(c, "nombre"));
                        if (p == null) return 0;
                        revoke(c.getSource().getPlayerOrException(), p);
                        return 1;
                    })))
                .then(Commands.literal("azar").executes(c -> roll(c.getSource().getPlayerOrException()) == null ? 0 : 1))));
    }
}
