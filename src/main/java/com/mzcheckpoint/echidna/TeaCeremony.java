package com.mzcheckpoint.echidna;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.echidna.EchidnaDialogue.Beat;
import com.mzcheckpoint.echidna.EchidnaDialogue.Ctx;
import com.mzcheckpoint.echidna.EchidnaDialogue.Opt;
import com.mzcheckpoint.garden.EchidnaPrep;
import com.mzcheckpoint.garden.GardenPlan;
import com.mzcheckpoint.garden.GardenService;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.memory.MemoryType;
import com.mzcheckpoint.soul.SoulObservation;
import com.mzcheckpoint.soul.SoulReading;
import com.mzcheckpoint.soul.SoulService;
import com.mzcheckpoint.witch.WitchModel;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;

/**
 * Server side of the first tea ceremony in the Garden of Memories. One ceremony at a time (one Echidna, one table); the logic is the pure
 * {@link CeremonyScript} and the words are {@link EchidnaDialogue}; this class only does the Minecraft effects:
 *  - finds/spawns the single {@link EchidnaEntity} sitting in her chair (x +2 of the table) and drives her face, gesture and cup;
 *  - seats the player in the other chair (dx -2) on an invisible armor stand (self-calibrating height), stands them up when it ends;
 *  - sends her lines to chat (stage directions in italics), the topic menu as clickable options ({@code /zerotea pick <id>});
 *  - reads the player's memory book (deaths, last cause, witch scent, divergences, previous teas) and writes back: flags, an EVENT memory and a cycle event.
 * Persistence: MemoryBook flags {@code echidna_intro}, {@code echidna_topic_<id>}, {@code echidna_tea_<n>}; Garden stage via {@link GardenService#setStage}.
 * Garden is damage-free and rewind-free (it is not the Overworld), so Return by Death never has to undo a ceremony; if the player is taken out of the Garden
 * (death elsewhere, /zerogarden leave, disconnect) the session ends cleanly.
 * UNVERIFIED APIs: ClickEvent.RunCommand(String), Component#withStyle(ChatFormatting...), Style#withClickEvent, ServerPlayer#sendSystemMessage(Component),
 * ArmorStand(EntityType,Level), Entity#startRiding(Entity)/stopRiding()/getPassengers()/getTags()/addTag, ServerLevel#getEntitiesOfClass, Entity#discard,
 * ServerPlayer#teleportTo(ServerLevel,x,y,z,Set<Relative>,yaw,pitch,boolean), SoundEvents.BOTTLE_EMPTY/BOTTLE_FILL, ArmorStand#setInvisible.
 */
public final class TeaCeremony implements ModInitializer {
    private static final String TAG = "mzcheckpoint_seat";
    /** Block position (x, y, z) of the player's chair and Echidna's chair; both blocks sit on the plateau (dy +1). */
    public static final BlockPos PLAYER_CHAIR = new BlockPos(-2, GardenPlan.SURFACE_Y + 1, 0);
    public static final BlockPos ECHIDNA_CHAIR = new BlockPos(2, GardenPlan.SURFACE_Y + 1, 0);
    /** Seat top is 8/16 above the chair block; hips are 12 model units (0.75) above Echidna's feet and ~0.65 above the player's. */
    private static final double SEAT_TOP = GardenPlan.SURFACE_Y + 1 + 0.5;
    public static final double ECH_Y = SEAT_TOP - 0.75 + 0.03, PLAYER_FEET_Y = SEAT_TOP - 0.65;
    private static final AABB BOX = new AABB(-9, GardenPlan.SURFACE_Y - 3, -9, 9, GardenPlan.SURFACE_Y + 8, 9);

    private static Session active;
    private static long lastSweep;

    @Override
    public void onInitialize() {
        EchidnaVoice.init();
        PayloadTypeRegistry.playS2C().register(SubtitlePayload.TYPE, SubtitlePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DialogueMenuPayload.TYPE, DialogueMenuPayload.CODEC);
        EchidnaPrep.onArrive = (p, visits, stage) -> startFor(p);
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { active = null; lastSweep = 0; });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> active = null);
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] Echidna: " + t); } });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(Commands.literal("zerotea")
            .then(Commands.literal("pick").then(Commands.argument("id", StringArgumentType.word()).executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                if (active == null || !active.id.equals(p.getUUID())) return 0;
                String pick = StringArgumentType.getString(ctx, "id"), label = active.script.sayOf(pick);
                String clip = active.script.voiceOf(pick);
                int pause = label == null ? 0 : Math.max(40, Math.min(170, 30 + (int) (label.length() * 1.8)));
                if (clip != null && VoiceTimings.PLAYER.containsKey(clip)) pause = VoiceTimings.PLAYER.get(clip) + VoiceTimings.GAP_TICKS;   // her answer waits for the real clip
                if (!active.script.choose(pick, pause)) return 0;
                closeMenu(p);
                if (clip != null && VoiceTimings.PLAYER.containsKey(clip)) { active.silence(); active.playerClip = clip; EchidnaVoice.sayPlayer(p, clip); }
                subtitle(p, 1, p.getName().getString(), label, pause);          // what the player says is shown first; her answer waits for it
                return 1;
            })))));
    }

    // shared with every conversation: see DialogueNet
    static boolean hasMenuUi(ServerPlayer p) { return DialogueNet.hasMenuUi(p); }
    static void closeMenu(ServerPlayer p) { DialogueNet.closeMenu(p); }
    static void subtitle(ServerPlayer p, int who, String speaker, String text, int ticks) { DialogueNet.subtitle(p, who, speaker, text, ticks); }
    static boolean hasSubtitles(ServerPlayer p) { return DialogueNet.hasSubtitles(p); }

    // ------------------------------------------------------------------ entry points
    /** Called when the player arrives at the table (GardenService via EchidnaPrep.onArrive) or talks to her. */
    public static void onTalk(ServerPlayer p, EchidnaEntity e) { startFor(p); }

    /** Right click on a chair of the Garden (GardenService). Only the player's chair seats; Echidna's is hers. */
    public static void onChair(ServerPlayer p, BlockPos pos) {
        if (!pos.equals(PLAYER_CHAIR)) { p.displayClientMessage(Component.literal("Esa es la silla de Echidna. La tuya es la de la izquierda."), true); return; }
        if (active == null || !active.id.equals(p.getUUID())) startFor(p);
        if (active != null && active.id.equals(p.getUUID())) active.seat(p);
    }

    /** The Echidna of the Garden, or null. */
    public static EchidnaEntity echidna(ServerLevel gl) {
        List<EchidnaEntity> all = gl.getEntitiesOfClass(EchidnaEntity.class, BOX);
        return all.isEmpty() ? null : all.get(0);
    }

    /** True when another player's ceremony is running: the exit cinematic then leaves Echidna alone. */
    public static boolean busyWithOther(UUID id) { return active != null && !active.id.equals(id); }

    /** The player leaves the Garden (or the ceremony must stop): stand them up and forget the session. */
    public static void release(ServerPlayer p) {
        if (active != null && active.id.equals(p.getUUID())) { active.silence(); active.unseat(p, false); active = null; }
    }

    private static void startFor(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel gl) || !gl.dimension().equals(GardenService.DIM) || !p.isAlive()) return;
        MinecraftServer s = gl.getServer();
        if (active != null) {
            ServerPlayer o = s.getPlayerList().getPlayer(active.id);
            if (active.id.equals(p.getUUID())) return;                                   // already talking
            if (valid(o)) { p.displayClientMessage(Component.literal("Echidna atiende ahora a otra visita. Espera tu turno junto a la mesa."), true); return; }
            active.silence(); active.unseat(o, false); active = null;
        }
        EchidnaEntity e = ensureEchidna(gl);
        active = new Session(p, e);
        active.script.start();
    }

    private static boolean valid(ServerPlayer p) { return p != null && p.isAlive() && !p.isRemoved() && p.level().dimension().equals(GardenService.DIM); }

    // ------------------------------------------------------------------ Echidna in her chair
    /** The one Echidna of the Garden: reuse the saved one, discard duplicates, or create her in her chair. */
    static EchidnaEntity ensureEchidna(ServerLevel gl) {
        List<EchidnaEntity> all = gl.getEntitiesOfClass(EchidnaEntity.class, BOX);
        EchidnaEntity e = all.isEmpty() ? null : all.get(0);
        for (int i = 1; i < all.size(); i++) all.get(i).discard();
        boolean fresh = e == null;
        if (fresh) e = new EchidnaEntity(EchidnaEntities.ECHIDNA, gl);
        e.setPos(ECHIDNA_CHAIR.getX() + 0.5, ECH_Y, ECHIDNA_CHAIR.getZ() + 0.5);
        e.setYRot(EchidnaEntity.SEAT_YAW); e.yBodyRot = EchidnaEntity.SEAT_YAW; e.yBodyRotO = EchidnaEntity.SEAT_YAW;
        e.setPoseId(EchidnaEntity.POSE_SIT); e.setCup(true); e.setExpression(EchidnaEntity.EXPR_SMILE); e.playGesture(EchidnaEntity.G_NONE, 0);
        if (fresh) gl.addFreshEntity(e);
        return e;
    }

    /**
     * Garden entry cinematic: makes sure Echidna exists (spawns her in her chair only if there is none) and drops duplicates. Never moves,
     * re-poses or re-expresses an existing one, so it cannot disturb a ceremony in progress with another player.
     */
    public static void ensurePresent(ServerLevel gl) {
        if (gl.getEntitiesOfClass(EchidnaEntity.class, BOX).isEmpty()) ensureEchidna(gl);
        else dedupeEchidna(gl, active != null && !active.ech.isRemoved() ? active.ech : null);
    }

    /** Discards every Echidna of the Garden except {@code keep} (or the first one found when keep is null). Fixes the "two heads/two Echidnas in one chair" on the 2nd visit. */
    static void dedupeEchidna(ServerLevel gl, EchidnaEntity keep) {
        List<EchidnaEntity> all = gl.getEntitiesOfClass(EchidnaEntity.class, BOX);
        if (all.size() < 2) return;
        if (keep == null || !all.contains(keep)) keep = all.get(0);
        for (EchidnaEntity x : all) if (x != keep) x.discard();
    }

    // ------------------------------------------------------------------ what she knows about the player
    static Ctx ctxOf(UUID id) {
        MemoryBook b = MemoryService.bookOf(id);
        int stage = GardenService.stageOf(id);
        if (b == null) return new Ctx(0, 0, "", 0, false, 0, stage, 0);
        int tea = 0;
        for (String f : b.flags()) if (f.startsWith("echidna_tea_")) tea++;
        int topics = 0;
        for (String t : new String[] {"who", "why", "scent", "death", "trials", "soul"}) if (b.hasFlag("echidna_topic_" + t)) topics |= EchidnaDialogue.topicBit(t);
        var prev = b.previousDeath();
        return new Ctx(b.deaths(), WitchModel.levelOf(b.scent()), prev == null ? "" : prev.cause, tea, b.hasFlag("echidna_intro"), topics, stage, b.divergences(), soulOf(id));
    }

    private static SoulReading soulOf(UUID id) {
        ServerPlayer p = active == null ? null : active.server.getPlayerList().getPlayer(id);
        return p == null ? SoulReading.NONE : SoulService.reading(p);
    }

    /**
     * Echidna has just looked at this soul (the lines were already built): move the investigation one step when there was something new,
     * once per tea, and remember how much evidence she had seen.
     */
    private static void lookedAtSoul(ServerPlayer p, MemoryBook b) {
        SoulReading r = SoulService.reading(p);
        if (!r.canAdvance()) return;
        int teas = 0;
        for (String f : b.flags()) if (f.startsWith("echidna_tea_")) teas++;
        b.addFlag("echidna_soul_tea_" + teas);
        b.addFlag("echidna_soul_ev_" + r.evidence());
        if (r.stage() >= 3) return;
        SoulObservation[] steps = {SoulObservation.ECHIDNA_OD, SoulObservation.ECHIDNA_LAGNA, SoulObservation.ECHIDNA_GATE};
        b.addFlag("echidna_soul_" + (r.stage() + 1));
        SoulService.observe(p, steps[r.stage()]);
    }

    // ------------------------------------------------------------------ session
    private static final class Session implements CeremonyScript.Out {
        final UUID id; final EchidnaEntity ech; final CeremonyScript script;
        ArmorStand stand; int calib; String voicing, playerClip; int midTicks, midGesture;
        final MinecraftServer server;

        Session(ServerPlayer p, EchidnaEntity e) {
            id = p.getUUID(); ech = e; server = p.level().getServer();
            script = new CeremonyScript(() -> ctxOf(id), this);
        }

        ServerPlayer player() { return server.getPlayerList().getPlayer(id); }

        boolean seated(ServerPlayer p) { return stand != null && !stand.isRemoved() && p.getVehicle() == stand; }

        void seat(ServerPlayer p) {
            if (seated(p) || !(p.level() instanceof ServerLevel gl)) return;
            if (stand != null) stand.discard();
            double x = PLAYER_CHAIR.getX() + 0.5, z = PLAYER_CHAIR.getZ() + 0.5;
            ArmorStand st = new ArmorStand(EntityType.ARMOR_STAND, gl);
            st.setPos(x, PLAYER_FEET_Y - 0.9, z);
            st.setInvisible(true); st.setNoGravity(true); st.setSilent(true); st.addTag(TAG);
            gl.addFreshEntity(st);
            p.teleportTo(gl, x, PLAYER_FEET_Y, z, Set.<Relative>of(), -90.0F, 8.0F, true);
            if (!p.startRiding(st)) { st.discard(); p.displayClientMessage(Component.literal("No puedes sentarte ahora."), true); return; }
            stand = st; calib = 0;
        }

        /** Stand the player up (if seated), remove the seat. {@code putOnFeet}: also move the player to the floor in front of the chair. */
        void unseat(ServerPlayer p, boolean putOnFeet) {
            if (stand != null) { if (p != null && p.getVehicle() == stand) p.stopRiding(); stand.discard(); stand = null; }
            if (putOnFeet && p != null && p.level() instanceof ServerLevel gl)
                p.teleportTo(gl, PLAYER_CHAIR.getX() + 0.5, GardenPlan.SURFACE_Y + 1.0, PLAYER_CHAIR.getZ() + 2.0, Set.<Relative>of(), -90.0F, 5.0F, true);
        }

        void tick() {
            ServerPlayer p = player();
            if (!valid(p) || ech.isRemoved()) { unseat(p, false); end(); return; }
            if (stand != null && !stand.isRemoved() && calib < 30 && p.getVehicle() == stand && server.getTickCount() % 2 == 0) {   // self-calibrate the sitting height
                double dy = PLAYER_FEET_Y - p.getY();
                if (Math.abs(dy) > 0.02) { stand.setPos(stand.getX(), stand.getY() + dy * 0.7, stand.getZ()); }
                calib++;
            }
            if (stand != null && p.getVehicle() != stand && !stand.isRemoved() && stand.getPassengers().isEmpty() && calib >= 1) unseat(p, true);   // player pressed sneak
            if (midTicks > 0 && --midTicks == 0) ech.playGesture(midGesture, 24);   // second gesture in the middle of a long line
            script.tick(seated(p));
        }

        /** Cut the clip still playing (if any) for this session's player. */
        void silence() {
            if (voicing != null) { EchidnaVoice.stop(player(), voicing); voicing = null; }
            if (playerClip != null) { EchidnaVoice.stopPlayer(player(), playerClip); playerClip = null; }
        }

        void end() { silence(); closeMenu(player()); if (active == this) active = null; }

        // ---- CeremonyScript.Out
        @Override
        public void beat(Beat b) {
            ServerPlayer p = player(); if (p == null) return;
            if (b.byPlayer()) {                                    // the player's character chimes in: subtitle (+ voice), her face and pose do not change
                silence();
                if (b.voice() != null) { playerClip = b.voice(); EchidnaVoice.sayPlayer(p, b.voice()); }
                subtitle(p, 1, p.getName().getString(), b.text(), Math.max(40, b.hold() - 4));
                if (!hasSubtitles(p)) p.sendSystemMessage(Component.literal(p.getName().getString() + ": ").withStyle(ChatFormatting.AQUA).append(Component.literal(b.text()).withStyle(ChatFormatting.WHITE)));
                return;
            }
            ech.setExpression(b.expr());
            int g = b.gesture(), gt = b.gestureTicks();
            midTicks = 0;
            if (g == EchidnaEntity.G_NONE && b.text() != null && !b.action() && b.hold() >= 70) {      // she does not sit still while talking
                g = switch (b.expr()) { case 3 -> EchidnaEntity.G_THINK; case 4 -> EchidnaEntity.G_LEAN; default -> EchidnaEntity.G_NOD; };
                gt = 26;
                if (b.hold() >= 140) { midTicks = b.hold() / 2; midGesture = g == EchidnaEntity.G_NOD ? EchidnaEntity.G_LEAN : EchidnaEntity.G_NOD; }
            }
            ech.playGesture(g, gt);
            ServerLevel gl = (ServerLevel) p.level();
            if (b.gesture() == EchidnaEntity.G_POUR) gl.playSound(null, ECHIDNA_CHAIR.above(), SoundEvents.BOTTLE_EMPTY, SoundSource.AMBIENT, 0.5F, 1.1F);
            if (b.gesture() == EchidnaEntity.G_SIP) gl.playSound(null, ECHIDNA_CHAIR.above(), SoundEvents.BOTTLE_FILL, SoundSource.AMBIENT, 0.25F, 1.3F);
            if (b.text() == null) return;
            if (b.voice() != null) { silence(); voicing = b.voice(); EchidnaVoice.say(p, b.voice(), ECHIDNA_CHAIR.above()); }
            String text = b.text().replace("{n}", p.getName().getString());
            if (!b.action()) subtitle(p, 0, "Echidna", text, Math.max(40, b.hold() - 4));
            if (!hasSubtitles(p)) p.sendSystemMessage(b.action()
                ? Component.literal("* " + text + " *").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY)
                : Component.literal("Echidna: ").withStyle(ChatFormatting.LIGHT_PURPLE).append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
        }

        @Override
        public void menu(String prompt, List<Opt> options) {
            ServerPlayer p = player(); if (p == null) return;
            ech.setExpression(EchidnaEntity.EXPR_CURIOUS); ech.playGesture(EchidnaEntity.G_NONE, 0);
            if (!hasMenuUi(p)) p.sendSystemMessage(Component.literal("Echidna: ").withStyle(ChatFormatting.LIGHT_PURPLE).append(Component.literal(prompt).withStyle(ChatFormatting.WHITE)));
            if (hasMenuUi(p)) {
                MemoryBook mb = MemoryService.bookOf(id);
                List<DialogueMenuPayload.Entry> es = new java.util.ArrayList<>();
                for (Opt o : options) es.add(new DialogueMenuPayload.Entry(o.next(), o.label(), mb != null && EchidnaDialogue.topicBit(o.next()) != 0 && mb.hasFlag("echidna_topic_" + o.next())));
                try { ServerPlayNetworking.send(p, new DialogueMenuPayload(prompt, es, ech.getX(), ech.getEyeY(), ech.getZ())); return; }
                catch (Throwable t) { System.out.println("[mzcheckpoint] menu de dialogo: " + t); }
            }
            for (Opt o : options)
                p.sendSystemMessage(Component.literal("   > " + o.label()).withStyle(st -> st.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent.RunCommand("zerotea pick " + o.next()))));
        }

        @Override
        public void nodeStarted(String nodeId) {
            ServerPlayer p = player(); MemoryBook b = MemoryService.bookOf(id);
            if (p == null || b == null) return;
            if (nodeId.equals("greet_first") || nodeId.equals("greet_return")) {
                if (GardenService.stageOf(id) < EchidnaPrep.MET) GardenService.setStage(id, EchidnaPrep.MET);
                if (b.learn(MemoryType.EVENT, "echidna_met", "Conociste a Echidna, la Bruja de la Codicia", GardenService.DIM_ID.toString(), 0, 0, 0, false)) b.recordEvent("echidna_met");
            }
            if (nodeId.equals("intro")) b.addFlag("echidna_intro");
            if (EchidnaDialogue.topicBit(nodeId) != 0) b.addFlag("echidna_topic_" + nodeId);
            if (nodeId.equals("soul")) lookedAtSoul(p, b);
            if (nodeId.equals("soul_want")) b.addFlag("echidna_soul_choice_1");
            if (nodeId.equals("soul_unwant")) b.addFlag("echidna_soul_choice_2");
        }

        @Override
        public void finished(boolean tea) {
            ServerPlayer p = player(); MemoryBook b = MemoryService.bookOf(id);
            if (tea && b != null) {
                int n = ctxOf(id).teaCount() + 1;
                b.addFlag("echidna_tea_" + n);
                b.learn(MemoryType.EVENT, "echidna_tea_" + n, n == 1 ? "Tomaste el té con Echidna" : "Volviste a tomar el té con Echidna", GardenService.DIM_ID.toString(), 0, 0, 0, false);
                b.recordEvent("echidna_tea");
                if (GardenService.stageOf(id) < EchidnaPrep.TEA_SHARED) GardenService.setStage(id, EchidnaPrep.TEA_SHARED);
            }
            ech.setExpression(EchidnaEntity.EXPR_CONTENT); ech.playGesture(EchidnaEntity.G_NONE, 0);
            if (script.wakeRequested()) {                           // "Despertar": stay seated, the exit cinematic takes over (it also ends the ceremony's seat when he leaves)
                end();
                if (p != null && valid(p)) GardenService.leave(p);
                return;
            }
            if (p != null) {
                unseat(p, true);
                p.displayClientMessage(Component.literal(tea ? "El té ha terminado. Agáchate y usa una silla cuando quieras despertar." : "Puedes volver a sentarte cuando quieras."), true);
            }
            end();
        }
    }

    // ------------------------------------------------------------------ tick + housekeeping
    private static void tick(MinecraftServer s) {
        long now = s.getTickCount();
        if (now % 20 == 0) {                                    // a saved Echidna may finish loading AFTER ensureEchidna spawned a new one (2nd visit): keep exactly one
            ServerLevel g = s.getLevel(GardenService.DIM);
            if (g != null && !g.players().isEmpty()) dedupeEchidna(g, active != null && !active.ech.isRemoved() ? active.ech : null);
        }
        if (active != null) { active.tick(); return; }
        if (now - lastSweep < 200) return;                      // no ceremony: remove orphan seats (crash, disconnect) every 10 s
        lastSweep = now;
        ServerLevel gl = s.getLevel(GardenService.DIM);
        if (gl == null) return;
        for (ArmorStand a : gl.getEntitiesOfClass(ArmorStand.class, BOX, x -> x.getTags().contains(TAG) && x.getPassengers().isEmpty())) a.discard();
    }
}
