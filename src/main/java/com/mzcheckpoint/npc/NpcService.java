package com.mzcheckpoint.npc;

import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.campaign.ArcService;
import com.mzcheckpoint.cult.Cultist;
import com.mzcheckpoint.dialogue.Conversation;
import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.dialogue.TalkPayload;
import com.mzcheckpoint.echidna.DialogueMenuPayload;
import com.mzcheckpoint.leviathan.SceneCamPayload;
import com.mzcheckpoint.mabeast.BarkBeast;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import com.mzcheckpoint.worldgen.RezeroCommand;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.minecraft.ChatFormatting;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Los vecinos en el servidor: registro, aparición única en Valdoria, conversaciones (una por jugador), misiones y su regreso
 * con Return by Death. Solo existen en mundos con la campaña iniciada. No modifica bloques.
 */
public final class NpcService implements ModInitializer {
    public static final Map<String, EntityType<NpcEntity>> TYPES = new LinkedHashMap<>();

    private static final double REACH = 6.0;
    /** Recuerdo que marca un Return by Death todavía no comentado por ese vecino. */
    private static final String RETURNED = "volvio";
    /** Último día en que cada jugador fue recibido en un local. */
    private static final Map<UUID, Long> welcomed = new HashMap<>();

    private static final class Session {
        UUID entity;
        NpcProfile profile;
        Conversation talk;
        boolean done;
        /** La charla empezó sin alarma: si suena una, se corta para que el jugador pueda correr. */
        boolean calm;
    }

    private static final Map<UUID, Session> sessions = new HashMap<>();
    private static final Map<String, Integer> missing = new HashMap<>();
    private static int ticks;

    @Override
    public void onInitialize() {
        for (NpcProfile profile : NpcProfiles.ALL) {
            String id = profile.id();
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "npc_" + id));
            EntityType<NpcEntity> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<NpcEntity>of((t, level) -> new NpcEntity(t, level, id), MobCategory.MISC)
                    .sized(0.65F, 1.9F).clientTrackingRange(10).build(key));
            FabricDefaultAttributeRegistry.register(type, NpcEntity.attributes(profile.size()));
            TYPES.put(id, type);
        }
        PayloadTypeRegistry.playS2C().register(QuestPayload.TYPE, QuestPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(TalkPayload.TYPE, TalkPayload.CODEC);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof LeviathanEntity whale && !whale.isClone() && !whale.isCine() && whale.level() instanceof ServerLevel level
                && ArcService.campaignStarted(level.getServer())) LifausArc.whaleDied(level);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Quests.forget(handler.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> reset());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
        ServerTickEvents.END_SERVER_TICK.register(NpcService::tick);
        ElsaFight.register();
        CapitalArc.register();
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> close(server, handler.getPlayer().getUUID()));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p) close(p.level().getServer(), p.getUUID());
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator()) return InteractionResult.PASS;
            return objective(p, hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });
        // la confianza y las misiones retroceden con Return by Death; los recuerdos no
        Rewind.PLAYER_STATE.register("npc", NpcService::snapshot, NpcService::restore);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zeronpc")
                .then(Commands.literal("pick").then(Commands.argument("id", StringArgumentType.word()).executes(ctx -> {
                    pick(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "id"));
                    return 1;
                })))
                .then(Commands.literal("next").executes(ctx -> {
                    next(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("salir").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    close(ctx.getSource().getServer(), p.getUUID());
                    return 1;
                }))
                .then(Commands.literal("arco2").requires(RezeroCommand::allowed).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = NpcStore.update(ctx.getSource().getServer(), d -> d.story(p.getUUID(), 22));
                    ctx.getSource().sendSuccess(() -> Component.literal(ok
                        ? "Arco 1 dado por terminado. Acércate al pueblo Mathers." : "No se pudo guardar."), false);
                    return 1;
                }))
                .then(Commands.literal("mansion").requires(RezeroCommand::allowed).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = NpcStore.update(ctx.getSource().getServer(), d -> {
                        d.story(p.getUUID(), 35);
                        d.loop(p.getUUID(), 0);
                    });
                    ctx.getSource().sendSuccess(() -> Component.literal(ok
                        ? "Capítulo 1 del Arco 2 dado por terminado. Acércate a la puerta de la mansión." : "No se pudo guardar."), false);
                    return 1;
                }))
                .then(Commands.literal("arco3").requires(RezeroCommand::allowed).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    if (NpcStore.get(ctx.getSource().getServer()) != null) MathersArc3.start(p, ctx.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("capital").requires(RezeroCommand::allowed).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = NpcStore.update(ctx.getSource().getServer(), d -> {
                        d.story(p.getUUID(), 50);
                        d.loop(p.getUUID(), 0);
                    });
                    ctx.getSource().sendSuccess(() -> Component.literal(ok
                        ? "Arco 2 dado por terminado. Usa /rezero tp lugunica y ve a la entrada sur." : "No se pudo guardar."), false);
                    return 1;
                }))
                .then(Commands.literal("ruina").requires(RezeroCommand::allowed).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = NpcStore.update(ctx.getSource().getServer(), d -> {
                        d.story(p.getUUID(), 70);
                        d.loop(p.getUUID(), 0);
                    });
                    ctx.getSource().sendSuccess(() -> Component.literal(ok
                        ? "Arco 3 adelantado al regreso. Al acercarte, Valdoria se destruye." : "No se pudo guardar."), false);
                    return 1;
                }))
                .then(Commands.literal("arco4").requires(RezeroCommand::allowed).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = NpcStore.update(ctx.getSource().getServer(), d -> {
                        d.ruined = true;
                        d.story(p.getUUID(), 72);
                        d.loop(p.getUUID(), 0);
                    });
                    ctx.getSource().sendSuccess(() -> Component.literal(ok
                        ? "Arco 3 dado por terminado. Ve a la entrada oeste de Valdoria." : "No se pudo guardar."), false);
                    return 1;
                }))
                .then(Commands.literal("arco5").requires(RezeroCommand::allowed).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = NpcStore.update(ctx.getSource().getServer(), d -> {
                        d.ruined = true;
                        d.story(p.getUUID(), 80);
                        d.loop(p.getUUID(), 0);
                    });
                    ctx.getSource().sendSuccess(() -> Component.literal(ok
                        ? "Arco 4 dado por terminado. Viaja al Gran Árbol (mira el panel de misiones)." : "No se pudo guardar."), false);
                    return 1;
                }))
                .then(Commands.literal("restaurar").requires(RezeroCommand::allowed).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    NpcStore.update(ctx.getSource().getServer(), d -> {
                        if (d.story(p.getUUID()) >= 70) d.story(p.getUUID(), 69);
                    });
                    int chunks = ValdoriaRuin.restore(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Valdoria reconstruida en " + chunks
                        + " chunks cargados. Si falta alguna parte, acércate y repite."), false);
                    return 1;
                }))
                .then(Commands.literal("donde").requires(RezeroCommand::allowed).executes(ctx -> {
                    MinecraftServer server = ctx.getSource().getServer();
                    for (NpcProfile profile : NpcProfiles.ALL) {
                        ValdoriaSite.Site site = NpcSites.of(server, profile);
                        String text = profile.name() + " (" + profile.role() + "): ";
                        if (site == null) text += "sin pueblo";
                        else {
                            NpcProfile.Spot s = profile.stopAt(server.overworld().getDayTime()).spots().get(0);
                            text += "su puesto ahora es " + (site.x() + s.x()) + " " + (site.y() + s.y()) + " " + (site.z() + s.z());
                        }
                        String line = text;
                        ctx.getSource().sendSuccess(() -> Component.literal(line), false);
                    }
                    return 1;
                }))));
    }

    private static void reset() {
        sessions.clear();
        missing.clear();
        welcomed.clear();
        ticks = 0;
        TownLife.reset();
        StoryEvents.reset();
        MathersArc.reset();
        MathersMansion.reset();
        ThreatFight.reset();
        Quests.reset();
        NpcStore.forget();
    }

    // ------------------------------------------------------------------ aparición

    private static void tick(MinecraftServer server) {
        tickSessions(server);
        ElsaFight.tick(server);
        if (ArcService.campaignStarted(server)) {
            MathersMansion.playScenes(server);
            StoryEvents.playMeetings(server);
        }
        if (ticks % 1200 == 600) surveyGarden(server);
        ThreatFight.tick(server);
        if (ticks % 20 == 13) Quests.tick(server);
        if (ticks % 20 == 7 && ArcService.campaignStarted(server)) {
            TownLife.tick(server);
            StoryEvents.tick(server);
            MathersArc.tick(server);
            MathersMansion.tick(server);
        }
        if (++ticks % 100 != 0 || !ArcService.campaignStarted(server)) return;
        NpcData data = NpcStore.get(server);
        if (data == null) return;
        ServerLevel level = server.overworld();
        for (NpcProfile profile : NpcProfiles.ALL) {
            // tras la destrucción de Valdoria no queda ningún vecino (Serah reaparece en el Arco 4)
            if (data.ruined && !NpcSites.isMathers(profile)) {
                // a Serah la manejan los Arcos 4 y 5
                if (profile.id().equals("serah") && server.getPlayerList().getPlayers().stream()
                    .anyMatch(p -> data.story(p.getUUID()) >= 73)) continue;
                UUID old = data.entities.get(profile.id());
                if (old != null && level.getEntity(old) instanceof NpcEntity gone) {
                    NpcStore.update(server, d -> d.entities.remove(profile.id()));
                    gone.discard();
                }
                continue;
            }
            ValdoriaSite.Site site = NpcSites.of(server, profile);
            if (site == null) continue;
            NpcProfile.Visit visit = profile.visit();
            UUID known = data.entities.get(profile.id());
            Entity found = known == null ? null : level.getEntity(known);
            boolean expected = visit == null || visit.present(level.getDayTime());
            // un viajero se va cuando termina su visita y ya llegó al camino (o se le hizo muy tarde)
            if (!expected && found instanceof NpcEntity leaving && leaving.talkers.isEmpty()) {
                BlockPos road = new BlockPos(site.x() + visit.road().x(), site.y() + visit.road().y(), site.z() + visit.road().z());
                long late = Math.floorMod(level.getDayTime(), 24000L) - visit.leave();
                if (leaving.blockPosition().closerThan(road, 4.0) || late < 0 || late > 1500) {
                    NpcStore.update(server, d -> d.entities.remove(profile.id()));
                    leaving.discard();
                }
                continue;
            }
            // los viajeros aparecen por el camino; los demás, en su puesto
            NpcProfile.Spot stop = visit != null ? visit.road() : profile.stopAt(level.getDayTime()).spots().get(0);
            BlockPos at = new BlockPos(site.x() + stop.x(), site.y() + stop.y(), site.z() + stop.z());
            if (!expected || !level.hasChunk(at.getX() >> 4, at.getZ() >> 4) || found != null && found.isAlive()) {
                missing.remove(profile.id());
                continue;
            }
            // las entidades se cargan después que el chunk: esperar antes de darlo por perdido
            if (missing.merge(profile.id(), 1, Integer::sum) < 3) continue;
            NpcEntity npc = new NpcEntity(TYPES.get(profile.id()), level, profile.id());
            npc.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            npc.setYRot(stop.yaw());
            npc.setCustomName(Component.literal(profile.title()));
            UUID id = npc.getUUID();
            if (NpcStore.update(server, d -> d.entities.put(profile.id(), id))) level.addFreshEntity(npc);
            missing.remove(profile.id());
        }
    }

    /** Una entidad que no es la registrada para su personaje sobra (copia vieja). */
    static boolean stale(NpcEntity npc) {
        MinecraftServer server = npc.level().getServer();
        NpcData data = server == null ? null : NpcStore.get(server);
        return data != null && !npc.getUUID().equals(data.entities.get(npc.npcId()));
    }

    // ------------------------------------------------------------------ conversación

    /** Tras la destrucción los vecinos ya no saludan. */
    static boolean ruined(NpcEntity npc) {
        MinecraftServer server = npc.level().getServer();
        NpcData data = server == null ? null : NpcStore.get(server);
        return data != null && data.ruined && !NpcSites.isMathers(npc.profile());
    }

    static void talk(ServerPlayer p, NpcEntity npc) {
        MinecraftServer server = p.level().getServer();
        NpcProfile profile = npc.profile();
        if (p.isSpectator() || profile == null || sessions.containsKey(p.getUUID()) || MathersMansion.busy(p) || StoryEvents.busy(p)) return;
        if (NpcStore.get(server) == null) {
            p.displayClientMessage(Component.literal("npc.properties está dañado: los vecinos no pueden conversar."), false);
            return;
        }
        NpcData after = NpcStore.get(server);
        if (after.ruined && profile.id().equals("serah")) {
            AshesArc.talk(p, after);
            return;
        }
        Session s = new Session();
        s.entity = npc.getUUID();
        s.profile = profile;
        Conversation.Content content = profile.script().content(() -> context(p, npc, profile));
        s.talk = new Conversation(content, new Conversation.Out() {
            @Override public void line(Conversation.Line line) { say(p, npc, profile, line); }

            @Override
            public void menu(String prompt, List<Conversation.Choice> choices) { menuFor(p, npc, profile, prompt, choices); }

            @Override public void nodeStarted(String node) { enter(p, npc, profile, node); }

            @Override public void finished() { s.done = true; }
        });
        s.calm = !npc.alarmed();
        sessions.put(p.getUUID(), s);
        DialogueNet.hold(p, 40, true);
        // llegar es un hecho: se anota la primera vez que alguien habla con un vecino
        NpcData known = NpcStore.get(server).copy();
        if (NpcProfiles.ALL.stream().noneMatch(n -> known.progress(n.id(), p.getUUID()).met))
            record(server, VillageLog.Type.ARRIVAL, p.getScoreboardName(), witnesses(npc));
        npc.talkers.add(p.getUUID());
        s.talk.start();
    }

    private static NpcScript.Context context(ServerPlayer p, NpcEntity npc, NpcProfile profile) {
        MinecraftServer server = p.level().getServer();
        NpcData data = NpcStore.get(server).copy();
        long time = Math.floorMod(server.overworld().getDayTime(), 24000L);
        // lo que sabe de este jugador sale solo de lo que presenció o le contaron
        List<VillageLog.Known> knowledge = data.log.knowledge(profile.id());
        String player = p.getScoreboardName();
        Set<String> helpedWhom = new LinkedHashSet<>();
        boolean heardOf = false;
        for (VillageLog.Known k : knowledge) {
            String about = k.entry().data();
            if (k.entry().type() == VillageLog.Type.ARRIVAL && about.equals(player)) heardOf = true;
            if (k.entry().type() == VillageLog.Type.QUEST && about.endsWith("|" + player)) {
                heardOf = true;
                String whom = about.substring(0, about.indexOf('|'));
                if (!whom.equals(profile.id())) helpedWhom.add(whom);
            }
        }
        Set<String> memories = data.memories(profile.id(), p.getUUID());
        return new NpcScript.Context(data.progress(profile.id(), p.getUUID()), memories, time >= 13000, armed(p),
            ArcService.discovered(server, p.getUUID()), memories.contains(RETURNED), npc.alarmed(), helpedWhom.size(), heardOf ? 1 : 0,
            coal(p), count(p, Items.IRON_INGOT), day(server), knowledge,
            data.story(p.getUUID()), data.story(p.getUUID()) >= 23 ? MathersArc.slot(p) >= 0 : parcelSlot(p, data.story(p.getUUID())) >= 0,
            count(p, ItemTags.SMALL_FLOWERS), data.patrol(p.getUUID()),
            count(p, ItemTags.LOGS), pitch(p));
    }

    private static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    /** La casilla donde lleva el encargo de esa etapa (comida o frascos), o -1. */
    private static int parcelSlot(ServerPlayer p, int stage) {
        Item item = stage >= 3 ? Items.GLASS_BOTTLE : Items.BREAD;
        String name = stage >= 3 ? Story.SUPPLIES : Story.PARCEL;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item) && s.getHoverName().getString().equals(name)) return i;
        }
        return -1;
    }

    private static int pitch(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.MAGMA_CREAM) && s.getHoverName().getString().equals(BarkBeast.PITCH)) n += s.getCount();
        }
        return n;
    }

    private static void give(ServerPlayer p, Item item, String name) { give(p, item, name, 1); }

    private static void give(ServerPlayer p, Item item, String name, int count) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    private static int count(ServerPlayer p, TagKey<Item> tag) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(tag)) n += s.getCount();
        }
        return n;
    }

    private static void take(ServerPlayer p, TagKey<Item> tag, int count) {
        for (int i = 0; i < p.getInventory().getContainerSize() && count > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.is(tag)) continue;
            int used = Math.min(count, s.getCount());
            s.shrink(used);
            count -= used;
        }
    }

    /** Avanza la historia principal según el tema elegido, si se cumple lo que pide. */
    private static void story(ServerPlayer p, NpcEntity npc, String node) {
        MinecraftServer server = p.level().getServer();
        if (node.startsWith("mz_")) {
            MathersArc.topic(p, server, node);
            return;
        }
        int stage = NpcStore.get(server).story(p.getUUID()), next = Story.after(node, stage);
        if (node.equals("patrol")) {
            NpcStore.update(server, d -> { if (d.patrol(p.getUUID()) == 0) d.patrol(p.getUUID(), 1); });
            return;
        }
        if (node.equals("pitch")) {
            if (stage == 20 && pitch(p) == 0) give(p, Items.MAGMA_CREAM, BarkBeast.PITCH, Story.PITCH);
            return;
        }
        int parcel = parcelSlot(p, stage);
        boolean again = parcel < 0 && (node.equals("errand_lost") && stage == 2 || node.equals("errand_liria_lost") && stage == 4);
        if (next == stage && !again) return;
        boolean handsOver = node.equals("delivery") || node.equals("supplies");
        if (handsOver && parcel < 0) return;
        if (node.equals("herbs") && count(p, ItemTags.SMALL_FLOWERS) < Story.FLOWERS) return;
        if (node.equals("barricades") && count(p, ItemTags.LOGS) < Story.LOGS) return;
        if (next != stage && !NpcStore.update(server, d -> d.story(p.getUUID(), next))) return;
        if (handsOver) p.getInventory().getItem(parcel).shrink(1);
        if (node.equals("herbs")) take(p, ItemTags.SMALL_FLOWERS, Story.FLOWERS);
        if (node.startsWith("errand")) {
            if (next >= 3) give(p, Items.GLASS_BOTTLE, Story.SUPPLIES);
            else give(p, Items.BREAD, Story.PARCEL);
        }
        if (node.equals("sort2_ok")) give(p, Items.HONEY_BOTTLE, Story.REMEDY);
        if (node.equals("barricades")) {
            take(p, ItemTags.LOGS, Story.LOGS);
            give(p, Items.MAGMA_CREAM, BarkBeast.PITCH, Story.PITCH);
        }
        if (node.equals("lodging") || node.equals("stay")) arrivalScene(p, npc);
        String title = next == stage ? null : Story.title(next);
        if (title != null) p.displayClientMessage(Component.literal(title), true);
    }

    /** «Un lugar donde quedarse»: el pueblo, la posada y la mirada de Alden mientras habla. */
    private static void arrivalScene(ServerPlayer p, NpcEntity alden) {
        ValdoriaSite.Site site = ValdoriaSite.get(p.level().getServer());
        if (site == null || !ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) return;
        double x = site.x(), y = site.y(), z = site.z();
        SceneScript s = new SceneScript();
        // la plaza y sus calles, y la posada desde arriba
        s.add(new SceneScript.Shot(70).cam(x - 14, y + 18, z + 30, x + 4, y + 15, z + 22).look(x, y + 2, z, x + 10, y + 2, z - 6)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(60).cam(x + 6, y + 10, z + 8, x + 14, y + 8, z + 2).look(x + 26, y + 3, z - 14, x + 26, y + 3, z - 14));
        // Alden observa al viajero
        Vec3 a = alden.getEyePosition(), v = p.getEyePosition();
        Vec3 side = v.subtract(a).multiply(1, 0, 1).normalize();
        Vec3 from = v.add(side.scale(0.8)).add(-side.z * 0.7, 0.2, side.x * 0.7);
        s.add(new SceneScript.Shot(80).cam(from.x, from.y, from.z, from.x, from.y, from.z).look(a.x, a.y, a.z, a.x, a.y, a.z)
            .fov(1.0F, 0.85F));
        com.mzcheckpoint.cinematic.SceneShield.on(p, s.total());
        ServerPlayNetworking.send(p, new SceneCamPayload(s));
    }

    private static void take(ServerPlayer p, Item item, int count) {
        for (int i = 0; i < p.getInventory().getContainerSize() && count > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.is(item)) continue;
            int used = Math.min(count, s.getCount());
            s.shrink(used);
            count -= used;
        }
    }

    // ------------------------------------------------------------------ crónica del pueblo

    private static long day(MinecraftServer server) { return server.overworld().getDayTime() / 24000L; }

    /**
     * Anota un hecho que acaba de ocurrir y quiénes lo presenciaron. Los sistemas de la campaña pueden usarlo: sin testigos,
     * nadie en el pueblo lo sabrá.
     */
    public static void record(MinecraftServer server, VillageLog.Type type, String data, Collection<String> witnesses) {
        NpcData current = NpcStore.get(server);
        long day = day(server);
        if (current == null || !current.copy().log.add(day, type, data, witnesses)) return;
        NpcStore.update(server, d -> d.log.add(day, type, data, witnesses));
    }

    /** El vecino y los que están cerca mirando hacia ahí sin pared de por medio. */
    static Set<String> witnesses(NpcEntity npc) {
        Set<String> out = new LinkedHashSet<>();
        out.add(npc.npcId());
        for (NpcEntity other : npc.level().getEntitiesOfClass(NpcEntity.class, npc.getBoundingBox().inflate(14.0)))
            if (other != npc && other.hasLineOfSight(npc)) out.add(other.npcId());
        return out;
    }

    static void sighted(NpcEntity npc, Entity threat) {
        MinecraftServer server = npc.level().getServer();
        if (server == null) return;
        record(server, VillageLog.Type.THREAT, switch (BuiltInRegistries.ENTITY_TYPE.getKey(threat.getType()).getPath()) {
            case "zombie", "husk", "drowned", "zombie_villager" -> "un muerto andante";
            case "skeleton", "stray", "bogged" -> "un esqueleto";
            case "spider", "cave_spider" -> "una araña grande";
            case "creeper" -> "un creeper";
            case "witch" -> "una bruja";
            case "pillager", "vindicator", "evoker" -> "un saqueador";
            case "enderman" -> "un enderman";
            case "wolgarm", "wagpig", "guiltylowe", "orthrus", "snow_blight", "black_serpent", "coffin_centipede", "crimson_scorpion", "great_rabbit", "hungry_horse_king", "feathered_mole", "sandworm", "ash_crow", "ember_salamander", "root_beetle", "ruin_lizard", "cliff_stalker", "plains_runner", "lake_turtle", "river_biter", "borer_mole", "swamp_toad", "frost_fox", "thorn_deer", "horned_wolf", "misfortune_bird", "abonsconda", "courtesan_bear", "benescy", "possum", "horned_mouse" -> "una Mabeastia";
            default -> threat instanceof Cultist ? "a alguien encapuchado" : "una criatura hostil";
        }, witnesses(npc));
    }

    /** Las flores del jardín de Liria, tal como están ahora en el mundo (no se cambia ningún bloque). Solo si ella está ahí. */
    private static void surveyGarden(MinecraftServer server) {
        if (!ArcService.campaignStarted(server)) return;
        NpcData data = NpcStore.get(server);
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (data == null || site == null) return;
        ServerLevel level = server.overworld();
        UUID liria = data.entities.get("liria");
        Entity gardener = liria == null ? null : level.getEntity(liria);
        BlockPos from = new BlockPos(site.x() - 51, site.y() + 1, site.z() - 55), to = from.offset(10, 0, 15);
        if (gardener == null || !gardener.blockPosition().closerThan(from.offset(5, 0, 8), 20.0)) return;
        if (!level.hasChunkAt(from) || !level.hasChunkAt(to) || !level.hasChunkAt(new BlockPos(from.getX(), from.getY(), to.getZ()))
            || !level.hasChunkAt(new BlockPos(to.getX(), from.getY(), from.getZ()))) return;
        Set<String> present = new LinkedHashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            String name = flower(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath());
            if (name != null) present.add(name);
        }
        long day = day(server);
        if (data.copy().log.survey(day, present, "liria")) NpcStore.update(server, d -> d.log.survey(day, present, "liria"));
    }

    private static String flower(String block) {
        return switch (block) {
            case "dandelion" -> "un diente de león";
            case "poppy" -> "una amapola";
            case "blue_orchid" -> "una orquídea azul";
            case "allium" -> "un allium";
            case "azure_bluet" -> "una houstonia";
            case "red_tulip", "orange_tulip", "white_tulip", "pink_tulip" -> "un tulipán";
            case "oxeye_daisy" -> "una margarita";
            case "cornflower" -> "un aciano";
            case "lily_of_the_valley" -> "un lirio de los valles";
            case "wither_rose" -> "una rosa marchita";
            case "torchflower" -> "una flor antorcha";
            case "sunflower" -> "un girasol";
            case "lilac" -> "una lila";
            case "rose_bush" -> "un rosal";
            case "peony" -> "una peonía";
            case "pink_petals" -> "pétalos rosados";
            case "wildflowers" -> "flores silvestres";
            default -> null;
        };
    }

    /** El posadero recibe, una vez al día, a quien entra en la posada. */
    static void welcome(NpcEntity npc) {
        NpcProfile profile = npc.profile();
        if (profile == null || profile.script().welcome() == null || !(npc.level() instanceof ServerLevel level) || npc.alarmed()) return;
        ValdoriaSite.Site site = ValdoriaSite.get(level.getServer());
        if (site == null) return;
        long today = day(level.getServer());
        for (ServerPlayer p : level.players()) {
            // interior de la posada (valdoria/Village#inn)
            int x = p.getBlockX() - site.x(), y = p.getBlockY() - site.y(), z = p.getBlockZ() - site.z();
            if (p.isSpectator() || x < 18 || x > 35 || z < -20 || z > -8 || y < 1 || y > 3 || p.distanceToSqr(npc) > 14 * 14) continue;
            Long last = welcomed.put(p.getUUID(), today);
            if (last != null && last == today) continue;
            npc.setExpression("happy");
            npc.gesture("serve", 60);
            say(p, npc, profile, Conversation.Line.npc(profile.script().welcome()));
        }
    }

    static boolean armed(Player p) {
        ItemStack held = p.getMainHandItem();
        return held.is(ItemTags.SWORDS) || held.is(ItemTags.AXES);
    }

    static int coal(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(ItemTags.COALS)) n += s.getCount();
        }
        return n;
    }

    private static void takeCoal(ServerPlayer p, int count) {
        for (int i = 0; i < p.getInventory().getContainerSize() && count > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.is(ItemTags.COALS)) continue;
            int take = Math.min(count, s.getCount());
            s.shrink(take);
            count -= take;
        }
    }

    // ------------------------------------------------------------------ alarma

    /** La alarma se oye cerca de quien la da: los que están lejos no se enteran. */
    static void keepAlarm(NpcEntity npc) {
        for (NpcEntity near : npc.level().getEntitiesOfClass(NpcEntity.class, npc.getBoundingBox().inflate(40.0))) near.hearAlarm();
    }

    /** Empieza (o alarga) la alarma; si es nueva, quien la da avisa a los jugadores cercanos. */
    static void alarm(NpcEntity npc) {
        NpcProfile profile = npc.profile();
        boolean fresh = !npc.alarmed();
        keepAlarm(npc);
        if (!fresh || profile == null || profile.script().warning() == null || !(npc.level() instanceof ServerLevel level)) return;
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(npc) < 24 * 24) say(p, npc, profile, Conversation.Line.npc(profile.script().warning()));
    }

    private static void enter(ServerPlayer p, NpcEntity npc, NpcProfile profile, String node) {
        story(p, npc, node);
        NpcScript.Mood mood = profile.script().mood(node);
        npc.setExpression(mood.expression());
        npc.gesture(mood.gesture().isEmpty() ? "talk" : mood.gesture(), mood.gesture().isEmpty() ? 48 : 56);
        int coalNeeded = profile.script().coalNeeded();
        boolean delivery = node.equals("thanks") && coalNeeded > 0;
        if (delivery && coal(p) < coalNeeded) return;
        NpcScript.Order ordered = profile.script().orders().stream().filter(o -> node.equals("order_" + o.id())).findFirst().orElse(null);
        if (ordered != null && count(p, Items.IRON_INGOT) < ordered.ingots()) return;
        // encargos del pueblo Mathers: hay que tener lo pedido, y se entrega
        MathersScript.Need need = node.equals("thanks") && profile.script() instanceof MathersScript m ? m.need() : null;
        if (need != null && (need.kind().equals("carbon") ? coal(p) : need.kind().equals("flores") ? count(p, ItemTags.SMALL_FLOWERS)
            : count(p, ItemTags.LOGS)) < need.count()) return;
        long today = day(p.level().getServer());
        NpcProgress before = NpcStore.get(p.level().getServer()).copy().progress(profile.id(), p.getUUID());
        NpcScript.Reward[] reward = new NpcScript.Reward[1];
        boolean saved = NpcStore.update(p.level().getServer(), d -> {
            NpcProgress progress = d.progress(profile.id(), p.getUUID());
            reward[0] = profile.script().enter(node, progress);
            if (ordered != null) progress.orderDay = today;
            if (profile.script().memorable(node)) d.memories(profile.id(), p.getUUID()).add(node);
            if (node.equals("back")) d.memories(profile.id(), p.getUUID()).remove(RETURNED);
        });
        if (!saved) return;
        if (ordered != null && before.order.isEmpty()) take(p, Items.IRON_INGOT, ordered.ingots());
        if (node.equals("thanks") && reward[0] != null)
            record(p.level().getServer(), VillageLog.Type.QUEST, profile.id() + "|" + p.getScoreboardName(), witnesses(npc));
        if (node.equals("collect") && reward[0] != null)
            record(p.level().getServer(), VillageLog.Type.ORDER, switch (before.order) {
                case "tijeras" -> "unas tijeras";
                case "cubo" -> "un cubo";
                default -> "una espada";
            }, witnesses(npc));
        if (reward[0] == null) return;
        if (delivery) takeCoal(p, coalNeeded);
        if (need != null) {
            if (need.kind().equals("carbon")) takeCoal(p, need.count());
            else take(p, need.kind().equals("flores") ? ItemTags.SMALL_FLOWERS : ItemTags.LOGS, need.count());
        }
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(reward[0].item())), reward[0].count());
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    private static void say(ServerPlayer p, NpcEntity npc, NpcProfile profile, Conversation.Line line) {
        String text = line.action() ? "(" + line.text() + ")" : line.text();
        String speaker = line.byPlayer() ? p.getName().getString() : speaker(p, profile);
        if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, line.byPlayer() ? 1 : 2, speaker, text, line.hold());
        else p.sendSystemMessage(Component.literal(speaker + ": " + text));
        if (!line.action() && npc.animation().isEmpty()) npc.gesture("talk", Math.min(60, line.hold()));
    }

    /** Cómo lo ve el jugador: por su oficio hasta que se presenta. */
    static String speaker(ServerPlayer p, NpcProfile profile) {
        NpcData data = NpcStore.get(p.level().getServer());
        if (data == null || data.copy().progress(profile.id(), p.getUUID()).met) return profile.name();
        String stranger = profile.script().stranger();
        return stranger != null ? stranger : profile.title();
    }

    private static void menuFor(ServerPlayer p, NpcEntity npc, NpcProfile profile, String prompt, List<Conversation.Choice> choices) {
        NpcData data = NpcStore.get(p.level().getServer()).copy();
        Set<String> seen = data.memories(profile.id(), p.getUUID());
        int stage = data.story(p.getUUID());
        if (DialogueNet.hasMenuUi(p)) {
            List<DialogueMenuPayload.Entry> entries = new ArrayList<>();
            for (Conversation.Choice c : choices)
                entries.add(new DialogueMenuPayload.Entry(c.next(), c.label(), seen.contains(c.next()), Story.kind(profile.id(), c.next(), stage)));
            ServerPlayNetworking.send(p,
                new DialogueMenuPayload(prompt, entries, npc.getX(), npc.getEyeY(), npc.getZ(), "zeronpc pick"));
        } else {
            for (Conversation.Choice c : choices) {
                int kind = Story.kind(profile.id(), c.next(), stage);
                p.sendSystemMessage(Component.literal(c.label() + "  →  /zeronpc pick " + c.next())
                    .withStyle(kind == Story.MAIN ? ChatFormatting.YELLOW : kind == Story.SIDE ? ChatFormatting.AQUA : ChatFormatting.WHITE));
            }
        }
    }

    private static void pick(ServerPlayer p, String id) {
        Session s = sessions.get(p.getUUID());
        if (s == null) {
            MathersMansion.choose(p, id);
            return;
        }
        Conversation.Choice c = s.talk.choose(id);
        if (c == null) return;
        DialogueNet.closeMenu(p);
        DialogueNet.subtitle(p, 1, p.getName().getString(), c.say(), Conversation.sayTicks(c.say()));
    }

    /** Clic derecho mientras hablan: pasa a la frase siguiente. */
    private static void next(ServerPlayer p) {
        Session s = sessions.get(p.getUUID());
        if (s != null) s.talk.skip();
        else if (!MathersMansion.skip(p)) StoryEvents.skip(p);
    }

    private static void tickSessions(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Session>> it = sessions.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Session s = e.getValue();
            Entity npc = server.overworld().getEntity(s.entity);
            boolean near = p != null && p.isAlive() && !p.isSpectator() && npc != null && npc.isAlive() && p.level() == npc.level()
                && p.distanceToSqr(npc) <= REACH * REACH;
            // si lo atacan o suena la alarma en plena charla, se corta para que pueda reaccionar
            boolean interrupted = near && (p.hurtTime > 0 || s.calm && npc instanceof NpcEntity alerted && alerted.alarmed());
            if (near && !interrupted && !s.done) s.talk.tick();
            if (near && !interrupted && !s.done) {
                if (ticks % 10 == 0) DialogueNet.hold(p, 40, true);
                continue;
            }
            it.remove();
            release(server, e.getKey(), s);
        }
    }

    private static void close(MinecraftServer server, UUID player) {
        Session s = server == null ? null : sessions.remove(player);
        if (s != null) release(server, player, s);
    }

    private static void release(MinecraftServer server, UUID player, Session s) {
        DialogueNet.closeMenu(server.getPlayerList().getPlayer(player));
        DialogueNet.release(server.getPlayerList().getPlayer(player));
        if (server.overworld().getEntity(s.entity) instanceof NpcEntity npc) {
            npc.talkers.remove(player);
            if (npc.talkers.isEmpty()) npc.setExpression("neutral");
        }
    }

    // ------------------------------------------------------------------ consecuencias

    static void struck(ServerPlayer p, NpcEntity npc) {
        NpcProfile profile = npc.profile();
        MinecraftServer server = p.level().getServer();
        NpcData data = profile == null ? null : NpcStore.get(server);
        if (data == null) return;
        npc.gesture("hit", 28);
        npc.setExpression(profile.id().equals("serah") || profile.id().equals("daren") || profile.vigilance() > 0 ? "angry" : "worried");
        long day = server.overworld().getDayTime() / 24000L;
        if (data.copy().progress(profile.id(), p.getUUID()).hitDay == day) return;
        NpcStore.update(server, d -> {
            NpcProgress progress = d.progress(profile.id(), p.getUUID());
            progress.hitDay = day;
            progress.trust(-1);
        });
        say(p, npc, profile, Conversation.Line.npc(profile.script().struck()));
    }

    private static boolean objective(ServerPlayer p, BlockPos pos) {
        MinecraftServer server = p.level().getServer();
        if (p.level().dimension() != Level.OVERWORLD || !ArcService.campaignStarted(server)) return false;
        NpcData data = NpcStore.get(server);
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (data == null || site == null) return false;
        for (NpcProfile profile : NpcProfiles.ALL) {
            for (int[] o : profile.script().objectives()) {
                // la mesa es el poste y la tabla que lleva encima
                int x = site.x() + o[0], y = site.y() + o[1], z = site.z() + o[2];
                if (pos.getX() != x || pos.getZ() != z || pos.getY() != y && pos.getY() != y + 1) continue;
                NpcProgress progress = data.copy().progress(profile.id(), p.getUUID());
                String key = o[0] + "_" + o[1] + "_" + o[2];
                if (progress.quest != NpcProgress.Quest.ACTIVE || progress.objectives.contains(key)) return false;
                if (!NpcStore.update(server, d -> d.progress(profile.id(), p.getUUID()).objectives.add(key))) return false;
                p.displayClientMessage(Component.literal(profile.script().objectiveMessage(progress.objectives.size() + 1)), true);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Return by Death

    private record Snapshot(Map<String, NpcProgress> progress, VillageLog log, int story, int patrol) {}

    private static Snapshot snapshot(ServerPlayer p) {
        NpcData data = NpcStore.get(p.level().getServer());
        if (data == null) return null;
        NpcData copy = data.copy();
        Map<String, NpcProgress> out = new HashMap<>();
        for (String id : TYPES.keySet()) out.put(id, copy.progress(id, p.getUUID()));
        for (Errands.Errand e : Errands.ALL) out.put(e.key(), copy.progress(e.key(), p.getUUID()));
        return new Snapshot(out, copy.log, copy.story(p.getUUID()), copy.patrol(p.getUUID()));
    }

    private static void restore(ServerPlayer p, Snapshot snapshot) {
        if (snapshot == null) return; // npc.properties estaba bloqueado al guardar el punto de control
        MinecraftServer server = p.level().getServer();
        close(server, p.getUUID());
        TownLife.reset();
        StoryEvents.reset();
        ThreatFight.reset();
        NpcStore.update(server, d -> {
            // con el mundo compartido lo ocurrido sigue ocurrido; solo en solitario se deshace
            if (server.isSingleplayer()) d.log = snapshot.log().copy();
            d.story(p.getUUID(), snapshot.story());
            d.patrol(p.getUUID(), snapshot.patrol());
            snapshot.progress().forEach((id, progress) -> {
                // el vecino no recuerda lo deshecho, pero notará que algo no encaja
                if (d.progress(id, p.getUUID()).met || d.memories(id, p.getUUID()).stream().anyMatch(m -> m.startsWith("first_")))
                    d.memories(id, p.getUUID()).add(RETURNED);
                d.progress(id, p.getUUID(), progress.copy());
            });
        });
    }
}
