package com.mzcheckpoint.explore;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.encyclopedia.Encyclopedia;
import com.mzcheckpoint.explore.SiteDef.Box;
import com.mzcheckpoint.worldgen.RezeroCommand;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Exploration of structures and dungeons. Sites are DATA ({@code data/mzcheckpoint/explore/sites/*.json}, see {@link SiteDef}); an administrator builds one with
 * {@code /zeroexplorar construir <sitio>} at the place of their choice, which stores its anchor ({@link ExploreWorld}).
 *
 * Return by Death rules (decided here, see EXPLORACION.md):
 * <ul>
 * <li>Knowledge (clues, secrets, rooms, encyclopedia entries) is a persistent player attachment that the checkpoint never touches: dying never erases a discovery.</li>
 * <li>Doors, switches and plates change BLOCKS through the normal journal, so a rewind closes the doors again; a door that depends on knowledge (requires / secret.opens)
 *     opens again by itself when a player who knows it comes close, so unlocked shortcuts stay unlocked for whoever earned them.</li>
 * <li>Physical rewards already handed over are part of the checkpoint snapshot ("claimed"): if the item disappears with the rewind it can be received again. The in-memory
 *     progress of a switch sequence is cleared by the rewind.</li>
 * </ul>
 * UNVERIFIED APIs: BuiltInRegistries.*.getValue(Identifier), DataComponents.CUSTOM_NAME, SharedSuggestionProvider.suggest, Level#getGameTime. Not compiled or tested in game.
 */
public final class ExploreService implements ModInitializer {
    public static final Map<String, SiteDef> SITES = new LinkedHashMap<>();
    public static final List<ExploreListener> LISTENERS = new CopyOnWriteArrayList<>();
    private static AttachmentType<ExploreState> STATE;

    private static final Map<String, Integer> SEQ = new HashMap<>();          // uuid|site|sequence -> next index (memory only)
    private static final Map<String, Long> COOLDOWN = new HashMap<>();        // uuid|site|event -> game time of the next allowed run
    private static final Map<UUID, String> ROOM = new HashMap<>();            // last room of each player (site:room)
    private static final java.util.Set<String> SPAWNED = new java.util.HashSet<>();   // site|creature already placed in this loop (memory only)
    private static int ticks;

    public static ExploreState state(ServerPlayer p) { return p.getAttachedOrCreate(STATE); }
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }
    private static Identifier parse(String s) { int c = s.indexOf(':'); return Identifier.fromNamespaceAndPath(c < 0 ? "minecraft" : s.substring(0, c), c < 0 ? s : s.substring(c + 1)); }

    @Override
    public void onInitialize() {
        loadSites();
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(ExploreCinePayload.TYPE, ExploreCinePayload.CODEC);
        STATE = AttachmentRegistry.create(id("exploracion"), b -> b.persistent(ExploreState.CODEC).copyOnDeath().initializer(ExploreState::new));
        Rewind.PLAYER_STATE.register("exploracion", p -> state(p).claimedCopy(), (p, claimed) -> {
            state(p).setClaimed(claimed);
            String prefix = p.getUUID() + "|"; SEQ.keySet().removeIf(k -> k.startsWith(prefix));
            SPAWNED.clear();                                                        // after a rewind the creatures may appear again
        });
        ServerLifecycleEvents.SERVER_STARTED.register(ExploreWorld::load);
        PlacementService.register();                                                 // registered after: its SERVER_STARTED listener runs after the anchors are loaded
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { ExploreWorld.forget(); SPAWNED.clear(); SEQ.clear(); COOLDOWN.clear(); ROOM.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(ExploreService::tick);
        UseBlockCallback.EVENT.register((pl, lv, hand, hit) -> use(pl, lv, hand, hit.getBlockPos()));
        CommandRegistrationCallback.EVENT.register((d, ra, env) -> d.register(command()));
    }

    // ------------------------------------------------------------------ data
    private static void loadSites() {
        SITES.clear();
        try (InputStream in = ExploreService.class.getResourceAsStream("/data/mzcheckpoint/explore/index.json")) {
            if (in == null) return;
            JsonObject index = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : index.getAsJsonArray("sites")) {
                String name = e.getAsString();
                try (InputStream si = ExploreService.class.getResourceAsStream("/data/mzcheckpoint/explore/sites/" + name + ".json")) {
                    if (si == null) { warn("falta el sitio " + name, null); continue; }
                    SiteDef d = SiteDef.parse(JsonParser.parseReader(new InputStreamReader(si, StandardCharsets.UTF_8)).getAsJsonObject());
                    List<String> errors = d.validate();
                    if (!errors.isEmpty()) { warn("sitio descartado " + name + ": " + errors, null); continue; }
                    SITES.put(d.id, d);
                } catch (RuntimeException | IOException ex) { warn("sitio ilegible " + name, ex); }
            }
        } catch (RuntimeException | IOException ex) { warn("índice de exploración ilegible", ex); }
    }

    private static void warn(String what, Throwable t) { System.err.println("[mzcheckpoint/exploracion] " + what + (t == null ? "" : ": " + t)); }

    // ------------------------------------------------------------------ knowledge
    private static SiteDef.Knowledge knowledge(ServerPlayer p, SiteDef d) {
        ExploreState st = state(p);
        return new SiteDef.Knowledge() {
            public boolean clue(String i) { return st.has(ExploreState.clue(d.id, i)); }
            public boolean secret(String i) { return st.has(ExploreState.secret(d.id, i)); }
            public boolean room(String i) { return st.has(ExploreState.room(d.id, i)); }
            public boolean enc(String i) { return Encyclopedia.state(p).has(i); }
            public long deaths() { var b = com.mzcheckpoint.memory.MemoryService.bookOf(p.getUUID()); return b == null ? 0 : b.deaths(); }
            public boolean hasItem(String i) {
                var inv = p.getInventory();
                for (int k = 0; k < inv.getContainerSize(); k++) { ItemStack s = inv.getItem(k); if (!s.isEmpty() && String.valueOf(BuiltInRegistries.ITEM.getKey(s.getItem())).equals(i)) return true; }
                return false;
            }
        };
    }

    // ------------------------------------------------------------------ tick: rooms, ambient events, plates, knowledge doors, pending rewards
    private static void tick(MinecraftServer server) {
        if (++ticks % 10 != 0 || SITES.isEmpty()) return;
        ServerLevel lv = ExploreWorld.level(server);
        var anchors = ExploreWorld.all();
        if (anchors.isEmpty()) return;
        for (ServerPlayer p : lv.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            String now = "";
            for (var e : anchors.entrySet()) {
                SiteDef d = SITES.get(ExploreWorld.siteOf(e.getKey())); if (d == null) continue;
                var a = e.getValue();
                int lx = p.getBlockX() - a.x(), ly = p.getBlockY() - a.y(), lz = p.getBlockZ() - a.z();
                Box ext = d.extent();
                if (lx < ext.x1() - 4 || lx > ext.x2() + 4 || ly < ext.y1() - 4 || ly > ext.y2() + 4 || lz < ext.z1() - 4 || lz > ext.z2() + 4) continue;
                try { now = visit(server, lv, p, d, e.getKey(), a, lx, ly, lz); } catch (RuntimeException ex) { warn("tick " + d.id, ex); }
            }
            if (now.isEmpty()) ROOM.remove(p.getUUID());
        }
    }

    private static String visit(MinecraftServer server, ServerLevel lv, ServerPlayer p, SiteDef d, String inst, ExploreWorld.Anchor a, int lx, int ly, int lz) {
        ExploreState st = state(p);
        SiteDef.Knowledge k = knowledge(p, d);
        if (st.add("site:" + d.id)) for (var l : LISTENERS) l.onSiteEntered(p, d);
        PlacementService.markDiscovered(server, inst);
        spawnCult(lv, p, d, a);
        SiteDef.Room room = d.roomAt(lx, ly, lz);
        String key = inst + ":" + (room == null ? "" : room.id());
        if (!key.equals(ROOM.put(p.getUUID(), key)) && room != null) {
            if (st.add(ExploreState.room(d.id, room.id()))) for (var l : LISTENERS) l.onRoomEntered(p, d, room);
            for (var ev : d.events) if (ev.when().equals("enter") && ev.room().equals(room.id())) fire(p, lv, d, a, ev);
            checkSecrets(p, lv, d, a);
            spawnCreatures(lv, d, a, room);
        }
        for (var pl : d.plates) {
            if (p.blockPosition().equals(a.at(pl.pos())) && doorClosed(lv, a, d.door(pl.opens()))) openDoor(lv, d, a, d.door(pl.opens()), "Algo cede bajo tus pies; en alguna parte se abre un paso.", p);
        }
        for (var door : d.doors) {                                          // knowledge doors: they open for someone who knows
            if (!doorClosed(lv, a, door) || !knowsDoor(k, d, door)) continue;
            Box b = door.box();
            if (lx >= b.x1() - 5 && lx <= b.x2() + 5 && ly >= b.y1() - 3 && ly <= b.y2() + 3 && lz >= b.z1() - 5 && lz <= b.z2() + 5) openDoor(lv, d, a, door, "Lo que sabes hace ceder el paso.", p);
        }
        grantPending(p, d);
        return key;
    }

    /**
     * Witch Cult followers of a site (entity cultist / cultist_adept / cultist_leader / cultist_champion) are placed at their posts when a player comes within 30 blocks, NOT when the player
     * enters their room, so nobody pops up in front of the player. They are made by {@link com.mzcheckpoint.cult.CultService#spawnAtPost} (own AI, weapons and drops, persistent).
     * Not duplicated: a post is skipped if the cultists already standing within 16 blocks reach the number this site defines there. Like every creature here they may return after a
     * Return by Death or a restart (the mark is memory only).
     */
    private static void spawnCult(ServerLevel lv, ServerPlayer p, SiteDef d, ExploreWorld.Anchor a) {
        for (var c : d.creatures) {
            if (!SiteDef.isCult(c.entity())) continue;
            BlockPos at = a.at(c.pos());
            if (at.distSqr(p.blockPosition()) > 30 * 30 || !SPAWNED.add(a.x() + "_" + a.y() + "_" + a.z() + "|" + d.id + "|" + c.id())) continue;
            int expected = 0;
            for (var o : d.creatures) if (SiteDef.isCult(o.entity()) && a.at(o.pos()).distSqr(at) <= 16 * 16) expected++;
            var near = lv.getEntitiesOfClass(com.mzcheckpoint.cult.Cultist.class, new net.minecraft.world.phys.AABB(at).inflate(16), m -> m.isAlive());
            if (near.size() >= expected) continue;
            var rank = switch (c.entity()) { case "cultist_adept" -> com.mzcheckpoint.cult.CultRules.Rank.ADEPT; case "cultist_leader" -> com.mzcheckpoint.cult.CultRules.Rank.LEADER; case "cultist_champion" -> com.mzcheckpoint.cult.CultRules.Rank.CHAMPION; default -> com.mzcheckpoint.cult.CultRules.Rank.COMMON; };
            var act = switch (c.activity()) { case "read" -> com.mzcheckpoint.cult.CultRules.Activity.READ; case "meet" -> com.mzcheckpoint.cult.CultRules.Activity.MEET; case "warm" -> com.mzcheckpoint.cult.CultRules.Activity.WARM; case "wander" -> com.mzcheckpoint.cult.CultRules.Activity.WANDER; default -> com.mzcheckpoint.cult.CultRules.Activity.GUARD; };
            com.mzcheckpoint.cult.CultService.spawnAtPost(lv, rank, at, c.look() == null ? at : a.at(c.look()), act, at);
        }
    }

    /** Places the creatures of a room the first time somebody enters it in this loop; one per creature, found again by its tag so none is duplicated. */
    private static void spawnCreatures(ServerLevel lv, SiteDef d, ExploreWorld.Anchor a, SiteDef.Room room) {
        for (var c : d.creatures) {
            if (SiteDef.isCult(c.entity()) || !c.room().equals(room.id()) || !SPAWNED.add(a.x() + "_" + a.y() + "_" + a.z() + "|" + d.id + "|" + c.id())) continue;
            String tag = "zc_creature:" + d.id + ":" + c.id() + ":" + a.x() + "_" + a.z();
            BlockPos at = a.at(c.pos());
            if (!lv.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(at).inflate(40), m -> m.getTags().contains(tag)).isEmpty()) continue;
            net.minecraft.world.entity.EntityType<?> type = switch (c.entity()) {
                case "wagpig" -> com.mzcheckpoint.mabeast.MabeastEntities.WAGPIG;
                case "black_winged_rat" -> com.mzcheckpoint.mabeast.MabeastEntities.RAT;
                default -> null;
            };
            if (type == null) continue;
            net.minecraft.world.entity.Entity e = type.create(lv, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (e == null) continue;
            e.addTag(tag);
            e.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            if (e instanceof net.minecraft.world.entity.Mob m) m.setPersistenceRequired();
            lv.addFreshEntity(e);
        }
    }

    /** A door opens by knowledge when it has requirements that hold, or when a secret that opens it is known. */
    private static boolean knowsDoor(SiteDef.Knowledge k, SiteDef d, SiteDef.Door door) {
        for (var s : d.secrets) if (s.opens().equals(door.id()) && k.secret(s.id())) return true;
        return !door.requires().isEmpty() && SiteDef.all(door.requires(), k);
    }

    private static boolean doorClosed(ServerLevel lv, ExploreWorld.Anchor a, SiteDef.Door door) {
        if (door == null) return false;
        Box b = door.box(); return !lv.getBlockState(a.at(b.x1(), b.y1(), b.z1())).isAir();
    }

    private static void openDoor(ServerLevel lv, SiteDef d, ExploreWorld.Anchor a, SiteDef.Door door, String msgToNear, ServerPlayer who) {
        if (door == null || !doorClosed(lv, a, door)) return;
        Box b = door.box();
        for (int x = b.x1(); x <= b.x2(); x++) for (int y = b.y1(); y <= b.y2(); y++) for (int z = b.z1(); z <= b.z2(); z++)
            lv.setBlock(a.at(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);          // through the journal: Return by Death closes it again
        BlockPos c = a.at((b.x1() + b.x2()) / 2, b.y1(), (b.z1() + b.z2()) / 2);
        lv.playSound(null, c.getX() + .5, c.getY() + 1, c.getZ() + .5, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 0.6F);
        if (who != null && msgToNear != null && !msgToNear.isEmpty()) who.displayClientMessage(Component.literal(msgToNear).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
        for (var l : LISTENERS) l.onDoorOpened(d, door);
    }

    // ------------------------------------------------------------------ interaction: clues and switches
    private static InteractionResult use(net.minecraft.world.entity.player.Player pl, Level lv, InteractionHand hand, BlockPos pos) {
        if (hand != InteractionHand.MAIN_HAND || !(pl instanceof ServerPlayer p) || !(lv instanceof ServerLevel sl) || SITES.isEmpty()) return InteractionResult.PASS;
        if (p.isSecondaryUseActive()) return InteractionResult.PASS;           // shift + click: normal block behaviour
        for (var e : ExploreWorld.all().entrySet()) {
            SiteDef d = SITES.get(ExploreWorld.siteOf(e.getKey())); if (d == null) continue;
            var a = e.getValue();
            int lx = pos.getX() - a.x(), ly = pos.getY() - a.y(), lz = pos.getZ() - a.z();
            for (var c : d.clues) if (c.pos().x() == lx && c.pos().y() == ly && c.pos().z() == lz) { readClue(p, sl, d, a, c); return InteractionResult.SUCCESS; }
            for (var w : d.switches) if (w.pos().x() == lx && w.pos().y() == ly && w.pos().z() == lz) { press(p, sl, d, a, w); return InteractionResult.SUCCESS; }
            for (var door : d.doors) {                                   // a closed door explains what it needs
                if (!door.box().contains(lx, ly, lz) || door.hint().isEmpty() || !doorClosed(sl, a, door)) continue;
                p.displayClientMessage(Component.literal(door.hint()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    private static void readClue(ServerPlayer p, ServerLevel lv, SiteDef d, ExploreWorld.Anchor a, SiteDef.Clue c) {
        ExploreState st = state(p);
        p.displayClientMessage(Component.literal("— " + c.title() + " —").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (String line : c.text()) p.displayClientMessage(Component.literal(line).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
        if (!st.add(ExploreState.clue(d.id, c.id()))) { grantPending(p, d); return; }
        p.displayClientMessage(Component.literal("Anotas lo que acabas de leer.").withStyle(ChatFormatting.DARK_GRAY), true);
        if (!c.encyclopedia().isEmpty()) Encyclopedia.discover(p, c.encyclopedia());
        for (var l : LISTENERS) l.onClue(p, d, c);
        for (var ev : d.events) if (ev.when().equals("clue:" + c.id())) fire(p, lv, d, a, ev);
        giveRewards(p, d, "clue:" + c.id());
        checkSecrets(p, lv, d, a);
    }

    /** Reveals every secret whose clues are known now (a secret can lead to another one, so it repeats until nothing new). */
    private static void checkSecrets(ServerPlayer p, ServerLevel lv, SiteDef d, ExploreWorld.Anchor a) {
        ExploreState st = state(p);
        boolean again = true;
        while (again) {
            again = false;
            SiteDef.Knowledge k = knowledge(p, d);
            for (var s : d.secrets) {
                if (st.has(ExploreState.secret(d.id, s.id())) || !SiteDef.revealed(s, k)) continue;
                st.add(ExploreState.secret(d.id, s.id())); again = true;
                p.displayClientMessage(Component.literal("Comprendes algo que antes no veías.").withStyle(ChatFormatting.GOLD), true);
                for (String line : s.text()) p.displayClientMessage(Component.literal(line).withStyle(ChatFormatting.YELLOW), false);
                if (!s.encyclopedia().isEmpty()) Encyclopedia.discover(p, s.encyclopedia());
                if (!s.opens().isEmpty()) openDoor(lv, d, a, d.door(s.opens()), null, p);
                for (var l : LISTENERS) l.onSecret(p, d, s);
                for (var ev : d.events) if (ev.when().equals("secret:" + s.id())) fire(p, lv, d, a, ev);
                giveRewards(p, d, "secret:" + s.id());
            }
        }
    }

    private static void press(ServerPlayer p, ServerLevel lv, SiteDef d, ExploreWorld.Anchor a, SiteDef.Switch w) {
        SiteDef.Knowledge k = knowledge(p, d);
        if (!SiteDef.all(w.requires(), k)) { p.displayClientMessage(Component.literal(w.hint().isEmpty() ? "No sabes cómo accionarlo." : w.hint()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true); return; }
        p.displayClientMessage(Component.literal("Algo cede con un chasquido.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
        lv.playSound(null, a.at(w.pos()).getX() + .5, a.at(w.pos()).getY() + .5, a.at(w.pos()).getZ() + .5, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.5F, 1.4F);
        if (!w.opens().isEmpty()) openDoor(lv, d, a, d.door(w.opens()), null, p);
        for (var q : d.sequences) {
            int at = q.order().indexOf(w.id()); if (at < 0) continue;
            String key = p.getUUID() + "|" + d.id + "|" + q.id();
            int next = SEQ.getOrDefault(key, 0);
            if (q.order().get(next).equals(w.id())) next++; else next = q.order().get(0).equals(w.id()) ? 1 : 0;
            if (next >= q.order().size()) { SEQ.remove(key); openDoor(lv, d, a, d.door(q.opens()), "El mecanismo completa su recorrido.", p); }
            else { SEQ.put(key, next); if (next == 0 && !q.hint().isEmpty()) p.displayClientMessage(Component.literal(q.hint()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true); }
        }
    }

    // ------------------------------------------------------------------ ambient events
    private static void fire(ServerPlayer p, ServerLevel lv, SiteDef d, ExploreWorld.Anchor an, SiteDef.Event ev) {
        if (!SiteDef.all(ev.requires(), knowledge(p, d))) return;
        String key = p.getUUID() + "|" + an.x() + "_" + an.z() + "|" + d.id + "|" + ev.id();
        long now = lv.getGameTime();
        if (ev.cooldownSeconds() > 0) { Long until = COOLDOWN.get(key); if (until != null && now < until) return; COOLDOWN.put(key, now + ev.cooldownSeconds() * 20L); }
        for (var f : ev.effects()) {
            switch (f.type()) {
                case "sound" -> { SoundEvent s = BuiltInRegistries.SOUND_EVENT.getValue(parse(f.id())); if (s != null) lv.playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.AMBIENT, f.volume(), f.pitch()); }
                case "particles" -> { var t = BuiltInRegistries.PARTICLE_TYPE.getValue(parse(f.id())); if (t instanceof SimpleParticleType sp) lv.sendParticles(sp, p.getX(), p.getY() + 1.0, p.getZ(), f.count(), 0.8, 0.6, 0.8, 0.01); }
                case "actionbar" -> p.displayClientMessage(Component.literal(f.text()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                case "whisper" -> p.displayClientMessage(Component.literal(f.text()).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC), false);
                case "effect" -> {
                    var eff = switch (f.id()) { case "darkness" -> MobEffects.DARKNESS; case "slowness" -> MobEffects.SLOWNESS; case "blindness" -> MobEffects.BLINDNESS; default -> null; };
                    if (eff != null) p.addEffect(new MobEffectInstance(eff, f.ticks(), f.amplifier(), false, false));
                }
                case "cinematic" -> {
                    var door = d.door(f.id());
                    if (an != null && door != null && net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, ExploreCinePayload.TYPE)) {
                        Box b = door.box();
                        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new ExploreCinePayload(an.x() + (b.x1() + b.x2() + 1) / 2.0, an.y() + b.y1() + 1.2, an.z() + (b.z1() + b.z2() + 1) / 2.0, Math.max(2, f.ticks()) / 20f));
                    }
                }
                case "open_door" -> { if (an != null) openDoor(lv, d, an, d.door(f.id()), null, p); }
                default -> { }
            }
        }
    }

    // ------------------------------------------------------------------ rewards
    private static void giveRewards(ServerPlayer p, SiteDef d, String trigger) {
        for (int i = 0; i < d.rewards.size(); i++) {
            var r = d.rewards.get(i); if (!r.on().equals(trigger)) continue;
            if (!r.encyclopedia().isEmpty()) Encyclopedia.discover(p, r.encyclopedia());
            for (String line : r.text()) p.displayClientMessage(Component.literal(line).withStyle(ChatFormatting.AQUA), false);
            handItem(p, d, i);
        }
    }

    /** Items whose trigger is already known but that the player no longer has (the rewind took them away) are handed over again. */
    private static void grantPending(ServerPlayer p, SiteDef d) {
        ExploreState st = state(p);
        for (int i = 0; i < d.rewards.size(); i++) {
            var r = d.rewards.get(i);
            if (r.itemId().isEmpty() || st.claimed(d.id + ":" + i)) continue;
            String k = r.on().startsWith("secret:") ? ExploreState.secret(d.id, r.on().substring(7)) : ExploreState.clue(d.id, r.on().substring(5));
            if (st.has(k)) { handItem(p, d, i); p.displayClientMessage(Component.literal("Recuperas lo que habías encontrado aquí.").withStyle(ChatFormatting.DARK_AQUA), true); }
        }
    }

    private static void handItem(ServerPlayer p, SiteDef d, int index) {
        var r = d.rewards.get(index);
        if (r.itemId().isEmpty() || r.itemCount() <= 0) return;
        Item item = BuiltInRegistries.ITEM.getValue(parse(r.itemId()));
        if (item == null || item == net.minecraft.world.item.Items.AIR) return;
        if (!state(p).claim(d.id + ":" + index)) return;
        ItemStack s = new ItemStack(item, r.itemCount());
        if (!r.itemName().isEmpty()) s.set(DataComponents.CUSTOM_NAME, Component.literal(r.itemName()).withStyle(ChatFormatting.YELLOW));
        if (!r.itemLore().isEmpty()) { List<Component> lore = new ArrayList<>(); for (String l : r.itemLore()) lore.add(Component.literal(l).withStyle(ChatFormatting.GRAY)); s.set(DataComponents.LORE, new ItemLore(lore)); }
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    // ------------------------------------------------------------------ commands
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> command() {
        var site = Commands.argument("sitio", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(SITES.keySet(), b));
        return Commands.literal("zeroexplorar").requires(RezeroCommand::allowed)
            .then(Commands.literal("sitios").executes(c -> list(c.getSource())))
            .then(Commands.literal("validar").executes(c -> validate(c.getSource())))
            .then(Commands.literal("construir").then(site.executes(c -> build(c.getSource(), StringArgumentType.getString(c, "sitio")))))
            .then(Commands.literal("quitar").then(Commands.argument("sitio", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(ExploreWorld.all().keySet(), b))
                .executes(c -> remove(c.getSource(), StringArgumentType.getString(c, "sitio")))))
            .then(Commands.literal("reservar").then(site.executes(c -> reserve(c.getSource(), StringArgumentType.getString(c, "sitio")))))
            .then(Commands.literal("colocacion").executes(c -> placement(c.getSource())))
            .then(Commands.literal("ir").then(Commands.argument("instancia", StringArgumentType.string()).suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(SITES.keySet().stream(), ExploreWorld.all().keySet().stream()).distinct().toList(), b))
                .executes(c -> goTo(c.getSource(), StringArgumentType.getString(c, "instancia")))))
            .then(Commands.literal("estado").executes(c -> status(c.getSource())));
    }

    private static int list(CommandSourceStack s) {
        if (SITES.isEmpty()) { s.sendFailure(Component.literal("No hay sitios de exploración cargados.")); return 0; }
        for (SiteDef d : SITES.values()) {
            var a = ExploreWorld.anchor(d.id);
            String where = a == null ? "sin construir" : "en " + a.x() + " " + a.y() + " " + a.z();
            s.sendSuccess(() -> Component.literal(d.name + " [" + d.id + "] (" + d.origin + "): " + where), false);
        }
        ExploreWorld.all().forEach((key, a) -> { if (key.indexOf('#') >= 0) s.sendSuccess(() -> Component.literal("  copia [" + key + "]: en " + a.x() + " " + a.y() + " " + a.z()), false); });
        return SITES.size();
    }

    /**
     * Teletransporta al punto de entrada de un sitio. Si todavía no está construido (solo la clave base de un sitio, p. ej. culto_fortaleza_velos),
     * busca un lugar de tierra firme lejos del jugador y de otros sitios, lo construye sin comprobación estricta (como /zeroexplorar construir)
     * y te lleva. Es una orden de administrador: no respeta la colocación normal y las claves con copias llevan '#', por eso el argumento es string.
     */
    private static int goTo(CommandSourceStack s, String key) {
        if (!(s.getEntity() instanceof ServerPlayer p)) { s.sendFailure(Component.literal("Solo para jugadores.")); return 0; }
        ServerLevel lv = ExploreWorld.level(s.getServer());
        if (p.level() != lv) { s.sendFailure(Component.literal("Ve al Overworld primero.")); return 0; }
        ExploreWorld.load(s.getServer());
        var a = ExploreWorld.all().get(key);
        if (a == null) {
            SiteDef d = SITES.get(key);
            if (d == null) { s.sendFailure(Component.literal("Sitio desconocido: " + key)); return 0; }
            SiteDef.Box ext = d.extent();
            int reach = Math.max(ext.x2() - ext.x1(), ext.z2() - ext.z1()) + 1;
            var all = ExploreWorld.all().values();
            BlockPos from = p.blockPosition();
            ExploreWorld.Anchor found = null;
            for (int k = 0; k < 24 && found == null; k++) {
                double ang = Math.toRadians(k * 137.5);                               // ángulo áureo: cubre las direcciones sin repetir
                int dist = 60 + reach + 40 * (k / 4);
                int x = from.getX() + (int) Math.round(Math.cos(ang) * dist), z = from.getZ() + (int) Math.round(Math.sin(ang) * dist);
                int y = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);     // carga el chunk
                if (y <= lv.getMinY() + 5 || !lv.getBlockState(new BlockPos(x, y - 1, z)).getFluidState().isEmpty()) continue;   // vacío o agua
                boolean near = false;
                for (var o : all) if (Math.abs(o.x() - x) < reach + 140 && Math.abs(o.z() - z) < reach + 140) { near = true; break; }
                if (!near) found = new ExploreWorld.Anchor(x, y, z);
            }
            if (found == null) { s.sendFailure(Component.literal("No encontré un lugar de tierra firme cerca; muévete a otra zona y repite.")); return 0; }
            var r = SiteBuilder.build(lv, d, found, false, -1);
            if (!r.ok()) { s.sendFailure(Component.literal(r.message())); return 0; }
            try { ExploreWorld.setAnchor(s.getServer(), key, found); } catch (IOException e) { s.sendFailure(Component.literal("Se construyó, pero no se pudo guardar el ancla: " + e.getMessage())); return 0; }
            PlacementStore.put(s.getServer(), key, new PlacementStore.Inst(PlacementStore.State.BUILT, found.x(), found.y(), found.z(), false, true, ""));
            s.sendSuccess(() -> Component.literal(r.message()), true);
            a = found;
        }
        p.teleportTo(a.x() + 0.5, a.y() + 1, a.z() + 0.5);
        var at = a;
        s.sendSuccess(() -> Component.literal("Estás en la entrada de " + key + " (" + at.x() + " " + at.y() + " " + at.z() + ")."), false);
        return 1;
    }

    private static int validate(CommandSourceStack s) {
        s.sendSuccess(() -> Component.literal(SITES.size() + " sitios válidos cargados. Los inválidos se descartan al iniciar y quedan en el registro."), false);
        return SITES.size();
    }

    private static int build(CommandSourceStack s, String name) {
        SiteDef d = SITES.get(name);
        if (d == null) { s.sendFailure(Component.literal("Sitio desconocido: " + name)); return 0; }
        ExploreWorld.load(s.getServer());
        if (ExploreWorld.anchor(name) != null) { s.sendFailure(Component.literal("Ese sitio ya está construido en este mundo. Usa /zeroexplorar quitar solo para olvidar el ancla; los bloques no se borran.")); return 0; }
        ServerLevel lv = ExploreWorld.level(s.getServer());
        if (s.getEntity() == null || s.getEntity().level() != lv) { s.sendFailure(Component.literal("Ejecútalo como jugador en el Overworld, parado en el punto de entrada del sitio.")); return 0; }
        BlockPos at = s.getEntity().blockPosition();
        var anchor = new ExploreWorld.Anchor(at.getX(), at.getY(), at.getZ());
        var r = SiteBuilder.build(lv, d, anchor, false, -1);
        if (!r.ok()) { s.sendFailure(Component.literal(r.message())); return 0; }
        try { ExploreWorld.setAnchor(s.getServer(), name, anchor); } catch (IOException e) { s.sendFailure(Component.literal("Se construyó, pero no se pudo guardar el ancla: " + e.getMessage())); return 0; }
        PlacementStore.put(s.getServer(), name, new PlacementStore.Inst(PlacementStore.State.BUILT, anchor.x(), anchor.y(), anchor.z(), false, true, ""));
        s.sendSuccess(() -> Component.literal(r.message()), true);
        return 1;
    }

    private static int reserve(CommandSourceStack s, String name) {
        SiteDef d = SITES.get(name);
        if (d == null) { s.sendFailure(Component.literal("Sitio desconocido: " + name)); return 0; }
        if (s.getEntity() == null || s.getEntity().level() != ExploreWorld.level(s.getServer())) { s.sendFailure(Component.literal("Ejecútalo como jugador en el Overworld, parado en el punto de entrada del sitio.")); return 0; }
        if (ExploreWorld.anchor(name) != null) { s.sendFailure(Component.literal("Ese sitio ya está construido.")); return 0; }
        String why = PlacementService.reserveAt(s.getServer(), d, s.getEntity().blockPosition());
        if (why != null) { s.sendFailure(Component.literal(why)); return 0; }
        s.sendSuccess(() -> Component.literal("Ubicación reservada. Se construye (con comprobación estricta) cuando un jugador se acerque a menos de " + PlacementService.APPROACH + " bloques; si hay dudas se cancela y /zeroexplorar colocacion dice por qué."), true);
        return 1;
    }

    private static int placement(CommandSourceStack s) {
        s.sendSuccess(() -> Component.literal("Modo de colocación: " + (PlacementService.manual(s.getServer()) ? "MANUAL (mapa/presets del mod: solo ubicaciones definidas por un administrador)" : "AUTOMÁTICO (mundo normal)")), false);
        var all = PlacementStore.all();
        if (all.isEmpty()) { s.sendSuccess(() -> Component.literal("Sin instancias todavía."), false); return 0; }
        all.forEach((id, i) -> s.sendSuccess(() -> Component.literal(id + ": " + i.state() + " en " + i.x() + (i.state() == PlacementStore.State.RESERVED && !i.exact() ? " ? " : " " + i.y() + " ") + i.z() + (i.discovered() ? " [descubierto]" : "") + (i.reason().isEmpty() ? "" : " — " + i.reason())), false));
        return all.size();
    }

    private static int remove(CommandSourceStack s, String name) {
        PlacementStore.remove(s.getServer(), name);
        try { if (!ExploreWorld.removeAnchor(s.getServer(), name)) { s.sendFailure(Component.literal("Ese sitio no tiene ancla.")); return 0; } }
        catch (IOException e) { s.sendFailure(Component.literal("No se pudo guardar: " + e.getMessage())); return 0; }
        s.sendSuccess(() -> Component.literal("Ancla olvidada. Los bloques del sitio siguen en el mundo."), true);
        return 1;
    }

    private static int status(CommandSourceStack s) {
        if (!(s.getEntity() instanceof ServerPlayer p)) { s.sendFailure(Component.literal("Solo para jugadores.")); return 0; }
        ExploreState st = state(p);
        for (SiteDef d : SITES.values()) {
            int cl = st.count("clue:" + d.id + ":"), se = st.count("secret:" + d.id + ":");
            s.sendSuccess(() -> Component.literal(d.name + ": " + cl + "/" + d.clues.size() + " pistas, " + se + "/" + d.secrets.size() + " secretos"), false);
        }
        return 1;
    }
}
