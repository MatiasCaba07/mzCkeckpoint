package com.mzcheckpoint.stats;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.power.PowerService;
import com.mzcheckpoint.power.PowerState;
import com.mzcheckpoint.protection.Protection;
import com.mzcheckpoint.protection.ProtectionPassives;
import com.mzcheckpoint.protection.Protections;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The six trainable attributes of hahueuh 2.6.3 (NoiiLive): they grow by doing and are never lost by Return by
 * Death. Protections lend levels on top. Command {@code /zerostats}.
 */
public class Stats implements ModInitializer {
    private static final String[] NAMES = {"tenacity", "fortitude", "strength", "reflexes", "magic", "combat"};
    private static final int TENACITY = 0, FORTITUDE = 1, STRENGTH = 2, REFLEXES = 3, MAGIC = 4, COMBAT = 5;
    private static final int PER_LEVEL = 100, MAX_LEVEL = 100, BASE_MANA = 2000;
    private static AttachmentType<List<Integer>> XP;

    @Override
    public void onInitialize() {
        XP = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "stat_xp"),
                b -> b.persistent(Codec.INT.listOf()).copyOnDeath());
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof ServerPlayer p) {
                if (blocked) gain(p, FORTITUDE, 3);
                if (taken > 0) gain(p, TENACITY, (int) (taken * 2));
            }
            if (taken > 0 && source.getEntity() instanceof ServerPlayer p && p != entity)
                gain(p, p.getMainHandItem().isEmpty() ? STRENGTH : COMBAT, (int) (taken * 2));
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (player instanceof ServerPlayer p && p.getMainHandItem().isEmpty() && state.getDestroySpeed(level, pos) > 0)
                gain(p, STRENGTH, 2);
        });
        ServerTickEvents.END_SERVER_TICK.register(Stats::tick);
        command();
    }

    private static List<Integer> xp(ServerPlayer p) {
        List<Integer> list = new ArrayList<>(p.getAttachedOrElse(XP, List.of()));
        while (list.size() < NAMES.length) list.add(0);
        return list;
    }

    private static void gain(ServerPlayer p, int stat, int amount) {
        if (amount <= 0 || p.isCreative()) return;
        if (Protections.has(p, Protection.TRAINING) || Protections.has(p, Protection.INSTRUCTION)) amount *= 2;
        else if (p.hasEffect(MobEffects.LUCK)) amount = amount * 3 / 2;       // taught by somebody
        List<Integer> list = xp(p);
        list.set(stat, Math.min(MAX_LEVEL * PER_LEVEL, list.get(stat) + amount));
        p.setAttached(XP, list);
    }

    /** One line per attribute, for the menu. */
    public static List<Component> summary(ServerPlayer p) {
        List<Integer> xp = xp(p);
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++)
            lines.add(Component.translatable("stat.mzcheckpoint." + NAMES[i])
                    .append(": " + xp.get(i) / PER_LEVEL + " / " + MAX_LEVEL));
        return lines;
    }

    /** Mana spent casting trains magic. */
    public static void spentMana(ServerPlayer p, int mana) {
        if (p.getRandom().nextInt(100) < mana * 8 % 100) gain(p, MAGIC, mana * 8 / 100 + 1);
        else gain(p, MAGIC, mana * 8 / 100);
    }

    private static void modify(ServerPlayer p, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation op) {
        AttributeInstance i = p.getAttribute(attribute);
        if (i == null) return;
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "stat_" + name);
        AttributeModifier current = i.getModifier(id);
        if (current != null && current.amount() == amount) return;
        i.removeModifier(id);
        if (amount != 0) i.addTransientModifier(new AttributeModifier(id, amount, op));
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            if (p.isSprinting()) gain(p, REFLEXES, 3);
            List<Integer> xp = xp(p);
            int lent = ProtectionPassives.levels(p, (ServerLevel) p.level());
            double[] f = new double[NAMES.length];
            for (int i = 0; i < f.length; i++) f[i] = (xp.get(i) / PER_LEVEL + (i == MAGIC ? 0 : lent)) / (double) MAX_LEVEL;
            var add = AttributeModifier.Operation.ADD_VALUE;
            var times = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            modify(p, Attributes.MAX_HEALTH, "health", Math.floor(22.5 * f[TENACITY]), add);
            modify(p, Attributes.ARMOR, "armor", 10 * f[FORTITUDE], add);
            modify(p, Attributes.ARMOR_TOUGHNESS, "toughness", 8 * f[FORTITUDE], add);
            modify(p, Attributes.ATTACK_DAMAGE, "fist", p.getMainHandItem().isEmpty() ? 3 * f[STRENGTH] : 0, add);
            modify(p, Attributes.ATTACK_DAMAGE, "combat", 0.9 * f[COMBAT], times);
            modify(p, Attributes.ATTACK_SPEED, "attack_speed", 0.75 * f[REFLEXES] + 0.525 * f[COMBAT], times);
            modify(p, Attributes.MOVEMENT_SPEED, "speed", 0.375 * f[REFLEXES], times);
            modify(p, Attributes.JUMP_STRENGTH, "jump", 0.6 * f[STRENGTH], times);
            modify(p, Attributes.FALL_DAMAGE_MULTIPLIER, "fall", -0.75 * Math.min(1, f[STRENGTH]), times);
            PowerState s = PowerService.state(p);
            int want = (int) (BASE_MANA * (1 + 1.5 * f[MAGIC]));
            if (s.max(PowerService.MANA) > 0 && s.max(PowerService.MANA) != want) {
                s.setMax(PowerService.MANA, want);
                PowerService.sync(p);
            }
        }
    }

    private static void command() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("zerostats")
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    List<Integer> xp = xp(p);
                    for (int i = 0; i < NAMES.length; i++) {
                        int stat = i;
                        c.getSource().sendSuccess(() -> Component.translatable("stat.mzcheckpoint." + NAMES[stat])
                                .append(": " + xp.get(stat) / PER_LEVEL), false);
                    }
                    return 1;
                })
                .then(Commands.literal("fijar").requires(RezeroMap::admin)
                    .then(Commands.argument("atributo", StringArgumentType.word())
                        .suggests((c, b) -> { for (String n : NAMES) b.suggest(n); return b.buildFuture(); })
                        .then(Commands.argument("nivel", IntegerArgumentType.integer(0, MAX_LEVEL))
                            .executes(c -> {
                                int i = Arrays.asList(NAMES).indexOf(StringArgumentType.getString(c, "atributo"));
                                if (i < 0) return 0;
                                ServerPlayer p = c.getSource().getPlayerOrException();
                                List<Integer> list = xp(p);
                                list.set(i, IntegerArgumentType.getInteger(c, "nivel") * PER_LEVEL);
                                p.setAttached(XP, list);
                                return 1;
                            }))))));
    }
}
