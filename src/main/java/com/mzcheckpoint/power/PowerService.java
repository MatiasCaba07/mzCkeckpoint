package com.mzcheckpoint.power;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.map.RezeroMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Server side of the powers system: persistence, activation, cooldowns, sync and the Return by Death hook. */
public final class PowerService implements ModInitializer {
    public static final String MANA = "mana";
    public static final String OD = "od";

    public static final AbilityBook<ServerPlayer> ABILITIES = new AbilityBook<>();

    /** Ids that can be owned but are not used from a slot (divine protections and other passives). */
    public static final java.util.Set<String> PASSIVES = new java.util.LinkedHashSet<>();

    public static boolean has(ServerPlayer p, String id) {
        PowerState s = p.getAttached(STATE);
        return s != null && s.has(id);
    }

    private static final Codec<PowerState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("granted", List.of()).forGetter(PowerState::granted),
            Codec.STRING.listOf().optionalFieldOf("slots", List.of()).forGetter(PowerState::slots),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("cooldowns", java.util.Map.of()).forGetter(PowerState::cooldowns),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("current", java.util.Map.of()).forGetter(PowerState::currentValues),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("max", java.util.Map.of()).forGetter(PowerState::maxValues)
    ).apply(i, PowerState::new));

    private static AttachmentType<PowerState> STATE;

    public static PowerState state(ServerPlayer p) { return p.getAttachedOrCreate(STATE); }

    @Override
    public void onInitialize() {
        STATE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "power_state"),
                b -> b.persistent(CODEC).copyOnDeath().initializer(PowerState::new));

        PayloadTypeRegistry.playC2S().register(PowerPackets.UseSlot.TYPE, PowerPackets.UseSlot.CODEC);
        PayloadTypeRegistry.playS2C().register(PowerPackets.Sync.TYPE, PowerPackets.Sync.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PowerPackets.UseSlot.TYPE, (payload, context) ->
                context.server().execute(() -> useSlot(context.player(), payload.slot())));

        Rewind.PLAYER_STATE.register("powers", p -> state(p).snapshot(), (p, snap) -> {
            state(p).restore((PowerState.Snapshot) snap);
            sync(p);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.getPlayer()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                PowerState s = p.getAttached(STATE);
                if (s != null && p.isAlive() && s.tick()) sync(p);
            }
        });
        registerCommand();
    }

    private static void useSlot(ServerPlayer p, int slot) {
        if (!p.isAlive() || p.isSpectator()) return;
        PowerState s = state(p);
        String ability = s.slot(slot);
        if (ability.isEmpty()) return;
        AbilityBook.Result r = ABILITIES.use(p, s, ability, (id, t) -> {
            System.out.println("[mzcheckpoint] error en la habilidad " + id + ": " + t);
            t.printStackTrace();
        });
        if (r == AbilityBook.Result.USED) sync(p);
    }

    public static void sync(ServerPlayer p) {
        if (!ServerPlayNetworking.canSend(p, PowerPackets.Sync.TYPE)) return;
        PowerState s = state(p);
        List<PowerPackets.Slot> slots = new ArrayList<>();
        for (String a : s.slots()) slots.add(new PowerPackets.Slot(a, s.cooldown(a)));
        List<PowerPackets.Resource> res = new ArrayList<>();
        s.maxValues().forEach((name, max) -> res.add(new PowerPackets.Resource(name, s.current(name), max)));
        ServerPlayNetworking.send(p, new PowerPackets.Sync(slots, res));
    }

    // ------------------------------------------------------------------ /zeropower (administration and testing)

    private interface Edit { String apply(CommandContext<CommandSourceStack> c, PowerState s) throws CommandSyntaxException; }

    private static int edit(CommandContext<CommandSourceStack> c, Edit e) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        PowerState s = state(p);
        String msg = e.apply(c, s);
        sync(p);
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private static String describe(PowerState s) {
        StringBuilder b = new StringBuilder("Habilidades registradas: " + ABILITIES.ids()
                + "\nTuyas: " + s.granted() + "\nRanuras: " + s.slots() + "\nEnfriamientos (ticks): " + s.cooldowns());
        s.maxValues().forEach((n, m) -> b.append('\n').append(n).append(": ").append(s.current(n)).append('/').append(m));
        return b.toString();
    }

    private static String word(CommandContext<CommandSourceStack> c, String name) { return StringArgumentType.getString(c, name); }
    private static int number(CommandContext<CommandSourceStack> c, String name) { return IntegerArgumentType.getInteger(c, name); }

    private static void registerCommand() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("zeropower").requires(RezeroMap::admin)
                .then(Commands.literal("info").executes(c -> edit(c, (x, s) -> describe(s))))
                .then(Commands.literal("recurso")
                    .then(Commands.argument("nombre", StringArgumentType.word())
                        .suggests((c, b) -> { b.suggest(MANA); b.suggest(OD); return b.buildFuture(); })
                        .then(Commands.literal("max").then(Commands.argument("n", IntegerArgumentType.integer(0, 100000))
                            .executes(c -> edit(c, (x, s) -> { s.setMax(word(x, "nombre"), number(x, "n")); return describe(s); }))))
                        .then(Commands.literal("valor").then(Commands.argument("n", IntegerArgumentType.integer(0, 100000))
                            .executes(c -> edit(c, (x, s) -> { s.setCurrent(word(x, "nombre"), number(x, "n")); return describe(s); }))))))
                .then(Commands.literal("enfriar")
                    .then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("ticks", IntegerArgumentType.integer(0, 72000))
                            .executes(c -> edit(c, (x, s) -> { s.setCooldown(word(x, "id"), number(x, "ticks")); return describe(s); })))))
                .then(Commands.literal("otorgar")
                    .then(Commands.argument("id", StringArgumentType.word())
                        .suggests((c, b) -> { ABILITIES.ids().forEach(b::suggest); PASSIVES.forEach(b::suggest); return b.buildFuture(); })
                        .executes(c -> edit(c, (x, s) -> {
                            String id = word(x, "id");
                            if (!ABILITIES.exists(id) && !PASSIVES.contains(id)) return "No existe la habilidad " + id;
                            s.grant(id);
                            return describe(s);
                        }))))
                .then(Commands.literal("quitar")
                    .then(Commands.argument("id", StringArgumentType.word())
                        .executes(c -> edit(c, (x, s) -> { s.revoke(word(x, "id")); return describe(s); }))))
                .then(Commands.literal("ranura")
                    .then(Commands.argument("n", IntegerArgumentType.integer(1, PowerState.SLOTS))
                        .then(Commands.literal("vaciar")
                            .executes(c -> edit(c, (x, s) -> { s.assign(number(x, "n") - 1, ""); return describe(s); })))
                        .then(Commands.argument("id", StringArgumentType.word())
                            .executes(c -> edit(c, (x, s) -> s.assign(number(x, "n") - 1, word(x, "id"))
                                    ? describe(s) : "No tenés la habilidad " + word(x, "id"))))))));
    }
}
