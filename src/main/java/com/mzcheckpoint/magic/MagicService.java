package com.mzcheckpoint.magic;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.power.PowerService;
import com.mzcheckpoint.power.PowerState;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Magic: mana (regenerates, faster while sneaking still), Od (the life behind it, spent when mana runs out while
 * sneaking), gate strain, casting time and learning by practice. Command: {@code /zeromagia}.
 */
public class MagicService implements ModInitializer {
    private static final int MANA_MAX = 2000, OD_MAX = 200;
    private static AttachmentType<Integer> PRACTICE;
    private static AttachmentType<Integer> STRAIN;
    private static AttachmentType<Boolean> ROLLED;

    private static final class Cast {
        final Spell spell;
        int left;
        final float health;
        Cast(Spell spell, float health) { this.spell = spell; this.left = spell.mana; this.health = health; }
    }

    private static final Map<UUID, Cast> CASTS = new HashMap<>();

    @Override
    public void onInitialize() {
        PRACTICE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "magic_practice"),
                b -> b.persistent(Codec.INT).copyOnDeath());
        STRAIN = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "gate_strain"),
                b -> b.persistent(Codec.INT).copyOnDeath());
        ROLLED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "magic_rolled"),
                b -> b.persistent(Codec.BOOL).copyOnDeath());
        // born with magic: one player in four can use the first Yin spells (decided once per player)
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer p = handler.getPlayer();
            if (p.getAttachedOrElse(ROLLED, false)) return;
            p.setAttached(ROLLED, true);
            if (p.getRandom().nextInt(4) != 0) return;
            for (Spell spell : new Spell[]{Spell.SHAMAK, Spell.MINYA, Spell.MURAK}) learn(p, spell);
        });
        for (Spell spell : Spell.values()) PowerService.ABILITIES.register(spell.id(), 0, p -> begin(p, spell));

        Rewind.PLAYER_STATE.register("magic", p -> p.getAttachedOrElse(STRAIN, 0), (p, snap) -> {
            CASTS.remove(p.getUUID());
            p.setAttached(STRAIN, (Integer) snap);
            SpellEffects.reset(p);
        });
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(Fx.TYPE, Fx.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(MagicService::tick);
        com.mzcheckpoint.menu.Menus.register("teleport", (p, tab) -> new com.mzcheckpoint.menu.MenuPackets.Page("teleport",
                Component.literal("Teletransporte"), java.util.List.of(), 0, java.util.List.of(
                com.mzcheckpoint.menu.Menus.row("Estás en " + p.blockPosition().toShortString()),
                com.mzcheckpoint.menu.Menus.row("Escribe X, Y y Z. Cuesta 5 de maná por bloque.",
                        com.mzcheckpoint.menu.Menus.btn("Viajar", "travel"))),
                java.util.List.of("X", "Y", "Z")), MagicService::teleportMenu);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> CASTS.clear());
        command();
    }

    private static void say(ServerPlayer p, String key, ChatFormatting color, Object... args) {
        p.displayClientMessage(Component.translatable("message.mzcheckpoint.magic." + key, args).withStyle(color), true);
    }

    /** Learns a spell, opening the gate (mana and Od) the first time. */
    public static void learn(ServerPlayer p, Spell spell) {
        PowerState s = PowerService.state(p);
        if (s.max(PowerService.MANA) < MANA_MAX) {
            s.setMax(PowerService.MANA, MANA_MAX);
            s.setCurrent(PowerService.MANA, MANA_MAX);
            s.setMax(PowerService.OD, OD_MAX);
            s.setCurrent(PowerService.OD, OD_MAX);
        }
        if (s.grant(spell.id())) {
            for (int i = 0; i < PowerState.SLOTS; i++)
                if (s.slot(i).isEmpty()) { s.assign(i, spell.id()); break; }
            say(p, "learnt", ChatFormatting.LIGHT_PURPLE, Component.translatable("power.mzcheckpoint.ability." + spell.id()));
        }
        PowerService.sync(p);
    }

    public static int strain(ServerPlayer p) { return p.getAttachedOrElse(STRAIN, 0); }

    /** A spell written down beforehand: no chant and no mana, the price was paid when it was stored. */
    public static boolean castStored(ServerPlayer p, Spell spell) {
        return !SpellEffects.silenced(p) && SpellEffects.cast(p, spell);
    }

    /** Teleportation menu: exact coordinates, 5 mana per block, same cooldown and gate strain as the spell. */
    private static void teleportMenu(ServerPlayer p, String action, java.util.List<String> inputs) {
        if (!action.equals("travel") || inputs.size() < 3 || !PowerService.has(p, Spell.TELEPORTATION.id())) return;
        PowerState s = PowerService.state(p);
        int strain = strain(p);
        if (s.cooldown(Spell.TELEPORTATION.id()) > 0 || strain >= 100 || SpellEffects.silenced(p)) {
            say(p, "failed", ChatFormatting.RED);
            return;
        }
        net.minecraft.world.phys.Vec3 to;
        try {
            to = new net.minecraft.world.phys.Vec3(Integer.parseInt(inputs.get(0).trim()) + 0.5,
                    Integer.parseInt(inputs.get(1).trim()), Integer.parseInt(inputs.get(2).trim()) + 0.5);
        } catch (NumberFormatException e) {
            say(p, "no_target", ChatFormatting.RED);
            return;
        }
        if (!SpellEffects.travel(p, to)) { say(p, "no_target", ChatFormatting.RED); return; }
        if (!p.isCreative()) {
            s.setCooldown(Spell.TELEPORTATION.id(), Spell.TELEPORTATION.cooldown * 20);
            p.setAttached(STRAIN, Math.min(100, strain + 2));
        }
        PowerService.sync(p);
    }

    private static boolean begin(ServerPlayer p, Spell spell) {
        if (SpellEffects.release(p, spell)) return true;       // using an active spell again ends it
        if (CASTS.containsKey(p.getUUID())) {
            CASTS.remove(p.getUUID());
            say(p, "cancelled", ChatFormatting.GRAY);
            return true;
        }
        if (SpellEffects.silenced(p)) { say(p, "nullified", ChatFormatting.RED); return false; }
        if (p.getAttachedOrElse(STRAIN, 0) >= 100) { say(p, "gate_destroyed", ChatFormatting.DARK_RED); return false; }
        CASTS.put(p.getUUID(), new Cast(spell, p.getHealth()));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.PLAYERS, 0.8F, 1.0F);
        say(p, "chant", ChatFormatting.LIGHT_PURPLE, Component.translatable("power.mzcheckpoint.ability." + spell.id()));
        return true;
    }

    /** Takes mana, or (only while sneaking) burns Od for what is missing. */
    static boolean pay(ServerPlayer p, int amount) {
        if (p.isCreative()) return true;
        PowerState s = PowerService.state(p);
        if (s.spend(PowerService.MANA, amount)) return true;
        if (!p.isShiftKeyDown()) return false;
        int rest = amount - s.current(PowerService.MANA);
        if (!s.spend(PowerService.OD, Math.max(1, rest / 10))) return false;
        s.setCurrent(PowerService.MANA, 0);
        return true;
    }

    private static void cast(ServerPlayer p, Spell spell) {
        int strain = p.getAttachedOrElse(STRAIN, 0);
        // a damaged gate fails half of the time
        if (strain >= 75 && p.getRandom().nextBoolean()) { say(p, "failed", ChatFormatting.RED); return; }
        if (!SpellEffects.cast(p, spell)) { say(p, "no_target", ChatFormatting.RED); return; }
        PowerState s = PowerService.state(p);
        if (!p.isCreative()) {
            s.setCooldown(spell.id(), spell.cooldown * 20);
            p.setAttached(STRAIN, Math.min(100, strain + 1 + spell.mana / 200));
        }
        int practice = p.getAttachedOrElse(PRACTICE, 0) + 1;
        p.setAttached(PRACTICE, practice);
        for (Spell next : Spell.values())
            if (next.level == practice) learn(p, next);
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive()) { CASTS.remove(p.getUUID()); continue; }
            Cast c = CASTS.get(p.getUUID());
            boolean changed = false;
            if (c != null) {
                if (p.getHealth() < c.health) {
                    CASTS.remove(p.getUUID());
                    say(p, "interrupted", ChatFormatting.RED);
                } else {
                    int step = Math.min(c.spell.perTick, c.left);
                    int cost = PowerService.has(p, "protection.affinity_yin") ? Math.max(1, step * 3 / 4) : step;
                    if (!pay(p, cost)) {
                        CASTS.remove(p.getUUID());
                        say(p, "no_mana", ChatFormatting.RED);
                    } else {
                        c.left -= step;
                        com.mzcheckpoint.stats.Stats.spentMana(p, step);
                        ((ServerLevel) p.level()).sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1, p.getZ(), 2, 0.4, 0.6, 0.4, 0);
                        if (c.left <= 0) {
                            CASTS.remove(p.getUUID());
                            cast(p, c.spell);
                        }
                    }
                    changed = true;
                }
            }
            if (now % 20 == 0) {
                PowerState s = PowerService.state(p);
                int max = s.max(PowerService.MANA);
                if (max > 0 && c == null && s.current(PowerService.MANA) < max) {
                    boolean meditating = p.isShiftKeyDown() && p.getDeltaMovement().horizontalDistanceSqr() < 0.001;
                    s.setCurrent(PowerService.MANA, Math.min(max, s.current(PowerService.MANA) + max / (meditating ? 10 : 50)));
                    changed = true;
                }
                // the gate recovers one point of strain every 12 seconds
                if (now % 240 == 0 && p.getAttachedOrElse(STRAIN, 0) > 0) p.setAttached(STRAIN, p.getAttachedOrElse(STRAIN, 0) - 1);
            }
            if (changed) PowerService.sync(p);
        }
        SpellEffects.tick(server);
    }

    private static void command() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("zeromagia").requires(RezeroMap::admin)
                .then(Commands.literal("aprender").then(Commands.argument("hechizo", StringArgumentType.word())
                    .suggests((c, b) -> {
                        b.suggest("todos");
                        for (Spell s : Spell.values()) b.suggest(s.name().toLowerCase(Locale.ROOT));
                        return b.buildFuture();
                    })
                    .executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        String name = StringArgumentType.getString(c, "hechizo");
                        if (name.equals("todos")) {
                            for (Spell s : Spell.values()) learn(p, s);
                            return 1;
                        }
                        Spell s = Spell.byName(name);
                        if (s == null) return 0;
                        learn(p, s);
                        return 1;
                    })))
                .then(Commands.literal("sanar").executes(c -> {
                    c.getSource().getPlayerOrException().setAttached(STRAIN, 0);
                    return 1;
                }))));
    }
}
