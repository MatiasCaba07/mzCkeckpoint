package com.mzcheckpoint.leviathan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.leviathan.FinaleState.Step;
import com.mzcheckpoint.lifaus.LifausData;
import com.mzcheckpoint.lifaus.LifausService;
import com.mzcheckpoint.map.MapTree;
import com.mzcheckpoint.map.MapTreeFall;
import com.mzcheckpoint.leviathan.fight.ShockGeom;
import com.mzcheckpoint.leviathan.fight.BeamGeom;
import com.mzcheckpoint.leviathan.fight.StomachCycle;
import com.mzcheckpoint.map.RezeroMap;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Phases 3-5 of the White Whale (server side; the client only draws what already existed: camera shots via {@link IntroCamPayload}, textures, particles).
 * State = {@link FinaleState} (pure, persisted in mzcheckpoint/whale_finale.txt, atomic write, every step enterable once, from its predecessor only).
 *  EYE (30%): clones retired, original presented, window to hit the eye: ranged (any projectile of a player on the head zone) OR melee (player in the air hits the head);
 *    nobody acts for 30 s -> assisted resolution (never stuck). EYE_HIT: impact shot, violent reaction. WOUNDED: normal combat, bloody texture, blood particles.
 *  ENTRY (20%): swallowed; the interior (ellipsoid chamber in the sky, see {@link FinaleGeometry}) is built slice by slice, no new dimension.
 *  INSIDE (20-5%): 3 valves (5 hits each) open the core (24 hits, each lowers the whale's health 20% -> 5%); breaking/placing blocks is blocked; contractions (crouch!).
 *  EXIT/TREE/OVERLOAD (10%): whale invulnerable (stage 8), players expelled to the tree base, Cuña de Resonancia (relic item, custom data) placed in the 4 lit roots, then the tree overloads and the players run (no QTE).
 *  FALL: {@link MapTreeFall} layer collapse (NOT a rotation) while the whale's health drains 5% -> 0; DONE: whale dies, stump stays forever, chamber dismantled, wedges purged.
 * Safety: never touches blocks outside the chamber palette/ellipsoid; forced chunks released; members re-pulled or rescued every second (death, disconnect, Return by Death).
 * UNVERIFIED APIs: AttackBlockCallback/UseBlockCallback (InteractionResult), PlayerBlockBreakEvents.BEFORE, DataComponents.CUSTOM_DATA/CUSTOM_NAME, CustomData.of/contains,
 * DamageSource#getDirectEntity/getEntity, ServerLevel#setChunkForced, ServerPlayer#teleportTo(ServerLevel,double,double,double,Set,float,float,boolean), Inventory#add.
 */
public final class WhaleFinale implements ModInitializer {
    static final int EYE_OPEN = 90, EYE_TIMEOUT = 900, HIT_LEN = 490, ENTRY_MIN = 250, EXIT_LEN = 120, EXPEL_AT = EXIT_LEN + StomachCycle.REGURG, EXPEL_LEN = 150, FALL_DELAY = 140, FALL_MIN = 600;
    /** Overload: IGNITE_SCENE ticks of short camera (the tree lights up), then OVERLOAD_LEN ticks WITH CONTROL to get at least SAFE_R blocks away from the trunk before it blows up. */
    static final int IGNITE_SCENE = 90, OVERLOAD_LEN = 300;
    static final double SAFE_R = 80.0;
    private static BlockPos[] rootPts;                                                   // the 4 resonance points on the base of the tree (computed once per encounter)
    private static final java.util.ArrayList<int[]> placeFx = new java.util.ArrayList<>();   // running placement animations {root, tick}

    private static MinecraftServer srv;
    private static FinaleState st;
    private static Path dir;
    private static boolean locked;                 // safe mode: the saved progress could not be trusted (see FinaleStore)
    private static int lockedLogAge;
    private static boolean impactDone;
    private static Vec3 eyeFrom;                   // where the eye strike came from (visual trail of the shot), null = nearest member
    private static int age, buildSlice, dismantleSlice;
    private static boolean siteBlocked, dismantled, fixturesOk, forcedChunks;
    private static final Map<UUID, Long> hitCd = new HashMap<>();

    // ------------------------------------------------------------------------------------------ init
    @Override
    public void onInitialize() {
        WhaleSounds.init();
        registerAdmin();
        ServerLifecycleEvents.SERVER_STARTED.register(WhaleFinale::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { save(); try { force(s.overworld(), false); } catch (Throwable ignored) { } });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { WhaleAftermath.serverStopped(); st = null; srv = null; dir = null; locked = false; hitCd.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] final de la ballena: " + t); } });
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> { try { onJoin(h.getPlayer()); } catch (Throwable t) { System.out.println("[mzcheckpoint] final (join): " + t); } });
        PlayerBlockBreakEvents.BEFORE.register((lv, p, pos, state, be) -> !protectedBlock(lv, pos, p));
        AttackBlockCallback.EVENT.register((p, lv, hand, pos, dir) -> onAttackBlock(p, lv, pos));
        UseBlockCallback.EVENT.register((p, lv, hand, hit) -> onUseBlock(p, lv, hand, hit.getBlockPos()));
        CommandRegistrationCallback.EVENT.register((d, r, e) -> d.register(Commands.literal("zeroleviathan").requires(RezeroMap::admin)
            .then(Commands.literal("finale")
                .then(Commands.literal("estado").executes(ctx -> {
                    String t = st == null ? "sin datos" : st.step() + " ojo=" + st.eyeMethod() + " valvulas=" + st.valvesDead() + "/3 nucleo=" + st.coreHits() + "/" + FinaleState.CORE_HITS + " cuña=" + st.wedge() + " interior=" + st.built();
                    ctx.getSource().sendSuccess(() -> Component.literal("Final de la Ballena: " + t), false);
                    return 1;
                }))
                .then(Commands.literal("recuperar").then(Commands.argument("paso", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> {
                    String name = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "paso").toUpperCase();
                    String res = recover(name);
                    ctx.getSource().sendSuccess(() -> Component.literal(res), true);
                    return 1;
                })))
                .then(Commands.literal("saltar").executes(ctx -> {      // test aid (admins only): resolves the current interactive step the way a timeout would
                    boolean ok = skip();
                    if (ok) ctx.getSource().sendSuccess(() -> Component.literal("Paso del final resuelto."), true); else ctx.getSource().sendFailure(Component.literal("No hay un paso interactivo que saltar."));
                    return ok ? 1 : 0;
                })))));
    }

    private static void registerAdmin() {
        CommandRegistrationCallback.EVENT.register((d, r, e) -> d.register(Commands.literal("zerowhale").requires(RezeroMap::admin)
            .then(Commands.literal("info").executes(ctx -> { for (String l : infoLines(ctx.getSource().getServer().overworld())) ctx.getSource().sendSuccess(() -> Component.literal(l), false); return 1; }))
            .then(Commands.literal("treeinfo").executes(ctx -> { for (String l : treeLines()) ctx.getSource().sendSuccess(() -> Component.literal(l), false); return 1; }))
            .then(Commands.literal("treefall").executes(ctx -> { String m = treeFallTest(ctx.getSource().getServer().overworld()); ctx.getSource().sendSuccess(() -> Component.literal(m), true); return 1; }))
            .then(Commands.literal("reset").executes(ctx -> { String m = resetEncounter(ctx.getSource().getServer().overworld()); ctx.getSource().sendSuccess(() -> Component.literal(m), true); return 1; }))));
    }

    private static void load(MinecraftServer s) {
        srv = s; age = 0; buildSlice = 0; dismantleSlice = 0; rootPts = null; placeFx.clear(); impactDone = false; siteBlocked = false; dismantled = false; fixturesOk = false; forcedChunks = false; locked = false; lockedLogAge = 0;
        dir = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint");
        FinaleStore.Loaded r = FinaleStore.load(dir);
        st = r.state();
        locked = r.status() == FinaleStore.Status.LOCKED;
        if (r.status() == FinaleStore.Status.RECOVERED || locked) System.out.println("[mzcheckpoint] " + r.note());
        else if (st.step() != Step.NONE) System.out.println("[mzcheckpoint] final de la Ballena: se reanuda en el paso " + st.step());
        if (!locked && st.step() == Step.DONE) WhaleAftermath.run(s);               // victory is persistent: no rain, no special mist after a restart
    }

    private static void save() {
        if (st == null || dir == null || locked || !st.dirty()) return;                 // safe mode never writes: the (corrupt) files are evidence
        try { FinaleStore.save(dir, st); st.clean(); }
        catch (IOException e) { System.out.println("[mzcheckpoint] no se pudo guardar el estado del final: " + e); }
    }

    /** True while the saved progress is untrusted: nothing advances, the whale cannot be hurt and nobody stays trapped. */
    public static boolean locked() { return locked; }

    // ------------------------------------------------------------------------------------------ hooks from the combat code
    /** True while the finale (not the normal combat AI) drives this whale. */
    public static boolean holds(LeviathanEntity w) {
        if (st == null || locked || w.isClone() || w.isCine()) return false;
        Step s = st.step();
        return s != Step.NONE && s != Step.WOUNDED && s != Step.DONE;
    }
    /** The outer whale never takes damage from players during the finale steps and from 20% on (the core is the only way down). */
    public static boolean untouchable(LeviathanEntity w) {
        if (w.stage() >= 7 || (locked && w.stage() >= 6 && !w.isClone())) return true;
        return st != null && !w.isClone() && (st.step() == Step.EYE || st.step() == Step.EYE_HIT);
    }

    /** 30% reached (stage 6 starts). Idempotent: a repeated call (reload, double event) does nothing. */
    public static void beginEye(LeviathanEntity w) {
        if (st == null || locked || w.isClone()) return;
        if (st.advance(Step.EYE)) { age = 0; addMembers(w); save(); System.out.println("[mzcheckpoint] final de la Ballena: paso EYE"); }
    }

    /** 20% reached (stage 7 starts). */
    public static void beginInside(LeviathanEntity w) {
        if (st == null || locked || w.isClone()) return;
        while (st.step().ordinal() < Step.WOUNDED.ordinal()) st.advance(Step.values()[st.step().ordinal() + 1]);     // never skip a step silently: walk through them
        if (st.advance(Step.ENTRY)) { age = 0; buildSlice = 0; siteBlocked = false; addMembers(w); save(); System.out.println("[mzcheckpoint] final de la Ballena: paso ENTRY"); }
    }

    /** From the zone hit by a player (called before damage rules). Resolves the eye strike. */
    static void onPartHit(LeviathanEntity w, int zone, DamageSource src) {
        if (st == null || locked || st.step() != Step.EYE || age < EYE_OPEN || zone != LeviathanHitboxes.HEAD || w.isClone()) return;
        var direct = src.getDirectEntity();
        var attacker = src.getEntity();
        if (!(attacker instanceof ServerPlayer sp)) return;
        eyeFrom = sp.getEyePosition();
        if (direct instanceof net.minecraft.world.entity.projectile.Projectile) resolveEye(w, FinaleState.EYE_RANGED);
        else if (direct == sp) {
            if (!sp.onGround()) resolveEye(w, FinaleState.EYE_MELEE);
            else sp.displayClientMessage(Component.literal("¡Salta para alcanzar el ojo!"), true);
        }
    }

    private static void resolveEye(LeviathanEntity w, int method) {
        if (st.setEye(method) && st.advance(Step.EYE_HIT)) { age = 0; save(); System.out.println("[mzcheckpoint] final de la Ballena: ojo herido (metodo " + method + ")"); }
    }

    /** Steering of the held whale (fills the same fields the combat attacks use). */
    static void steer(EncounterDirector c, ServerLevel sl, LeviathanEntity w) {
        c.s.clearance = 10.0; c.s.yawStep = 1.4F;
        ServerPlayer p = nearest(sl, w);
        Vec3 axis = new Vec3(axisX() + 0.5, 0, axisZ() + 0.5);
        double top = treeTopY() + 45;
        switch (st.step()) {
            case EYE -> {
                if (age < EYE_OPEN || p == null) { c.s.target = p == null ? w.position() : p.position().add(Math.cos(age * 0.02) * 70, 45, Math.sin(age * 0.02) * 70); c.s.speed = LeviathanFlight.CRUISE; }
                else { c.s.target = p.position().add(0, 5.5, 0); c.s.speed = 0.22; c.s.clearance = 3.0; }          // slow low pass: the head hangs within a jump of the player
            }
            case EYE_HIT -> { if (age < 40) { c.s.target = w.position(); c.s.speed = 0.02; c.s.yawStep = 0.1F; }                     // hovers still while the shot travels (the camera of the impact shot is fixed)
                else { c.s.target = w.position().add(Math.sin(age * 0.5) * 30, 18, Math.cos(age * 0.5) * 30); c.s.speed = 0.5; c.s.yawStep = 9.0F; } }
            case ENTRY -> {                                                              // descends onto the player: the HEAD (not the centre) arrives at the player
                if (p == null) { c.s.target = w.position(); c.s.speed = 0.1; break; }
                Vec3 off = eyeWorld(w).subtract(w.position()); Vec3 t = p.position().subtract(off.x, 0, off.z).add(0, 5, 0);
                double dd = w.position().distanceTo(t); c.s.target = t; c.s.speed = dd > 30 ? 0.4 : Math.max(0.05, dd * 0.012); c.s.clearance = 3.0; c.s.yawStep = 2.0F; }
            case EXIT -> { c.s.target = new Vec3(axis.x + 45, treeBaseY() + 45, axis.z); c.s.speed = 0.25; c.s.clearance = 8.0; }                // low over the arena: players are thrown out close to the ground
            case FALL -> {
                if (MapTreeFall.isFalling() || MapTreeFall.treeInAir()) { double fx = fallDirX, fz = fallDirZ; c.s.target = new Vec3(axis.x + fx * 75, treeBaseY() + 12, axis.z + fz * 75); c.s.speed = 0.12; c.s.clearance = 6.0; c.s.yawStep = 0.8F; }    // it drifts down to where the trunk will land: the tree crushes it
                else { c.s.target = new Vec3(axis.x, MapTree.CROWN_TOP_Y + 16, axis.z); c.s.speed = 0.15; } }
            default -> { double a = w.tickCount * 0.004; c.s.target = new Vec3(axis.x + Math.cos(a) * 55, top, axis.z + Math.sin(a) * 55); c.s.speed = 0.3; }
        }
    }

    // ------------------------------------------------------------------------------------------ tick
    private static void tick(MinecraftServer s) {
        if (st == null) return;
        ServerLevel ow = s.overworld();
        if (locked) {                                                           // safe mode: only keep people out of the chamber and remind the admin
            if (s.getTickCount() % 20 == 0) { FinaleGeometry g = geo(ow); if (g != null) for (ServerPlayer p : insideMembers(ow, g)) expel(ow, p); }
            if (++lockedLogAge % 12000 == 1) System.out.println("[mzcheckpoint] El final de la Ballena esta en MODO SEGURO (estado ilegible). /zeroleviathan finale recuperar <PASO>");
            return;
        }
        LeviathanEntity w = whale(ow);
        if (st.step() == Step.NONE) {                                           // resilience: a stage-6 whale from an older save / lost event enters the finale
            if (w != null && w.stage() == 6 && s.getTickCount() % 20 == 0) beginEye(w);
            return;
        }
        age++;
        if (st.step() == Step.DONE) { WhaleAftermath.run(s); if (!dismantled && st.built()) dismantle(ow); save(); return; }
        if (s.getTickCount() % 20 == 0) { guard(ow); if (w != null) bleed(ow, w); }
        if (s.getTickCount() % 10 == 0) purgeMobs(ow);
        switch (st.step()) {
            case EYE -> tickEye(ow, w);
            case EYE_HIT -> tickEyeHit(ow, w);
            case WOUNDED -> { }
            case ENTRY -> tickEntry(ow, w);
            case INSIDE -> tickInside(ow, w);
            case EXIT -> tickExit(ow, w);
            case TREE -> tickTree(ow, w);
            case OVERLOAD -> tickOverload(ow, w);
            case FALL -> tickFall(ow, w);
            default -> { }
        }
        if (st.step().ordinal() >= Step.TREE.ordinal() && !dismantled && st.built()) dismantle(ow);
        if (st.step() == Step.WOUNDED && w != null && w.stage() >= 7) beginInside(w);         // lost event after a reload
        save();
    }

    /** No natural spawns in the fight: vanilla hostile mobs (namespace "minecraft") are removed inside the stomach and around the tree; mod mobs (Mabeasts, cult...) and players' pets are left alone. */
    private static void purgeMobs(ServerLevel sl) {
        FinaleGeometry g = geo(sl);
        java.util.List<AABB> zones = new java.util.ArrayList<>();
        if (g != null) { int[] k = g.core(); zones.add(new AABB(k[0] - 40, k[1] - 40, k[2] - 40, k[0] + 40, k[1] + 40, k[2] + 40)); }
        zones.add(new AABB(axisX() - 110, treeBaseY() - 20, axisZ() - 110, axisX() + 110, treeTopY() + 60, axisZ() + 110));
        for (AABB z : zones)
            for (net.minecraft.world.entity.monster.Monster m : sl.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, z))
                if ("minecraft".equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace()) && m.getTags().isEmpty() && !m.hasCustomName()) m.discard();
    }

    private static void tickEye(ServerLevel sl, LeviathanEntity w) {
        if (w == null) return;
        if (age == 1) {
            // (no extra cinematic before the eye strike any more: the player gets control right away and the clones stay)
            snd(sl, w, WhaleSounds.SKY_RUMBLE, 8.0F, 0.8F);
        }
        if (age == 50) snd(sl, w, WhaleSounds.ROAR, 12.0F, 0.7F);
        if (age == EYE_OPEN) msgAll(sl, "¡El ojo de la Ballena! Dispara un proyectil a su cabeza o salta y golpéala.");
        if (age > 0 && age % 40 == 0 && age >= EYE_OPEN) hint(sl, w);
        if (age >= EYE_TIMEOUT) resolveEye(w, FinaleState.EYE_ASSISTED);
    }

    private static void tickEyeHit(ServerLevel sl, LeviathanEntity w) {
        if (w == null) { if (age > 20) { st.advance(Step.WOUNDED); } return; }
        Vec3 eye = eyeWorld(w);
        if (age == 1) {
            final int variant = st.eyeMethod() == FinaleState.EYE_RANGED ? 0 : st.eyeMethod() == FinaleState.EYE_MELEE ? 1 : 2;      // the three outcomes are identical for the state; only the framing differs
            WhaleScenes.play(members(sl, w), pl -> { var e = pl.getEyePosition(); return SceneBuilder.eyeHit(variant, w.getX(), w.getY(), w.getZ(), eye.x, eye.y, eye.z, w.getYRot(), e.x, e.y, e.z); }, true);
            if (eyeFrom == null) { ServerPlayer n0 = nearest(sl, w); eyeFrom = n0 == null ? eye.add(0, -10, 14) : n0.getEyePosition(); }
        }
        if (age >= 1 && age <= 28 && eyeFrom != null) {                          // the shot is SEEN travelling to the eye (3 particles per tick along the path)
            for (int k = 0; k < 3; k++) { double u = (age * 3 + k) / 84.0; sl.sendParticles(st.eyeMethod() == FinaleState.EYE_MELEE ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.CRIT, eyeFrom.x + (eye.x - eyeFrom.x) * u, eyeFrom.y + (eye.y - eyeFrom.y) * u, eyeFrom.z + (eye.z - eyeFrom.z) * u, 1, 0.05, 0.05, 0.05, 0.0); }
        }
        if (age == 30) {                                                         // the impact, exactly when the trail reaches the eye
            w.forceMouth(1F);
            snd(sl, eye.x, eye.y, eye.z, WhaleSounds.EYE_HIT, 8.0F, 1.0F);
            sl.sendParticles(ParticleTypes.EXPLOSION, eye.x, eye.y, eye.z, 6, 1.5, 1.5, 1.5, 0.1);
            sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, eye.x, eye.y, eye.z, 12, 0.8, 0.8, 0.8, 0.2);
        }
        if (age % 4 == 0 && age < 80) sl.sendParticles(ParticleTypes.LAVA, eye.x, eye.y, eye.z, 4, 1.2, 1.2, 1.2, 0.2);
        if (age == 45) snd(sl, w, WhaleSounds.ROAR_PAIN, 10.0F, 1.0F);
        if (age == 200) {                                                         // the clones dissolve one by one like holograms: the camera shows each of them in turn
            msgAll(sl, "Los clones se desvanecen...");
            final java.util.List<Vec3> cps = LeviathanClones.positions();
            LeviathanClones.retire();
            WhaleScenes.play(members(sl, w), pl -> { var e = pl.getEyePosition(); double[][] cl = new double[cps.size()][]; for (int i = 0; i < cl.length; i++) cl[i] = new double[] {cps.get(i).x, cps.get(i).y, cps.get(i).z}; return SceneBuilder.holo(e.x, e.y, e.z, cl); }, true);
        }
        if (age == 320) {                                                         // wounded transformation: pulls away, the wounded eye, writhing, full body
            w.releaseMouth();
            WhaleScenes.play(members(sl, w), pl -> SceneBuilder.wounded(w.getYRot(), eye.x, eye.y, eye.z, w.getX(), w.getY(), w.getZ()), true);
            snd(sl, w, WhaleSounds.ROAR, 12.0F, 0.6F);
        }
        if (age == 450) snd(sl, w, WhaleSounds.MIST_MOVE, 6.0F, 1.0F);           // the mist moves as the aggressive phase begins
        if (age >= HIT_LEN) {
            if (st.advance(Step.WOUNDED)) { eyeFrom = null; msgAll(sl, "La Ballena ha perdido un ojo. ¡Está más furiosa!"); System.out.println("[mzcheckpoint] final de la Ballena: WOUNDED"); }
        }
    }

    // ---- interior
    private static void tickEntry(ServerLevel sl, LeviathanEntity w) {
        FinaleGeometry g = geo(sl);
        if (age == 1) { if (w != null) {
                w.forceMouth(1F); snd(sl, w, WhaleSounds.ROAR, 12.0F, 0.55F);
                final Vec3 m = eyeWorld(w).add(0, -11, 0);          // out through the belly (the cut), below the whale: the player drops out downwards
                WhaleScenes.play(members(sl, w), pl -> SceneBuilder.swallow(w.getYRot(), w.getX(), w.getY(), w.getZ(), m.x, m.y, m.z), true);
            }
            msgAll(sl, "La Ballena abre las fauces..."); }
        if (age == 120 && w != null) snd(sl, w, WhaleSounds.SWALLOW, 10.0F, 1.0F);
        if (age == 150 && w != null) { snd(sl, w, WhaleSounds.INSIDE_AMBIENCE, 6.0F, 0.8F); snd(sl, w, WhaleSounds.ROAR_INNER, 6.0F, 0.7F); }      // inside sounds under the black
        if (g != null && !st.built() && !siteBlocked) {
            force(sl, true);
            build(sl, g);
        }
        boolean ready = g == null || siteBlocked || st.built();
        if (!ready || age < ENTRY_MIN) return;
        if (w != null) w.releaseMouth();
        force(sl, false);
        if (g == null || siteBlocked) {                                        // no free site: the interior is skipped (documented), health goes to 5% and the finale goes on
            msgAll(sl, "El interior no se pudo formar; el núcleo cede por sí solo.");
            if (g != null) st.markBuilt();                                       // partial palette-only blocks are removed by dismantle()
            st.advance(Step.INSIDE);
            finishCore(sl, w);
            return;
        }
        if (!st.advance(Step.INSIDE)) return;
        age = 0; fixturesOk = false; resetStomach(); stomachHold = 300;
        int[] e = g.entry();
        for (ServerPlayer p : members(sl, w)) { st.addMember(p.getUUID()); tp(p, sl, e[0] + 0.5, e[1], e[2] + 0.5); }
        msgAll(sl, "Estás dentro de la Ballena. El estómago digiere en ciclos: sube a las cornisas cuando suba el ácido, golpea cada válvula solo cuando quede abierta y agotada, y luego destruye el núcleo cuando lata.");
        final double[][] vs = new double[FinaleState.VALVES][]; for (int i = 0; i < vs.length; i++) { int[] v = g.valve(i); vs[i] = new double[] { v[0] + 0.5, v[1] + 1.5, v[2] + 0.5 }; }
        final int[] ck = g.core();
        WhaleScenes.play(members(sl, w), pl -> { var pe = pl.getEyePosition(); return SceneBuilder.interior(pe.x, pe.y, pe.z, vs, ck[0] + 0.5, ck[1] + 0.5, ck[2] + 0.5); }, true);
        sl.playSound(null, e[0] + 0.5, e[1], e[2] + 0.5, WhaleSounds.INSIDE_AMBIENCE, SoundSource.HOSTILE, 3.0F, 1.0F);
    }

    // ---- stomach state (phase 4, in-memory: a restart simply begins a new calm; valve progress and kills persist in FinaleState)
    private static final java.util.Random STOM = new java.util.Random();
    private static final int[] valveShown = new int[FinaleState.VALVES];           // 0 closed, 1 open/exhausted (broken valves are skipped)
    private static int coreShown = -1, waveStart = -1;
    private static final java.util.Set<UUID> waveHit = new java.util.HashSet<>();
    private static final List<double[]> reflux = new ArrayList<>();                // {sx, sy, sz, dx, dy, dz, fireAt}
    private static int emptyTicks;                                                    // ticks with nobody fighting inside
    private static final List<double[]> drips = new ArrayList<>();                 // {x, z, fireAt}

        private static WhaleRay rayEnt;
    private static void killRay() { if (rayEnt != null && !rayEnt.isRemoved()) rayEnt.discard(); rayEnt = null; }
    private static void resetStomach() { killRay(); rayStart = -1; rayHit.clear(); java.util.Arrays.fill(valveShown, 0); coreShown = -1; waveStart = -1; waveHit.clear(); drips.clear(); reflux.clear(); emptyTicks = 0; }
    private static boolean[] deadMask() { boolean[] d = new boolean[FinaleState.VALVES]; for (int i = 0; i < d.length; i++) d[i] = st.valveDead(i); return d; }
    private static List<ServerPlayer> fighters(ServerLevel sl, FinaleGeometry g) { List<ServerPlayer> r = new ArrayList<>(); for (ServerPlayer p : insideMembers(sl, g)) if (!p.isCreative()) r.add(p); return r; }

    private static double[] nicheCentre(FinaleGeometry g, int i) { double a = Math.toRadians(90 + 120.0 * i + 30); return new double[] {Math.round(g.cx + Math.cos(a) * 15.5) + 0.5, g.floorTop() + 1, Math.round(g.cz + Math.sin(a) * 15.5) + 0.5}; }
    private static boolean inNiche(FinaleGeometry g, ServerPlayer p) { for (int i = 0; i < FinaleState.VALVES; i++) { double[] c = nicheCentre(g, i); if (Math.hypot(p.getX() - c[0], p.getZ() - c[2]) <= StomachCycle.NICHE_R && p.getY() >= c[1] + 0.5) return true; } return false; }

    private static int stomachHold = 0, rayStart = -1, rayDir = 1; private static double rayA0; private static final double RAY_LEN = 20.0;
    private static final java.util.Map<java.util.UUID, Integer> wasInAcid = new java.util.HashMap<>();
    private static int stoneLift = 0;
    private static final java.util.Map<java.util.UUID, Integer> rayHit = new java.util.HashMap<>();
    private static void tickInside(ServerLevel sl, LeviathanEntity w) {
        FinaleGeometry g = geo(sl);
        if (g == null) return;
        if (!fixturesOk && age > 5) { fixtures(sl, g); fixturesOk = true; }
        if (stomachHold > 0) { if (--stomachHold == 0) { age = 0; resetStomach(); } return; }      // the entry scene is playing: the cycle (acid!) starts only when it ends (before, the acid rose under the frozen player)
        if (age % 160 == 0 && age > 0) { int[] a = g.entry(); sl.playSound(null, a[0] + 0.5, a[1], a[2] + 0.5, WhaleSounds.INSIDE_AMBIENCE, SoundSource.HOSTILE, 3.0F, 1.0F); }
        int[] k = g.core();
        List<ServerPlayer> ps = fighters(sl, g);
        if (age % 10 == 0) WhaleMusic.inside(sl, ps);
        boolean[] dead = deadMask();
        StomachCycle.Phase ph = StomachCycle.phase(age);
        int ct = StomachCycle.at(age), vv = StomachCycle.ventValve(age, dead);
        if (age % 20 == 0) {
            sl.playSound(null, k[0], k[1], k[2], WhaleSounds.CORE_PULSE, SoundSource.HOSTILE, 3.0F, st.coreExposed() ? 1.25F : 0.85F);
            sl.sendParticles(ParticleTypes.CRIMSON_SPORE, k[0] + 0.5, k[1] + 3, k[2] + 0.5, 12, 8, 3, 8, 0.0);
        }
        // --- cycle announcements (sound first, text second: the room is readable without the chat)
        if (ct == StomachCycle.T_RISE) { sl.playSound(null, k[0], k[1], k[2], WhaleSounds.ROAR_INNER, SoundSource.HOSTILE, 6.0F, 0.6F); msgAll(sl, "Algo gorgotea en el fondo... ¡sube a las cornisas!"); }
        if (ct == StomachCycle.T_VENT && vv >= 0) { int[] v = g.valve(vv); sl.playSound(null, v[0], v[1], v[2], SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.HOSTILE, 6.0F, 0.5F); msgAll(sl, "Una válvula empieza a exhalar..."); }
        if (ct == StomachCycle.T_VENT + StomachCycle.EXHAUST_FROM && vv >= 0) { int[] v = g.valve(vv); sl.playSound(null, v[0], v[1], v[2], WhaleSounds.CORE_PULSE, SoundSource.HOSTILE, 6.0F, 0.5F); msgAll(sl, "¡La válvula quedó abierta y agotada! ¡Golpéala ahora!"); }
        if (ph == StomachCycle.Phase.VENT && vv >= 0 && age % 4 == 0) { int[] v = g.valve(vv); sl.sendParticles(ParticleTypes.CLOUD, v[0] + 0.5, v[1] + 1.5, v[2] + 0.5, 6, 1.2, 1.2, 1.2, 0.04); }
        // --- valves: closed (lit) or open while exhausted. Blocks change only on transitions.
        for (int i = 0; i < FinaleState.VALVES; i++) {
            if (st.valveDead(i)) continue;
            final int want = StomachCycle.exhausted(age, i, dead) ? 1 : 0;
            if (want != valveShown[i]) { valveShown[i] = want; final int[] c = g.valve(i); BlockJournal.unrecorded(() -> setPatch(sl, c, want == 1 ? WhaleBlocks.VALVE_OPEN : WhaleBlocks.VALVE)); }
            if (want == 0 && age % 20 == 0) { int[] v = g.valve(i); sl.sendParticles(ParticleTypes.END_ROD, v[0] + 0.5, v[1] + 2, v[2] + 0.5, 3, 0.6, 0.6, 0.6, 0.01); }
        }
        if (StomachCycle.windowClosed(age)) for (int i = 0; i < FinaleState.VALVES; i++) if (st.resetValve(i)) { msgAll(sl, "La válvula se cierra y se recompone: hay que golpearla sin pausa."); save(); }
        if (age % 70 == 0 && StomachCycle.acid(age) > 0.3) sl.playSound(null, k[0], k[1] - 3, k[2], WhaleSounds.ACID_BUBBLES, SoundSource.HOSTILE, 3.0F, 1.0F);
        // --- acid: rises in RISE, drains in DRAIN; below the surface it burns (ledges stay dry)
        double acid = StomachCycle.acid(age), surface = g.floorTop() + 1.0;
        AcidSurface.update(sl, g, acid, age);
        liftStones(sl, g, ps, (int) Math.floor(acid));
        if (age % 4 == 0) HpBars.update(sl, g, st);
        if (acid > 0.05) {
            if (age % 4 == 0) for (int n = 0; n < 8; n++) {
                double a = STOM.nextDouble() * Math.PI * 2, r = Math.sqrt(STOM.nextDouble()) * 19.0, x = g.cx + 0.5 + Math.cos(a) * r, z = g.cz + 0.5 + Math.sin(a) * r;
                if (g.inHollow((int) Math.floor(x), g.floorTop() + 1, (int) Math.floor(z))) { sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0x8BFF2A, 2.6F), x, surface + acid, z, 1, 0.0, 0.0, 0.0, 0.0); if (STOM.nextInt(2) == 0) sl.sendParticles(WhaleParticles.ACID, x, surface + acid + 0.3, z, 1, 0.1, 0.2, 0.1, 0.0); }
            }
            for (ServerPlayer p : ps) {                                                       // acid behaves like water: it holds you up, slows you and you can swim on it
                if (p.isCreative() || p.isSpectator() || LeviathanRide.isRiding(p.getUUID())) continue;
                double depth = surface + acid - p.getY();                                      // blocks of body below the surface
                if (depth <= 0.15) {                                                           // just left the acid: keep the water-exit boost so a 2-high ledge can be climbed from below
                    Integer rec = wasInAcid.get(p.getUUID());
                    if (rec != null) { if (rec <= 1) wasInAcid.remove(p.getUUID()); else wasInAcid.put(p.getUUID(), rec - 1);
                        if (p.horizontalCollision && p.getDeltaMovement().y < 0.42) { Vec3 v0 = p.getDeltaMovement(); p.setDeltaMovement(v0.x, 0.42, v0.z); p.hurtMarked = true; } }
                    continue;
                }
                wasInAcid.put(p.getUUID(), 8);
                Vec3 v = p.getDeltaMovement(); double vy = v.y * 0.8 + (depth > 1.0 ? 0.075 : depth > 0.45 ? 0.03 : 0.0);
                if (depth <= 1.0 && vy > 0.18) vy = 0.18;
                boolean climb = p.horizontalCollision;                                                // like vanilla water: pushing against a ledge lifts you out
                if (climb) vy = 0.42;
                p.setDeltaMovement(v.x * 0.86, climb ? vy : Math.min(vy, 0.30), v.z * 0.86); p.hurtMarked = true; p.fallDistance = 0F;
                if (age % 6 == 0) sl.sendParticles(ParticleTypes.SPLASH, p.getX(), surface + acid, p.getZ(), 6, 0.4, 0.05, 0.4, 0.1);
            }
            if (age % 10 == 0) for (ServerPlayer p : ps) if (StomachCycle.submerged(p.getY() - surface, acid)) {
                p.hurtServer(sl, sl.damageSources().magic(), 2.0F);
                sl.sendParticles(ParticleTypes.ITEM_SLIME, p.getX(), p.getY() + 0.5, p.getZ(), 6, 0.3, 0.3, 0.3, 0.05);
            }
        }
        // --- reset: nobody left inside for 30 s -> partial valve progress is wiped and the cycle restarts from the calm (dead valves and the whale's health stay)
        if (ps.isEmpty()) { if (++emptyTicks == 600) { boolean any = false; for (int i = 0; i < FinaleState.VALVES; i++) any |= st.resetValve(i); AcidSurface.clear(sl); HpBars.clear(sl); age = 0; resetStomach(); if (any) save(); } } else emptyTicks = 0;
        // --- reflux: the venting valve (still intact) aims at the nearest fighter and spits acid along that line 25 ticks later; step out of the line
        if (StomachCycle.refluxLock(age) && vv >= 0 && !ps.isEmpty()) {
            int[] v = g.valve(vv); double sx = v[0] + 0.5, sy = v[1] + 0.5, sz = v[2] + 0.5; ServerPlayer near = null; double bd = 1e18;
            for (ServerPlayer p : ps) { double dd = p.distanceToSqr(sx, sy, sz); if (dd < bd) { bd = dd; near = p; } }
            double[] dr = BeamGeom.norm(new double[] {near.getX() - sx, near.getY() + 1.0 - sy, near.getZ() - sz});
            reflux.add(new double[] {sx, sy, sz, dr[0], dr[1], dr[2], age + StomachCycle.REFLUX_DELAY});
            sl.playSound(null, sx, sy, sz, SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.HOSTILE, 6.0F, 0.4F);
        }
        for (java.util.Iterator<double[]> it = reflux.iterator(); it.hasNext();) {
            double[] j = it.next(); double len = 34.0;
            if (age < j[6]) { if (age % 3 == 0) for (double d = 2; d < len; d += 4) sl.sendParticles(ParticleTypes.CRIMSON_SPORE, j[0] + j[3] * d, j[1] + j[4] * d, j[2] + j[5] * d, 1, 0.05, 0.05, 0.05, 0.0); continue; }
            it.remove();
            sl.playSound(null, j[0], j[1], j[2], SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 8.0F, 0.5F);
            net.minecraft.core.particles.DustParticleOptions acidDust = new net.minecraft.core.particles.DustParticleOptions(0x8BFF2A, 2.0F);
            for (double d = 1; d < len; d += 1.0) { sl.sendParticles(acidDust, j[0] + j[3] * d, j[1] + j[4] * d, j[2] + j[5] * d, 2, 0.25, 0.25, 0.25, 0.0); if (((int) d & 1) == 0) sl.sendParticles(WhaleParticles.ACID, j[0] + j[3] * d, j[1] + j[4] * d, j[2] + j[5] * d, 1, 0.3, 0.3, 0.3, 0.0); }
            double[] a0 = {j[0], j[1], j[2]}, b0 = {j[0] + j[3] * len, j[1] + j[4] * len, j[2] + j[5] * len};
            for (ServerPlayer p : ps) { var c = p.getBoundingBox().getCenter(); if (BeamGeom.segDist(a0, b0, new double[] {c.x, c.y, c.z}) <= 1.6) { p.hurtServer(sl, sl.damageSources().magic(), 6.0F); p.setDeltaMovement(p.getDeltaMovement().add(j[3] * 0.8, 0.3, j[5] * 0.8)); p.hurtMarked = true; } }
        }
        // --- lit niches: during the contraction the ledges glow; standing on one shelters from the pulse
        if (StomachCycle.nicheLit(age) && age % 6 == 0) for (int i = 0; i < FinaleState.VALVES; i++) { double[] c = nicheCentre(g, i); for (int n = 0; n < 16; n++) { double a = Math.PI * 2 * n / 16; sl.sendParticles(ParticleTypes.END_ROD, c[0] + Math.cos(a) * StomachCycle.NICHE_R, c[1] + 2.2, c[2] + Math.sin(a) * StomachCycle.NICHE_R, 1, 0, 0.05, 0, 0.0); } }
        // --- drips (Gotera): a ring marks the spot, 25 ticks later acid falls there
        if (ph != StomachCycle.Phase.CONTRACT && age % 60 == 30 && !ps.isEmpty()) {
            ServerPlayer t = ps.get(STOM.nextInt(ps.size()));
            double dx = t.getX() + (STOM.nextDouble() - 0.5) * 5, dz = t.getZ() + (STOM.nextDouble() - 0.5) * 5;
            if (g.inHollow((int) Math.floor(dx), g.floorTop() + 1, (int) Math.floor(dz))) drips.add(new double[] {dx, dz, age + 25});
        }
        for (java.util.Iterator<double[]> it = drips.iterator(); it.hasNext();) {
            double[] d = it.next();
            if (age % 3 == 0) for (int n = 0; n < 12; n++) { double a = Math.PI * 2 * n / 12; sl.sendParticles(ParticleTypes.CRIMSON_SPORE, d[0] + Math.cos(a) * 1.6, surface + 0.2, d[1] + Math.sin(a) * 1.6, 1, 0, 0.05, 0, 0.0); }
            if (age >= d[2]) {
                it.remove();
                sl.playSound(null, d[0], surface, d[1], SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 3.0F, 0.6F);
                sl.sendParticles(ParticleTypes.ITEM_SLIME, d[0], surface + 0.5, d[1], 30, 0.8, 0.4, 0.8, 0.1);
                for (ServerPlayer p : ps) if (Math.hypot(p.getX() - d[0], p.getZ() - d[1]) <= 1.8 && p.getY() - surface < 1.5) p.hurtServer(sl, sl.damageSources().magic(), 5.0F);
            }
        }
        // --- Core ray ("Rayo del núcleo"): a green beam turns once around the core at floor level; jump it (or stand on a ledge / platform). 50 ticks of warning line, then one turn.
        if (rayStart < 0 && (ct == 170 || ct == 860) && !ps.isEmpty()) {
            rayStart = age; rayA0 = STOM.nextDouble() * Math.PI * 2; rayDir = STOM.nextBoolean() ? 1 : -1; rayHit.clear();
            sl.playSound(null, k[0], k[1], k[2], WhaleSounds.CALL, SoundSource.HOSTILE, 8.0F, 0.6F);
            msgAll(sl, "¡El núcleo carga un rayo verde a la altura de las plataformas! Salta cuando pase o bájate al suelo.");
        }
        if (rayStart >= 0 && st.coreDead()) { rayStart = -1; killRay(); }
        if (rayStart >= 0) {
            final int TEL = 50, SWEEP = 130; int rt = age - rayStart;
            double cx0 = k[0] + 0.5, cz0 = k[2] + 0.5, by = surface + stoneLift + 1.6;          // at the height of the stepping stones / upper ledge steps: standing on them is the challenge, the floor below is safe
            double ang = rayA0 + rayDir * Math.toRadians(2.8) * Math.max(0, rt - TEL), ux = Math.cos(ang), uz = Math.sin(ang);
            net.minecraft.core.particles.DustParticleOptions green = new net.minecraft.core.particles.DustParticleOptions(0x45FF6B, rt < TEL ? 1.0F : 2.6F);
            if (rt < TEL) { if (rt % 2 == 0) for (double d = 3; d <= RAY_LEN; d += 1.5) sl.sendParticles(green, cx0 + ux * d, by, cz0 + uz * d, 1, 0.05, 0.05, 0.05, 0.0); if (rt % 10 == 0) sl.playSound(null, k[0], k[1], k[2], WhaleSounds.CORE_PULSE, SoundSource.HOSTILE, 4.0F, 1.4F + rt / 100F); }
            else {
                if (rayEnt == null || rayEnt.isRemoved()) { rayEnt = new WhaleRay(LeviathanEntities.RAY, sl); rayEnt.setPos(cx0, by, cz0); sl.addFreshEntity(rayEnt); }
                float pw = (float) Math.min(1.0, Math.min((rt - TEL + 1) / 6.0, (TEL + SWEEP - rt) / 6.0));
                rayEnt.set((float) Math.toDegrees(ang), (float) (RAY_LEN - 3.0), Math.max(0.05F, pw));             // drawn by WhaleRayRenderer: the horn beam's own geometry, in green
                for (double d = 3; d <= RAY_LEN; d += 4.0) sl.sendParticles(WhaleParticles.SPARK, true, true, cx0 + ux * d, by, cz0 + uz * d, 1, 0.6, 0.6, 0.6, 0.0);
                if (rt % 8 == 0) sl.playSound(null, k[0], k[1], k[2], WhaleSounds.IMPACT, SoundSource.HOSTILE, 3.0F, 1.6F);
                for (ServerPlayer p : ps) {
                    double rx = p.getX() - cx0, rz = p.getZ() - cz0, along = rx * ux + rz * uz, perp = Math.abs(-rx * uz + rz * ux);
                    if (along < 2.0 || along > RAY_LEN + 1 || perp > 1.7 || p.getY() - surface - stoneLift < 0.9 || p.getY() - surface - stoneLift > 1.7) continue;           // only feet at platform height are hit: a jump clears it, the floor below is safe
                    Integer until = rayHit.get(p.getUUID()); if (until != null && until > age) continue;
                    rayHit.put(p.getUUID(), age + 25);
                    p.hurtServer(sl, sl.damageSources().magic(), 5.0F); p.setDeltaMovement(p.getDeltaMovement().add(-uz * rayDir * 0.6, 0.45, ux * rayDir * 0.6)); p.hurtMarked = true;
                }
            }
            if (rt >= TEL + SWEEP) { rayStart = -1; killRay(); }
        }
        // --- contraction: a felt warning, then a pulse (crouch to ride it out); the peristaltic wave follows
        if (ct >= StomachCycle.T_CONTRACT && ct < StomachCycle.T_DRAIN && age % 2 == 0) {                    // the walls visibly close in: rings of flesh-coloured sparks shrink towards the core, faster as the pulse nears
            double f = (ct - StomachCycle.T_CONTRACT) / (double) StomachCycle.CONTRACT, rr = 19.0 - 13.0 * f * f;
            net.minecraft.core.particles.DustParticleOptions flesh = new net.minecraft.core.particles.DustParticleOptions(0xE0303C, 2.4F);
            for (int h = 0; h < 6; h++) for (int n = 0; n < 48; n++) { double an = Math.PI * 2 * n / 48; sl.sendParticles(flesh, true, true, g.cx + 0.5 + Math.cos(an) * rr, g.floorTop() + 2.0 + h * 2.6, g.cz + 0.5 + Math.sin(an) * rr, 1, 0.1, 0.2, 0.1, 0.0); }
            for (ServerPlayer p : ps) sl.sendParticles(WhaleParticles.SHOCK, p.getX(), p.getY() + 1, p.getZ(), 1, 1.5, 0.8, 1.5, 0.0);
            if (age % 12 == 0) sl.playSound(null, k[0], k[1], k[2], SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 6.0F, 0.6F + 0.5F * (float) f);
        }
        if (StomachCycle.contractionWarning(age)) { msgAll(sl, "¡Las paredes del estómago se cierran! Agáchate (Shift) o sube a una cornisa."); sl.playSound(null, k[0], k[1], k[2], WhaleSounds.CONTRACT, SoundSource.HOSTILE, 5.0F, 1.0F); }
        if (ct == StomachCycle.T_DRAIN - 10) for (ServerPlayer p : ps) sl.sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 1, p.getZ(), 25, 4, 2, 4, 0.02);
        if (StomachCycle.contractionPulse(age)) {
            for (ServerPlayer p : ps) if (!p.isShiftKeyDown() && !inNiche(g, p)) { p.hurtServer(sl, sl.damageSources().generic(), 4.0F); p.setDeltaMovement(p.getDeltaMovement().add(0, 0.5, 0)); p.hurtMarked = true; }
            waveStart = age + 20; waveHit.clear();
        }
        if (waveStart >= 0 && age >= waveStart) {           // Ola: leaves the core along the floor; jump it (or stand on a ledge)
            double r = ShockGeom.radius(age - waveStart + 1, 0.55, 22.0);
            if (age % 2 == 0) for (int n = 0; n < 40; n++) {
                double a = Math.PI * 2 * n / 40, x = k[0] + 0.5 + Math.cos(a) * r, z = k[2] + 0.5 + Math.sin(a) * r;
                if (g.inHollow((int) Math.floor(x), g.floorTop() + 1, (int) Math.floor(z))) sl.sendParticles(ParticleTypes.SMOKE, x, surface + 0.3, z, 1, 0.1, 0.1, 0.1, 0.0);
            }
            for (ServerPlayer p : ps) {
                if (waveHit.contains(p.getUUID())) continue;
                if (!ShockGeom.hits(Math.hypot(p.getX() - k[0] - 0.5, p.getZ() - k[2] - 0.5), r, 1.5, p.getY() - surface, 0.9)) continue;
                waveHit.add(p.getUUID()); p.hurtServer(sl, sl.damageSources().generic(), 4.0F); p.setDeltaMovement(p.getDeltaMovement().add(0, 0.4, 0)); p.hurtMarked = true;
            }
            if (r >= 22.0) waveStart = -1;
        }
        // --- core: it beats once exposed (open = red = vulnerable, closed = rebounds the hit)
        if (st.coreExposed() && !st.coreDead()) {
            final int want = StomachCycle.coreOpen(age) ? 1 : 0;
            if (want != coreShown) { coreShown = want; BlockJournal.unrecorded(() -> setCluster(sl, k, want == 1 ? WhaleBlocks.CORE_OPEN : WhaleBlocks.CORE)); sl.playSound(null, k[0], k[1], k[2], WhaleSounds.CORE_PULSE, SoundSource.HOSTILE, 5.0F, want == 1 ? 1.4F : 0.6F); }
        }
        if (st.coreDead()) finishCore(sl, w);
    }


    /** The rustic rafts rest on the floor and rise with the acid (one block per whole block of acid); players standing on them are carried up so they never get buried. */
    private static void liftStones(ServerLevel sl, FinaleGeometry g, java.util.List<ServerPlayer> ps, int lift) {
        final int old = stoneLift, dy = lift - old;
        java.util.HashSet<Long> cols = new java.util.HashSet<>(); for (int[] c : g.stones()) cols.add(((long) c[0] << 32) ^ (c[2] & 0xffffffffL));
        if (dy != 0) {                                                            // blocks first, so the new top already exists when the players are moved onto it
            stoneLift = lift;
            BlockJournal.unrecorded(() -> {
                for (int[] c : g.stones()) {
                    BlockPos from = new BlockPos(c[0], c[1] - 1 + old, c[2]), to = new BlockPos(c[0], c[1] - 1 + lift, c[2]);
                    Block kind = STONE_KINDS[g.stoneKind(c[0], c[2])];
                    if (sl.getBlockState(to).isAir()) sl.setBlock(to, kind.defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (from.getY() != to.getY() && sl.getBlockState(from).is(kind)) sl.setBlock(from, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            });
        }
        final double top = g.floorTop() + 2.0 + lift;                              // walking surface of the rafts
        for (ServerPlayer p : ps) {
            if (p.isSpectator()) continue;
            var bb = p.getBoundingBox();                                           // any part of the hitbox over a raft counts (standing on the edge too)
            boolean over = false;
            for (int x = (int) Math.floor(bb.minX); x <= (int) Math.floor(bb.maxX) && !over; x++)
                for (int z = (int) Math.floor(bb.minZ); z <= (int) Math.floor(bb.maxZ); z++)
                    if (cols.contains(((long) x << 32) ^ (z & 0xffffffffL))) { over = true; break; }
            if (!over) continue;
            double rel = p.getY() - top;                                           // 0 = standing on top
            if (rel < -1.6 || rel > 0.9) continue;                                 // not on it (jumping high or in the acid below): leave alone
            if (rel < -0.02) { tp(p, sl, p.getX(), top, p.getZ()); p.setDeltaMovement(p.getDeltaMovement().x, 0, p.getDeltaMovement().z); p.setOnGround(true); }       // sunk into the block: back on top
        }
    }

    private static void finishCore(ServerLevel sl, LeviathanEntity w) {
        killRay(); rayStart = -1; rayHit.clear();
        if (st.step() != Step.INSIDE || !st.advance(Step.EXIT)) return;      // only once, only from INSIDE
        age = 0; wallHits = 0; expelAt = Integer.MAX_VALUE; wallPos = null;
        st.grantWedge();
        if (w != null) { w.setStage(8); w.setHealth(w.getMaxHealth() * FinaleState.HP_FINAL); w.releaseMouth(); }
        FinaleGeometry g = geo(sl);
        if (g != null) { int[] k = g.core();                                   // the cut is shown first: the stomach opens at EXIT age 45 (tickExit), in sync with the scene
            final int[] kk = k;
            WhaleScenes.play(insideMembers(sl, g), pl -> { var pe = pl.getEyePosition(); return SceneBuilder.coreDown(pe.x, pe.y, pe.z, kk[0] + 0.5, kk[1] + 0.5, kk[2] + 0.5); }, true); }
        msgAll(sl, "El núcleo estalla. La Ballena queda a un 5% e inmune. Aparece la Cuña de Resonancia de Flugel.");
        giveWedges(sl);
    }

    private static void tickExit(ServerLevel sl, LeviathanEntity w) {
        if (w != null && w.stage() < 8) { w.setStage(8); w.setHealth(Math.min(w.getHealth(), w.getMaxHealth() * FinaleState.HP_FINAL)); }
        st.grantWedge();                                                          // idempotent: a lost grant can never leave the finale without its wedge
        if (age % 20 == 0) giveWedges(sl);
        FinaleGeometry gx = geo(sl);
        if (gx != null) {                                                        // stomach cut sequence (matches SceneBuilder.coreDown)
            int[] k = gx.core();
            if (age >= 22 && age < 45 && age % 3 == 0) { sl.sendParticles(ParticleTypes.SWEEP_ATTACK, k[0] + 0.5, k[1] + 1.0, k[2] + 0.5, 2, 1.2, 1.0, 1.2, 0.0); sl.sendParticles(ParticleTypes.CRIT, k[0] + 0.5, k[1] + 1.0, k[2] + 0.5, 6, 1.0, 1.0, 1.0, 0.2); sl.playSound(null, k[0], k[1], k[2], SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 0.7F); }
            if (age == 45) {
                BlockJournal.unrecorded(() -> setCluster(sl, k, Blocks.AIR));
                sl.sendParticles(ParticleTypes.EXPLOSION, k[0] + 0.5, k[1] + 0.5, k[2] + 0.5, 10, 2, 2, 2, 0.1);
                sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, k[0] + 0.5, k[1] + 0.5, k[2] + 0.5, 30, 1.5, 1.5, 1.5, 0.3);
                sl.playSound(null, k[0], k[1], k[2], WhaleSounds.CORE_DOWN, SoundSource.HOSTILE, 8.0F, 1.0F);
                if (w != null) sl.playSound(null, k[0], k[1], k[2], WhaleSounds.ROAR_INNER, SoundSource.HOSTILE, 8.0F, 0.8F);
            }
        }
        if (age == 70 && w != null) { int[] k = geo(sl) == null ? null : geo(sl).core(); if (k != null) sl.playSound(null, k[0], k[1], k[2], WhaleSounds.ROAR_PAIN, SoundSource.HOSTILE, 8.0F, 0.6F); }       // last roar
        if (age > EXIT_LEN && age < Math.min(EXPEL_AT, expelAt)) {                                  // regurgitation: 20 s of convulsions before the spit (nobody can be hurt, nothing can be hit)
            if (age % 40 == 0) { FinaleGeometry gr = geo(sl); if (gr != null) { int[] k = gr.core(); sl.playSound(null, k[0], k[1], k[2], WhaleSounds.ROAR_INNER, SoundSource.HOSTILE, 6.0F, 0.5F + (age - EXIT_LEN) / 800.0F); for (ServerPlayer p : insideMembers(sl, gr)) { p.setDeltaMovement(p.getDeltaMovement().add(0, 0.35, 0)); p.hurtMarked = true; sl.sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 1, p.getZ(), 20, 3, 2, 3, 0.02); } } }
            if (age == EXIT_LEN + 1) msgAll(sl, "El estómago convulsiona. La Ballena va a escupirte...");
            if (age == EXPEL_AT - 100) msgAll(sl, "¡La pared del estómago está débil! Córtala a golpes (la zona brillante) para escapar.");
        }
        if (age >= EXPEL_AT - 100 && expelAt == Integer.MAX_VALUE) {                  // the weak wall: a glowing spot on the stomach wall that must be hit to get out
            if (wallPos == null && gx != null) {
                int[] k = gx.core(); int y = gx.floorTop() + 3, x = k[0];
                while (gx.inHollow(x, y, k[2]) && x > k[0] - 40) x--;                  // west: 60 degrees from both neighbouring valves
                wallPos = new int[] {x, y, k[2]};
            }
            if (wallPos != null && age % 4 == 0) { double x = wallPos[0] + 0.5, y = wallPos[1] + 0.5, z = wallPos[2] + 0.5;
                for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5 + age * 0.1; sl.sendParticles(ParticleTypes.END_ROD, x + 0.7, y + Math.sin(a) * 2.4, z + Math.cos(a) * 2.4, 1, 0, 0, 0, 0); }
                sl.sendParticles(ParticleTypes.GLOW, x + 0.8, y, z, 3, 0.3, 1.6, 1.6, 0.0); }
            if (age >= EXPEL_AT + WALL_FALLBACK) expelAt = age + 1;                    // never trap anyone
        }
        if (age == expelAt) expelFromMouth(sl, w);                              // thrown out of the mouth towards a valid spot of the arena (never on top of the tree)
        if (expelAt == Integer.MAX_VALUE || age < expelAt + EXPEL_LEN) return;
        if (st.advance(Step.TREE)) {
            age = 0;
            final double tx = axisX() + 0.5, ty = treeBaseY(), tz = axisZ() + 0.5, top = treeTopY();
            final Vec3 wp = w == null ? new Vec3(tx + 60, top + 30, tz) : w.position();
            WhaleScenes.play(members(sl, w), pl -> { var pe = pl.getEyePosition(); return SceneBuilder.treeIntro(tx, ty, tz, top, wp.x, wp.y, wp.z, pe.x, pe.y, pe.z); }, true);
            if (w != null) snd(sl, w, WhaleSounds.ROAR, 10.0F, 0.8F);
            msgAll(sl, "Sostén la Cuña de Resonancia y haz clic derecho en las 4 luces de las raíces del Árbol de Flugel."); }
    }

    // ------------------------------------------------------------------------------------------ TREE: the wedge goes into 4 roots (option B)
    /** The 4 resonance points: on the outer face of the trunk base at 45/135/225/315 degrees from the axis (real wood, so the signal sits on the tree). */
    static BlockPos[] rootPoints(ServerLevel sl) {
        if (rootPts != null) return rootPts;
        BlockPos[] r = new BlockPos[FinaleState.ROOTS]; int y0 = (int) Math.floor(treeBaseY()) + 1;
        for (int i = 0; i < r.length; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2, dx = Math.cos(a), dz = Math.sin(a); BlockPos best = null; int miss = 0;
            for (double d = 0; d <= 40 && miss < 8; d += 0.5) {
                boolean hit = false;
                for (int dy = 0; dy <= 3 && !hit; dy++) { BlockPos q = BlockPos.containing(axisX() + 0.5 + dx * d, y0 + dy, axisZ() + 0.5 + dz * d); if (isBaseTrunk(sl, q)) { best = q; hit = true; } }
                miss = hit ? 0 : (best == null ? 0 : miss + 1);
            }
            r[i] = best != null ? best : BlockPos.containing(axisX() + 0.5 + dx * 7, y0, axisZ() + 0.5 + dz * 7);
        }
        return rootPts = r;
    }
    /** Index of the pending root whose point is within 3.2 blocks of {@code pos}, or -1. */
    static int rootAt(ServerLevel sl, BlockPos pos) {
        BlockPos[] r = rootPoints(sl); int best = -1; double bd = 3.2 * 3.2;
        for (int i = 0; i < r.length; i++) { if (st.rootDone(i)) continue; double d = r[i].distSqr(pos); if (d <= bd) { bd = d; best = i; } }
        return best;
    }

    private static void tickTree(ServerLevel sl, LeviathanEntity w) {
        BlockPos[] rp = rootPoints(sl);
        if (age % 4 == 0) for (int i = 0; i < rp.length; i++) {                       // the signal: pending roots are a tall column of light with a pulsing ring; finished ones glow steadily
            double x = rp[i].getX() + 0.5, y = rp[i].getY() + 0.5, z = rp[i].getZ() + 0.5;
            if (st.rootDone(i)) { sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 0.5, z, 3, 0.6, 0.8, 0.6, 0.05); continue; }
            for (int k = 0; k < 10; k++) sl.sendParticles(ParticleTypes.END_ROD, x, y + 1 + k * 1.6, z, 1, 0.05, 0, 0.05, 0.0);
            double rr = 1.2 + 0.5 * Math.sin(age * 0.15);
            for (int k = 0; k < 8; k++) { double a = k * Math.PI / 4 + age * 0.08; sl.sendParticles(ParticleTypes.GLOW, x + Math.cos(a) * rr, y + 0.3, z + Math.sin(a) * rr, 1, 0, 0, 0, 0.0); }
        }
        if (age % 20 == 0) for (ServerPlayer q : nearTree(sl)) if (q.onGround()) q.removeEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING);
        if (age % 20 == 0) { giveWedges(sl); if (age % 200 == 0 && age > 0) msgAll(sl, "Cuña de Resonancia: haz clic derecho en las luces de las raíces (" + st.rootsDone() + "/" + FinaleState.ROOTS + ")."); }
        if (age % 10 == 0) refreshWedgeLook(sl);
        runPlaceFx(sl);
    }

    /** Placement animation of one root: spiral of light into the point, then the energy runs along the ground to the trunk and a ring climbs the tree. 90 ticks. */
    private static void runPlaceFx(ServerLevel sl) {
        BlockPos[] rp = rootPoints(sl); double ax = axisX() + 0.5, az = axisZ() + 0.5, base = treeBaseY();
        for (java.util.Iterator<int[]> it = placeFx.iterator(); it.hasNext(); ) {
            int[] f = it.next(); int t = f[1]++; BlockPos r = rp[f[0]]; double x = r.getX() + 0.5, y = r.getY() + 0.5, z = r.getZ() + 0.5;
            if (t < 40) for (int k = 0; k < 3; k++) { double a = t * 0.5 + k * 2.094, rr = 2.0 * (1 - t / 40.0) + 0.2; sl.sendParticles(ParticleTypes.END_ROD, x + Math.cos(a) * rr, y + t * 0.02, z + Math.sin(a) * rr, 1, 0, 0, 0, 0.0); }
            if (t == 40) { sl.sendParticles(ParticleTypes.EXPLOSION, x, y + 0.5, z, 2, 0.3, 0.3, 0.3, 0.0); sl.playSound(null, x, y, z, WhaleSounds.WEDGE_PLACE, SoundSource.HOSTILE, 6.0F, 1.0F + 0.1F * f[0]); }
            if (t >= 40 && t < 70) { double fr = (t - 40) / 30.0; for (int k = 0; k <= 12; k++) { double u = fr * k / 12.0; sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x + (ax - x) * u, y + 0.3, z + (az - z) * u, 1, 0.1, 0.1, 0.1, 0.02); } }
            if (t == 70) { sl.playSound(null, ax, base + 3, az, WhaleSounds.RESONANCE, SoundSource.HOSTILE, 6.0F, 0.7F + 0.1F * st.rootsDone()); sl.sendParticles(ParticleTypes.END_ROD, ax, base + 3, az, 60, 3, 2, 3, 0.2); }
            if (t >= 70 && t < 110) { double yy = base + 1 + (t - 70) * 0.9; for (int k = 0; k < 16; k++) { double a = k * Math.PI / 8; sl.sendParticles(ParticleTypes.END_ROD, ax + Math.cos(a) * 5.5, yy, az + Math.sin(a) * 5.5, 1, 0, 0.05, 0, 0.0); } }
            if (t >= 110) it.remove();
        }
    }

    /** All four roots are lit: short scene (the tree ignites), then the player keeps control and has to run. */
    private static void beginOverload(ServerLevel sl, LeviathanEntity w) {
        age = 0; purgeWedges(sl);
        final double tx = axisX() + 0.5, ty = treeBaseY(), tz = axisZ() + 0.5; final Vec3 wp = w == null ? new Vec3(tx, treeTopY() + 20, tz) : w.position();
        WhaleScenes.play(nearTree(sl), q -> { var pe = q.getEyePosition(); return SceneBuilder.wedge(tx, ty, tz, pe.x, pe.y, pe.z, wp.x, wp.y, wp.z); }, true);
        if (w != null) snd(sl, w, WhaleSounds.ROAR_PAIN, 8.0F, 0.9F);
        msgAll(sl, "¡Las raíces resuenan! El árbol se sobrecarga. ¡Corre lejos de él!");
        save();
    }

    private static void tickOverload(ServerLevel sl, LeviathanEntity w) {
        runPlaceFx(sl);
        double ax = axisX() + 0.5, az = axisZ() + 0.5, base = treeBaseY(); java.util.Random rnd = new java.util.Random(sl.getGameTime());
        int t = age - IGNITE_SCENE; double u = Math.max(0.0, Math.min(1.0, t / (double) OVERLOAD_LEN));
        int n = 2 + (int) (14 * u);                                                  // the trunk glows more and more and vibrates (sound + light)
        for (int i = 0; i < n; i++) { double a = rnd.nextDouble() * Math.PI * 2, yy = base + 1 + rnd.nextDouble() * (40 + 60 * u); sl.sendParticles(ParticleTypes.END_ROD, ax + Math.cos(a) * 5.0, yy, az + Math.sin(a) * 5.0, 1, 0, 0.1, 0, 0.0); }
        if (age % 20 == 0) sl.playSound(null, ax, base + 4, az, WhaleSounds.RESONANCE, SoundSource.HOSTILE, 5.0F + 8.0F * (float) u, 0.6F + 0.7F * (float) u);
        if (age % Math.max(8, 50 - (int) (42 * u)) == 0) {                          // cracks and falling debris
            double a = rnd.nextDouble() * Math.PI * 2, cy = base + 5 + rnd.nextDouble() * 60;
            sl.playSound(null, ax + Math.cos(a) * 5, cy, az + Math.sin(a) * 5, WhaleSounds.TREE_CRACK, SoundSource.HOSTILE, 8.0F, 0.7F + rnd.nextFloat() * 0.5F);
            for (int k = 0; k < 14; k++) sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, ax + Math.cos(a) * 5.4, cy + k * 0.8 - 5, az + Math.sin(a) * 5.4, 1, 0.05, 0.1, 0.05, 0.02);
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LEAVES.defaultBlockState()), ax + (rnd.nextDouble() - 0.5) * 60, base + 40 + rnd.nextDouble() * 50, az + (rnd.nextDouble() - 0.5) * 60, 40, 5, 3, 5, 0.1);
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), ax + Math.cos(a) * 7, base + 1, az + Math.sin(a) * 7, 25, 1.5, 0.3, 1.5, 0.1);
        }
        if (t < 0) { branchDue = -1; return; }                                       // the ignition scene is playing
        tickBranches(sl, t);
        int left = (OVERLOAD_LEN - t + 19) / 20;
        if (age % 10 == 0) for (ServerPlayer p : sl.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            double d = Math.hypot(p.getX() - ax, p.getZ() - az);
            p.displayClientMessage(Component.literal(d < SAFE_R ? "§c¡CORRE! Explosión en " + left + " s · distancia " + (int) d + "/" + (int) SAFE_R : "§aA salvo (" + (int) d + " bloques) · explosión en " + left + " s"), true);
        }
        if (t < OVERLOAD_LEN) return;
        for (ServerPlayer p : sl.players()) {                                        // detonation: whoever stayed near is caught
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) continue;
            if (Math.hypot(p.getX() - ax, p.getZ() - az) < SAFE_R) p.hurtServer(sl, sl.damageSources().explosion(null, null), 1000.0F);
        }
        if (st.advance(Step.FALL)) {
            age = 0; msgAll(sl, "¡El Árbol de Flugel estalla y cae sobre la Ballena!");
            sl.playSound(null, ax, base + 10, az, WhaleSounds.IMPACT_FINAL, SoundSource.HOSTILE, 16.0F, 0.8F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, ax, base + 6, az, 6, 6, 3, 6, 0.0);
            final double tx = ax, ty = base, tz = az, top = treeTopY(); final Vec3 wp = w == null ? new Vec3(tx, top + 16, tz) : w.position();
            WhaleScenes.play(members(sl, w), pl -> { var pe = pl.getEyePosition(); return SceneBuilder.treeFall(tx, ty, tz, top, wp.x, wp.y, wp.z, pe.x, pe.y, pe.z); }, true);
        }
    }

    // ramas que caen durante la huida: un aviso con QTE cada tanto; fallar resta vida, nunca mata ni quita el control
    private static final int BRANCH_EVERY = 55, BRANCH_WINDOW = 30;
    private static int branchId = 1_000_000, branchDue = -1;
    private static final java.util.Set<java.util.UUID> branchAsked = new java.util.HashSet<>(), branchDodged = new java.util.HashSet<>();

    static void onBranchPress(ServerPlayer p, int id) {
        if (branchDue >= 0 && id == branchId && branchAsked.contains(p.getUUID())) branchDodged.add(p.getUUID());
    }

    private static void tickBranches(ServerLevel sl, int t) {
        if (branchDue < 0 && t % BRANCH_EVERY == 10 && t + BRANCH_WINDOW < OVERLOAD_LEN) {
            branchId++; branchDue = t + BRANCH_WINDOW; branchAsked.clear(); branchDodged.clear();
            int kind = 5 + sl.getRandom().nextInt(4);
            for (ServerPlayer p : sl.players()) {
                if (!p.isAlive() || p.isSpectator() || p.isCreative() || Math.hypot(p.getX() - axisX() - 0.5, p.getZ() - axisZ() - 0.5) >= SAFE_R) continue;
                branchAsked.add(p.getUUID());
                net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new RidePackets.Qte(branchId, kind, 1, BRANCH_WINDOW));
                sl.playSound(null, p.getX(), p.getY() + 6, p.getZ(), WhaleSounds.TREE_CRACK, SoundSource.HOSTILE, 3.0F, 1.3F);
            }
        }
        if (branchDue < 0) return;
        for (ServerPlayer p : sl.players()) if (branchAsked.contains(p.getUUID()) && t % 3 == 0)
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()), p.getX(), p.getY() + 1.5 + (branchDue - t) * 0.15, p.getZ(), 8, 0.5, 0.2, 0.5, 0.02);
        if (t < branchDue) return;
        branchDue = -1;
        for (ServerPlayer p : sl.players()) {
            if (!branchAsked.contains(p.getUUID()) || branchDodged.contains(p.getUUID()) || !p.isAlive() || p.getHealth() <= 5.0F) continue;
            p.hurtServer(sl, sl.damageSources().generic(), 4.0F);
            sl.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 1, p.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static double fallDirX = 1, fallDirZ = 0;
    private static void startFall(ServerLevel sl) {
        { LeviathanEntity wh0 = whale(sl); if (wh0 != null) { double a = wh0.getX() - (axisX() + 0.5), b = wh0.getZ() - (axisZ() + 0.5), l = Math.hypot(a, b); if (l >= 25) { fallDirX = a / l; fallDirZ = b / l; } else { fallDirX = 1; fallDirZ = 0; } } }
        if (RezeroMap.active()) { LeviathanEntity wh = whale(sl); double ddx = wh == null ? 0 : wh.getX() - (axisX() + 0.5), ddz = wh == null ? 0 : wh.getZ() - (axisZ() + 0.5); if (Math.hypot(ddx, ddz) < 25) { ddx = 1; ddz = 0; } MapTreeFall.start(sl.getServer(), ddx, ddz); }      // the visible tree tilts towards the whale (+X when it hovers right above)
        else LifausService.beginFall();
    }

    private static void tickFall(ServerLevel sl, LeviathanEntity w) {
        boolean map = RezeroMap.active();
        LifausData d = LifausService.data();
        if (map && !MapTreeFall.available() && !MapTreeFall.isFalling()) {          // no valid manifest of the tree's blocks: nothing is removed, the whale still ends (error logged by TreeManifest)
            if (age == 20) msgAll(sl, "El árbol no puede caer (falta su manifiesto): la Ballena cae sola.");
            if (age > 100) finish(sl, w);
            return;
        }
        if (age >= FALL_DELAY && age % 20 == 5 && !MapTreeFall.isFalling() && (d == null || !d.isFallen())) startFall(sl);       // starts after the cut/resonance beats; also resumes after a restart
        if (w != null && age % 10 == 0) {
            double frac = map ? MapTreeFall.remainingFraction() : Math.max(0.0, 1.0 - age / 400.0);
            w.setHealth(Math.max(1.0F, (float) (w.getMaxHealth() * FinaleState.HP_FINAL * frac)));
            sl.sendParticles(ParticleTypes.CLOUD, w.getX(), w.getY() + 4, w.getZ(), 6, 8, 3, 8, 0.05);
        }
        if (age == 20 || age == 70 || age == 130) snd(sl, axisX() + 0.5, treeBaseY() + 6, axisZ() + 0.5, WhaleSounds.TREE_CREAK, 8.0F, 0.9F);
        if (age == 90 || age == 160) snd(sl, axisX() + 0.5, treeBaseY() + 20, axisZ() + 0.5, WhaleSounds.TREE_CRACK, 8.0F, 1.0F);
        boolean over = map ? (d != null && d.isFallen() && !MapTreeFall.treeInAir()) : age > 400;
        if (over && !impactDone) { impactDone = true; if (w != null) { snd(sl, w, WhaleSounds.IMPACT_FINAL, 14.0F, 1.0F); sl.sendParticles(ParticleTypes.EXPLOSION, w.getX(), w.getY(), w.getZ(), 12, 6, 3, 6, 0.1); } }
        if (over && age < FALL_MIN) return;                                       // the death waits for the end of the fall scene (the camera has to show the impact first)
        if (!map && over && d != null && !d.isFallen()) LifausService.completeFall();
        if (over) finish(sl, w);
    }


    /** Challenge "La caída de la Ballena Blanca" for every fighter present when the tree falls (once per player: award() ignores an already granted criterion). */
    private static void grantChallenge(ServerLevel sl, LeviathanEntity w) {
        try {
            var holder = sl.getServer().getAdvancements().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("mzcheckpoint", "whale_fall"));
            if (holder == null) { System.out.println("[mzcheckpoint] reto whale_fall no encontrado"); return; }
            java.util.LinkedHashSet<ServerPlayer> who = new java.util.LinkedHashSet<>(members(sl, w));
            for (ServerPlayer p : sl.players()) if (st.members().contains(p.getUUID())) who.add(p);
            for (ServerPlayer p : who) p.getAdvancements().award(holder, "whale_fall");
        } catch (RuntimeException e) { System.out.println("[mzcheckpoint] no se pudo dar el reto: " + e); }
    }

    private static void finish(ServerLevel sl, LeviathanEntity w) {
        if (!st.advance(Step.DONE)) return;
        impactDone = false;
        if (w != null && !w.isRemoved()) w.finaleKill(sl);                        // the combat entity dies as before; the permanent corpse is the BLOCK replica (map.FinaleReplica), built when the tree's collapse ends
        grantChallenge(sl, w);
        purgeWedges(sl);
        LifausService.endEncounter();
        WhaleAftermath.run(sl.getServer());                                       // rain + special mist off, once, persistent
        msgAll(sl, "El Gran Árbol cayó sobre la Ballena Blanca. Solo queda el tocón.");
        System.out.println("[mzcheckpoint] final de la Ballena: DONE");
        save();
    }

    // ------------------------------------------------------------------------------------------ player interaction
    /** Exit: the stomach wall must be cut open. wallHits counts the cuts, expelAt = age at which the players are spat out (MAX until the wall is cut). */
    static final int WALL_HITS = 14, WALL_FALLBACK = 1500;
    private static int wallHits = 0, expelAt = Integer.MAX_VALUE; private static int[] wallPos = null;

    private static void wallHit(ServerLevel sl, ServerPlayer p, BlockPos pos) {
        if (wallPos == null || expelAt != Integer.MAX_VALUE || age < EXPEL_AT - 100) return;
        if (pos.distSqr(new BlockPos(wallPos[0], wallPos[1], wallPos[2])) > 16) return;
        long now = sl.getGameTime(); Long last = hitCd.get(p.getUUID()); if (last != null && now - last < 5) return; hitCd.put(p.getUUID(), now);
        wallHits++;
        double x = wallPos[0] + 0.5, y = wallPos[1] + 0.5, z = wallPos[2] + 0.5;
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 3, 1.5, 1.5, 1.5, 0.0); hitFx(sl, x, y, z, false);
        sl.playSound(null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 0.8F);
        if (wallHits >= WALL_HITS) {
            expelAt = age + 30; msgAll(sl, "¡La pared se abre! ¡Salta!");
            sl.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 8, 2, 2, 2, 0.1); sl.playSound(null, x, y, z, WhaleSounds.VALVE_BREAK, SoundSource.HOSTILE, 8.0F, 0.8F);
        } else p.displayClientMessage(Component.literal("Cortando la pared del estómago " + wallHits + "/" + WALL_HITS), true);
    }

    private static InteractionResult onAttackBlock(net.minecraft.world.entity.player.Player pl, net.minecraft.world.level.Level lv, BlockPos pos) {
        if (st == null || locked || !(pl instanceof ServerPlayer p) || !(lv instanceof ServerLevel sl)) return InteractionResult.PASS;
        FinaleGeometry g = geo(sl);
        if (g == null || !g.contains(pos.getX(), pos.getY(), pos.getZ())) return InteractionResult.PASS;
        if (p.isCreative()) return InteractionResult.PASS;
        if (st.step() == Step.EXIT) wallHit(sl, p, pos);
        if (st.step() == Step.INSIDE) {
            long now = sl.getGameTime(); Long last = hitCd.get(p.getUUID());
            if (last == null || now - last >= 6) {
                hitCd.put(p.getUUID(), now);
                int v = g.valveAt(pos.getX(), pos.getY(), pos.getZ());
                if (v >= 0) valveHit(sl, g, p, v);
                else if (g.inCore(pos.getX(), pos.getY(), pos.getZ())) coreHit(sl, g, p, pos);
            }
        }
        return InteractionResult.FAIL;                                            // inside the whale no block is ever broken: mechanics only
    }

    /** Hit reaction like any mob taking damage: red burst + damage marks + hurt sound (the valve/core are blocks, so the 'turns red' is a red cloud on them). */
    private static void hitFx(ServerLevel sl, double x, double y, double z, boolean big) {
        sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xFF2020, big ? 2.2F : 1.6F), x, y, z, big ? 60 : 36, 1.4, 1.4, 1.4, 0.0);
        sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, x, y + 0.5, z, big ? 14 : 8, 0.8, 0.8, 0.8, 0.2);
        sl.playSound(null, x, y, z, WhaleSounds.HURT, SoundSource.HOSTILE, big ? 3.0F : 2.2F, big ? 0.9F : 1.3F);
    }

    private static void valveHit(ServerLevel sl, FinaleGeometry g, ServerPlayer p, int v) {
        if (!st.valveDead(v) && !StomachCycle.exhausted(age, v, deadMask())) { p.displayClientMessage(Component.literal("La válvula está cerrada: espera a que exhale y quede agotada."), true); sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.6F, 1.6F); return; }
        int r = st.hitValve(v);
        int[] c = g.valve(v);
        if (r == 0) { p.displayClientMessage(Component.literal(st.valveDead(v) ? "Esa válvula ya está rota." : "Nada ocurre."), true); return; }
        hitFx(sl, c[0] + 0.5, c[1] + 1.0, c[2] + 0.5, false);
        sl.sendParticles(ParticleTypes.CRIMSON_SPORE, c[0] + 0.5, c[1] + 0.5, c[2] + 0.5, 10, 1, 1, 1, 0.05);
        sl.playSound(null, c[0], c[1], c[2], SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2.0F, 0.6F);
        if (r == 2) {
            BlockJournal.unrecorded(() -> setPatch(sl, c, WhaleBlocks.VALVE_BROKEN));
            msgAll(sl, "Válvula rota (" + st.valvesDead() + "/3).");
            { LeviathanEntity wv = whale(sl); if (wv != null) wv.setHealth(Math.max(1.0F, wv.getMaxHealth() * FinaleState.healthAfterValves(st.valvesDead()))); }
            sl.playSound(null, c[0], c[1], c[2], WhaleSounds.VALVE_BREAK, SoundSource.HOSTILE, 6.0F, 1.0F);
            sl.sendParticles(ParticleTypes.EXPLOSION, c[0] + 0.5, c[1] + 1.5, c[2] + 0.5, 6, 1.5, 1.5, 1.5, 0.05);
            sl.sendParticles(ParticleTypes.CRIMSON_SPORE, c[0] + 0.5, c[1] + 1.5, c[2] + 0.5, 60, 6, 4, 6, 0.05);          // interior visual reaction
            final double vx = c[0] + 0.5, vy = c[1] + 1.5, vz = c[2] + 0.5;
            if (st.coreExposed()) {
                int[] k = g.core(); BlockJournal.unrecorded(() -> setCluster(sl, k, WhaleBlocks.CORE_OPEN)); msgAll(sl, "¡El núcleo queda expuesto! Golpéalo.");
                sl.playSound(null, k[0], k[1], k[2], WhaleSounds.ROAR_INNER, SoundSource.HOSTILE, 8.0F, 1.0F);
                WhaleScenes.play(insideMembers(sl, g), pl -> { var pe = pl.getEyePosition(); return SceneBuilder.coreExposed(pe.x, pe.y, pe.z, k[0] + 0.5, k[1] + 0.5, k[2] + 0.5); }, true);
            } else {
                WhaleScenes.play(insideMembers(sl, g), pl -> { var pe = pl.getEyePosition(); return SceneBuilder.valve(pe.x, pe.y, pe.z, vx, vy, vz); }, false);       // short, never locks
            }
        }
        save();
    }

    private static void coreHit(ServerLevel sl, FinaleGeometry g, ServerPlayer p, BlockPos pos) {
        if (st.coreExposed() && !StomachCycle.coreOpen(age)) {            // systole: the core is shut and throws the hit back
            p.displayClientMessage(Component.literal("El núcleo está cerrado: espera a que lata."), true);
            Vec3 push = p.position().subtract(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5); push = new Vec3(push.x, 0, push.z); push = push.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : push.normalize();
            p.setDeltaMovement(p.getDeltaMovement().add(push.x * 0.8, 0.3, push.z * 0.8)); p.hurtMarked = true;
            sl.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 1.4F);
            return;
        }
        int r = st.hitCore();
        for (int extra = Math.max(1, Math.min(4, (int) Math.round(p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) / 3.0))) - 1; extra > 0 && r == 1; extra--) r = st.hitCore();    // a stronger weapon counts for more
        if (r == 0) { p.displayClientMessage(Component.literal("El núcleo está protegido: rompe las 3 válvulas."), true); return; }
        LeviathanEntity w = whale(sl);
        if (w != null) w.setHealth(Math.max(1.0F, w.getMaxHealth() * FinaleState.healthAfterCore(st.coreHits())));
        hitFx(sl, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, true);
        sl.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.5, 0.5, 0.5, 0.0);
        sl.playSound(null, pos, WhaleSounds.HURT, SoundSource.HOSTILE, 2.0F, 0.7F);
        save();
    }

    private static InteractionResult onUseBlock(net.minecraft.world.entity.player.Player pl, net.minecraft.world.level.Level lv, net.minecraft.world.InteractionHand hand, BlockPos pos) {
        if (st == null || locked || !(pl instanceof ServerPlayer p) || !(lv instanceof ServerLevel sl)) return InteractionResult.PASS;
        ItemStack held = p.getItemInHand(hand);
        if (st.step() == Step.TREE) {                                                 // option B: the wedge goes into each of the 4 lit roots
            int idx = rootAt(sl, pos);
            if (idx < 0) { if (isBaseTrunk(sl, pos)) { p.displayClientMessage(Component.literal("Ahí no resuena. Busca las columnas de luz en las raíces (" + st.rootsDone() + "/" + FinaleState.ROOTS + ")."), true); return InteractionResult.SUCCESS; } return InteractionResult.PASS; }
            if (!isWedge(held)) { p.displayClientMessage(Component.literal("Sostén la Cuña de Resonancia de Flugel en la mano y vuelve a hacer clic."), true); return InteractionResult.SUCCESS; }
            if (st.placeRoot(idx)) {
                placeFx.add(new int[] {idx, 0});
                BlockPos r = rootPoints(sl)[idx]; sl.playSound(null, r.getX() + 0.5, r.getY() + 0.5, r.getZ() + 0.5, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 3.0F, 0.7F);
                msgAll(sl, st.step() == Step.OVERLOAD ? "¡Cuarta raíz! La resonancia recorre todo el árbol..." : "La Cuña resuena en la raíz " + st.rootsDone() + "/" + FinaleState.ROOTS + ". Faltan " + (FinaleState.ROOTS - st.rootsDone()) + ".");
                if (st.step() == Step.OVERLOAD) beginOverload(sl, whale(sl)); else save();
            }
            return InteractionResult.SUCCESS;
        }
        FinaleGeometry g = geo(sl);
        if (g != null && g.contains(pos.getX(), pos.getY(), pos.getZ()) && held.getItem() instanceof BlockItem && !(p.isCreative())) return InteractionResult.FAIL;
        return InteractionResult.PASS;
    }

    private static boolean protectedBlock(net.minecraft.world.level.Level lv, BlockPos pos, net.minecraft.world.entity.player.Player p) {
        if (st == null || !(lv instanceof ServerLevel sl) || st.step() == Step.NONE || st.step() == Step.DONE) return false;
        FinaleGeometry g = geo(sl);
        return g != null && st.built() && g.contains(pos.getX(), pos.getY(), pos.getZ()) && !(p.isCreative());
    }

    private static void onJoin(ServerPlayer p) {
        if (st == null) return;
        Step s = st.step();
        if (s == Step.DONE) WhaleAftermath.onJoin(p);
        if (s.ordinal() >= Step.OVERLOAD.ordinal() || s == Step.EXIT) { if (s.ordinal() >= Step.OVERLOAD.ordinal()) purge(p); }
        fixturesOk = false;
    }

    // ------------------------------------------------------------------------------------------ guard: members, rescue, wedges
    private static void guard(ServerLevel sl) {
        FinaleGeometry g = geo(sl);
        Step s = st.step();
        LeviathanEntity w = whale(sl);
        for (ServerPlayer p : sl.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            boolean in = g != null && g.contains(p.getX(), p.getY(), p.getZ());
            if (in && s != Step.INSIDE && s != Step.ENTRY && !(s == Step.EXIT && age <= expelAt)) { expel(sl, p); continue; }     // EXIT: they stay inside until the expulsion scene (this guard used to throw them out within a second, onto the tree)               // checkpoint rewinds or stale positions can never trap anybody
            if (s == Step.INSIDE && g != null && !in && isMember(p, w)) { int[] e = g.entry(); tp(p, sl, e[0] + 0.5, e[1], e[2] + 0.5); }
            if (s.ordinal() >= Step.OVERLOAD.ordinal()) purge(p);
        }
    }

    private static boolean isMember(ServerPlayer p, LeviathanEntity w) {
        return st.members().contains(p.getUUID()) || LifausService.isParticipant(p.getUUID()) || (w != null && p.distanceToSqr(w) < 120.0 * 120.0);
    }
    private static List<ServerPlayer> members(ServerLevel sl, LeviathanEntity w) {
        List<ServerPlayer> r = new ArrayList<>();
        for (ServerPlayer p : sl.players()) if (p.isAlive() && !p.isSpectator() && isMember(p, w)) r.add(p);
        return r;
    }
    private static void addMembers(LeviathanEntity w) { if (w.level() instanceof ServerLevel sl) for (ServerPlayer p : members(sl, w)) st.addMember(p.getUUID()); }
    private static List<ServerPlayer> insideMembers(ServerLevel sl, FinaleGeometry g) { List<ServerPlayer> r = new ArrayList<>(); for (ServerPlayer p : sl.players()) if (p.isAlive() && !p.isSpectator() && g.contains(p.getX(), p.getY(), p.getZ())) r.add(p); return r; }
    private static List<ServerPlayer> nearTree(ServerLevel sl) { List<ServerPlayer> r = new ArrayList<>(); for (ServerPlayer p : sl.players()) if (p.isAlive() && !p.isSpectator() && Math.hypot(p.getX() - axisX(), p.getZ() - axisZ()) < 60) r.add(p); return r; }

    // wedge = own item (WhaleBlocks.WEDGE) + custom data (older saves still hold amethyst shards with the data: isWedge accepts both); one copy per member at most, all purged on placement
    static ItemStack wedge() {
        ItemStack s = new ItemStack(WhaleBlocks.WEDGE);
        s.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("mzcheckpoint", "whale_wedge"));     // own relic texture (assets/mzcheckpoint/items/whale_wedge.json)
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        CompoundTag t = new CompoundTag(); t.putBoolean("mz_wedge", true);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }
    static boolean isWedge(ItemStack s) { if (s == null || s.isEmpty()) return false; if (s.is(WhaleBlocks.WEDGE)) return true; CustomData cd = s.get(DataComponents.CUSTOM_DATA); return cd != null && cd.copyTag().getBooleanOr("mz_wedge", false); }
    private static boolean has(ServerPlayer p) { for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (isWedge(p.getInventory().getItem(i))) return true; return false; }
    /** The wedge "wakes up" (lit runes, glint) when its holder is within 10 blocks of a root that still needs it, and goes back to normal otherwise. */
    private static void refreshWedgeLook(ServerLevel sl) {
        BlockPos[] rp = rootPoints(sl);
        for (ServerPlayer p : sl.players()) {
            boolean near = false; for (int i = 0; i < rp.length && !near; i++) near = !st.rootDone(i) && p.distanceToSqr(rp[i].getX() + 0.5, rp[i].getY() + 0.5, rp[i].getZ() + 0.5) < 100.0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack it = p.getInventory().getItem(i); if (!isWedge(it)) continue;
                it.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("mzcheckpoint", near ? "whale_wedge_active" : "whale_wedge"));
                it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, near);
            }
        }
    }
    private static void giveWedges(ServerLevel sl) {
        if (!st.wedgeUsable()) return;
        for (ServerPlayer p : members(sl, whale(sl))) if (!has(p)) { ItemStack w = wedge(); if (!p.getInventory().add(w)) p.drop(w, false); p.displayClientMessage(Component.literal("Recibiste la Cuña de Resonancia de Flugel."), true); }
    }
    private static void purge(ServerPlayer p) { for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (isWedge(p.getInventory().getItem(i))) p.getInventory().setItem(i, ItemStack.EMPTY); }
    private static void purgeWedges(ServerLevel sl) {
        for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) purge(p);
        for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, new AABB(axisX() - 80, 0, axisZ() - 80, axisX() + 80, 320, axisZ() + 80))) if (isWedge(ie.getItem())) ie.discard();
    }
    private static boolean nearBase(BlockPos pos) { return Math.hypot(pos.getX() + 0.5 - axisX() - 0.5, pos.getZ() + 0.5 - axisZ() - 0.5) <= 8 && pos.getY() >= MapTree.BASE_Y - 2 && pos.getY() <= MapTree.BASE_Y + 14; }
    private static int MapTreeBase() { return MapTree.BASE_Y; }

    // ------------------------------------------------------------------------------------------ interior build
    private static Set<Block> palette;
    /** Blocks the interior is made of: the own blocks plus the vanilla ones older versions used (so an interior built before this change is still dismantled). Built lazily: the own blocks exist only after mod init. */
    private static Set<Block> palette() {
        if (palette == null) palette = Set.of(WhaleBlocks.FLESH, WhaleBlocks.FLESH_LIT, WhaleBlocks.FLOOR, WhaleBlocks.BONE, WhaleBlocks.VALVE, WhaleBlocks.VALVE_OPEN, WhaleBlocks.VALVE_BROKEN, WhaleBlocks.CORE, WhaleBlocks.CORE_OPEN, WhaleBlocks.ACID,
            Blocks.NETHER_WART_BLOCK, Blocks.PINK_TERRACOTTA, Blocks.BONE_BLOCK, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.HAY_BLOCK, Blocks.STRIPPED_OAK_LOG, Blocks.SHROOMLIGHT, Blocks.CRYING_OBSIDIAN, Blocks.REDSTONE_BLOCK, Blocks.OBSIDIAN);
        return palette;
    }

    static FinaleGeometry geo(ServerLevel sl) {
        if (RezeroMap.active()) return new FinaleGeometry(270 + MapTree.SHIFT_X, 250 + MapTree.SHIFT_Y, -1230 + MapTree.SHIFT_Z);
        BlockPos c = LifausService.centre();
        return c == null ? null : new FinaleGeometry(c.getX() + 150, Math.min(c.getY() + 140, 280), c.getZ());
    }
    static int axisX() { if (RezeroMap.active()) return MapTree.AXIS_X; BlockPos c = LifausService.centre(); return c == null ? 0 : c.getX(); }
    static int axisZ() { if (RezeroMap.active()) return MapTree.AXIS_Z; BlockPos c = LifausService.centre(); return c == null ? 0 : c.getZ(); }
    static double treeTopY() { if (RezeroMap.active()) return MapTree.CROWN_TOP_Y; BlockPos c = LifausService.centre(); return c == null ? 100 : c.getY() + 120; }

    /** One x-slice per call: only hollow -> air, shell/floor -> flesh; any foreign block in the way stops the build (nothing outside the chamber is ever replaced). */
    private static void build(ServerLevel sl, FinaleGeometry g) {
        int x = g.minX() + buildSlice;
        if (x > g.maxX()) { fixtures(sl, g); st.markBuilt(); save(); System.out.println("[mzcheckpoint] interior de la Ballena construido"); return; }
        sl.getChunk(x >> 4, g.minZ() >> 4);
        List<BlockPos> hollow = new ArrayList<>(), flesh = new ArrayList<>();
        for (int y = g.minY(); y <= g.maxY(); y++) for (int z = g.minZ(); z <= g.maxZ(); z++) {
            if (!g.inOuter(x, y, z)) continue;
            BlockPos p = new BlockPos(x, y, z);
            Block b = sl.getBlockState(p).getBlock();
            boolean mine = sl.getBlockState(p).isAir() || palette().contains(b) || RezeroMap.isStatueBlock(b);
            if (!mine) { siteBlocked = true; System.out.println("[mzcheckpoint] interior bloqueado por " + b + " en " + p + ": se omite"); return; }
            (g.inHollow(x, y, z) ? hollow : flesh).add(p);
        }
        BlockJournal.unrecorded(() -> {
            for (BlockPos p : hollow) if (!sl.getBlockState(p).isAir()) sl.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (BlockPos p : flesh) {
                boolean light = ((p.getX() * 73856093) ^ (p.getY() * 19349663) ^ (p.getZ() * 83492791)) % 9 == 0;
                Block b = (p.getY() <= g.floorTop() && g.inOuter(p.getX(), p.getY() + 3, p.getZ()) && Math.abs(p.getY() - g.floorTop()) < 2) ? WhaleBlocks.FLOOR : light ? WhaleBlocks.FLESH_LIT : WhaleBlocks.FLESH;
                sl.setBlock(p, b.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
        buildSlice++;
    }

    /** Pedestal, ribs, valves and core in their current state (idempotent: used after the build, after a restart and on join). */
    private static final Block[] STONE_KINDS = {Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.HAY_BLOCK, Blocks.STRIPPED_OAK_LOG};
    private static void fixtures(ServerLevel sl, FinaleGeometry g) {
        BlockJournal.unrecorded(() -> {
            int[] k = g.core();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) sl.setBlock(new BlockPos(k[0] + dx, g.floorTop() + 1, k[2] + dz), WhaleBlocks.BONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            setCluster(sl, k, st.coreDead() || st.step().ordinal() >= Step.EXIT.ordinal() ? Blocks.AIR : st.coreExposed() ? WhaleBlocks.CORE_OPEN : WhaleBlocks.CORE);
            for (int i = 0; i < FinaleState.VALVES; i++) setPatch(sl, g.valve(i), st.valveDead(i) ? WhaleBlocks.VALVE_BROKEN : WhaleBlocks.VALVE);
            for (int i = 0; i < FinaleState.VALVES; i++) for (int[] c : g.ledge(i)) { BlockPos bp = new BlockPos(c[0], c[1], c[2]); if (sl.getBlockState(bp).isAir()) sl.setBlock(bp, WhaleBlocks.BONE.defaultBlockState(), Block.UPDATE_CLIENTS); }      // dry ledges against the acid
            for (int[] c : g.stones()) { BlockPos bp = new BlockPos(c[0], c[1] - 1 + stoneLift, c[2]); if (sl.getBlockState(bp).isAir()) sl.setBlock(bp, STONE_KINDS[g.stoneKind(c[0], c[2])].defaultBlockState(), Block.UPDATE_CLIENTS); }      // rustic rafts: things the whale swallowed
            for (int rz = -16; rz <= 16; rz += 8) for (int a = 0; a <= 180; a += 4) {                      // bone ribs along the ceiling
                double sc = Math.sqrt(Math.max(0, 1.0 - Math.pow(rz / (double) (FinaleGeometry.C - 1), 2)));
                int x = (int) Math.round(g.cx + Math.cos(Math.toRadians(a)) * (FinaleGeometry.A - 2.5) * sc), y = (int) Math.round(g.cy + Math.sin(Math.toRadians(a)) * (FinaleGeometry.B - 2.5) * sc);
                BlockPos p = new BlockPos(x, y, g.cz + rz);
                if (y > g.floorTop() + 5 && sl.getBlockState(p).isAir()) sl.setBlock(p, WhaleBlocks.BONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
    }
    private static void setCluster(ServerLevel sl, int[] k, Block b) { for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) sl.setBlock(new BlockPos(k[0] + dx, k[1] + dy, k[2] + dz), b.defaultBlockState(), Block.UPDATE_CLIENTS); }
    private static void setPatch(ServerLevel sl, int[] c, Block b) { setCluster(sl, c, b); }

    /** Removes ONLY chamber-palette blocks inside the chamber ellipsoid, one slice per call; sets built=false when finished. */
    private static void dismantle(ServerLevel sl) {
        FinaleGeometry g = geo(sl);
        if (g == null) { dismantled = true; return; }
        if (!st.built()) { dismantled = true; return; }
        int x = g.minX() + dismantleSlice;
        if (x > g.maxX()) { AcidSurface.clear(sl); HpBars.clear(sl); killRay(); force(sl, false); st.clearBuilt(); dismantled = true; save(); return; }
        force(sl, true);
        sl.getChunk(x >> 4, g.minZ() >> 4);
        BlockJournal.unrecorded(() -> {
            for (int y = g.minY(); y <= g.maxY(); y++) for (int z = g.minZ(); z <= g.maxZ(); z++) {
                if (!g.inOuter(x, y, z)) continue;
                BlockPos p = new BlockPos(x, y, z);
                if (palette().contains(sl.getBlockState(p).getBlock())) sl.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
        dismantleSlice++;
    }

    private static void force(ServerLevel sl, boolean on) {
        FinaleGeometry g = geo(sl);
        if (g == null || forcedChunks == on) return;
        for (int cx = g.minX() >> 4; cx <= g.maxX() >> 4; cx++) for (int cz = g.minZ() >> 4; cz <= g.maxZ() >> 4; cz++) sl.setChunkForced(cx, cz, on);
        forcedChunks = on;
    }

    // ------------------------------------------------------------------------------------------ helpers
    static LeviathanEntity whale(ServerLevel sl) {
        for (LeviathanEntity e : sl.getEntities(LeviathanEntities.LEVIATHAN, x -> !x.isClone() && !x.isCine() && !x.isRemoved())) return e;
        return null;
    }
    private static ServerPlayer nearest(ServerLevel sl, LeviathanEntity w) {
        ServerPlayer best = null; double bd = Double.MAX_VALUE;
        for (ServerPlayer p : sl.players()) { if (!p.isAlive() || p.isSpectator()) continue; double d = p.distanceToSqr(w); if (d < bd) { bd = d; best = p; } }
        return best;
    }
    /** Right eye in world coordinates: the head slice at ~70% of the head length, on its right side (derived from the hitbox slices, no model change). */
    static Vec3 eyeWorld(LeviathanEntity w) {
        LeviathanHitboxes.Slice eye = eyeSlice();
        LeviathanHitboxes.Box b = LeviathanHitboxes.world(new LeviathanHitboxes.Slice(eye.zone(), eye.cx() + eye.hx() * 0.9, eye.cy(), eye.cz(), 0, 0, 0), w.getYRot(), w.getXRot(), w.bank);
        return new Vec3(w.getX() + b.minX(), w.getY() + b.minY(), w.getZ() + b.minZ());
    }
    static LeviathanHitboxes.Slice eyeSlice() {
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (LeviathanHitboxes.Slice s : LeviathanHitboxes.slices()) if (s.zone() == LeviathanHitboxes.HEAD) { min = Math.min(min, s.cz()); max = Math.max(max, s.cz()); }
        double want = max - 0.3 * (max - min);
        LeviathanHitboxes.Slice best = null;
        for (LeviathanHitboxes.Slice s : LeviathanHitboxes.slices()) if (s.zone() == LeviathanHitboxes.HEAD && (best == null || Math.abs(s.cz() - want) < Math.abs(best.cz() - want))) best = s;
        return best;
    }
    private static void bleed(ServerLevel sl, LeviathanEntity w) {
        if (st.step().ordinal() < Step.WOUNDED.ordinal() || st.step() == Step.DONE) return;
        Vec3 e = eyeWorld(w);
        sl.sendParticles(ParticleTypes.LAVA, e.x, e.y, e.z, 3, 0.8, 0.8, 0.8, 0.0);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, e.x, e.y, e.z, 3, 1.2, 1.2, 1.2, 0.02);
    }
    private static void hint(ServerLevel sl, LeviathanEntity w) { for (ServerPlayer p : members(sl, w)) p.displayClientMessage(Component.literal("Apunta a la cabeza: proyectil a distancia, o salta y golpea."), true); }
    private static void snd(ServerLevel sl, LeviathanEntity w, net.minecraft.sounds.SoundEvent e, float vol, float pitch) { if (w != null) WhaleScenes.at(sl, w.getX(), w.getY(), w.getZ(), e, vol, pitch); }
    private static void snd(ServerLevel sl, double x, double y, double z, net.minecraft.sounds.SoundEvent e, float vol, float pitch) { WhaleScenes.at(sl, x, y, z, e, vol, pitch); }
    static int treeBaseY() { return RezeroMap.active() ? MapTree.BASE_Y : (LifausService.centre() == null ? 64 : LifausService.centre().getY()); }
    private static void msgAll(ServerLevel sl, String s) { for (ServerPlayer p : members(sl, whale(sl))) p.displayClientMessage(Component.literal(s), true); }
    private static void tp(ServerPlayer p, ServerLevel sl, double x, double y, double z) { p.teleportTo(sl, x, y, z, Set.of(), p.getYRot(), p.getXRot(), true); p.fallDistance = 0; }
    /** Solid ground with two free blocks above, searched downwards from just above the stump level (ignores branches and leaves far overhead: they are above the search start). Index spreads players around the tree. */
    static Vec3 landing(ServerLevel sl, int index) {
        double base = treeBaseY();
        for (int tries = 0; tries < 24; tries++) {
            double a = Math.PI * 2 * ((index * 5 + tries) % 24) / 24.0, r = 52 + (tries / 8) * 8;
            int x = (int) Math.floor(axisX() + 0.5 + Math.cos(a) * r), z = (int) Math.floor(axisZ() + 0.5 + Math.sin(a) * r);
            if (!sl.hasChunkAt(new BlockPos(x, (int) base, z))) continue;
            for (int y = (int) base + 18; y >= (int) base - 12; y--) {
                BlockPos g = new BlockPos(x, y, z);
                var gs = sl.getBlockState(g);
                if (gs.isAir() || !gs.isSolid() || gs.is(Blocks.OAK_WOOD) || gs.is(net.minecraft.tags.BlockTags.LEAVES)) continue;
                if (sl.getBlockState(g.above()).isAir() && sl.getBlockState(g.above(2)).isAir()) return new Vec3(x + 0.5, y + 1.0, z + 0.5);
                break;
            }
        }
        return new Vec3(axisX() + 0.5 + 56, base + 1.0, axisZ() + 0.5);
    }

    private static void expel(ServerLevel sl, ServerPlayer p) { Vec3 l = landing(sl, Math.abs(p.getUUID().hashCode()) % 24); tp(p, sl, l.x, l.y, l.z); }

    private static void expelFromMouth(ServerLevel sl, LeviathanEntity w) {
        List<ServerPlayer> ps = members(sl, w);
        if (w == null) { for (ServerPlayer p : ps) expel(sl, p); return; }
        final Vec3 m = eyeWorld(w).add(0, -6, 0);
        int i = 0;
        for (ServerPlayer p : ps) {
            Vec3 l = landing(sl, i++);
            tp(p, sl, m.x, m.y, m.z);
            Vec3 dv = new Vec3(l.x - m.x, 0, l.z - m.z); double len = Math.max(1.0, dv.length());
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 600, 0, false, false, true));     // thrown out, lands safely
            p.setDeltaMovement(dv.x / len * 0.5, -0.25, dv.z / len * 0.5); p.hurtMarked = true;
            final Vec3 lf = l;
            WhaleScenes.play(List.of(p), pl -> SceneBuilder.expulsion(w.getYRot(), w.getX(), w.getY(), w.getZ(), m.x, m.y, m.z, lf.x, lf.y, lf.z), true);
        }
        snd(sl, w, WhaleSounds.ROAR, 12.0F, 0.9F);
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, m.x, m.y + 4, m.z, 12, 3, 4, 3, 0.0);
        sl.sendParticles(ParticleTypes.END_ROD, m.x, m.y + 4, m.z, 60, 2, 5, 2, 0.15);
        sl.sendParticles(ParticleTypes.CLOUD, m.x, m.y, m.z, 40, 3, 3, 3, 0.3);
    }

    /** Admin tool for safe mode (or to force a known step): rebuilds the state at {@code name} by walking the legal transitions, no mechanics progress, then saves. */
    static String recover(String name) {
        if (st == null || dir == null) return "Sin servidor.";
        Step target;
        try { target = Step.valueOf(name); } catch (IllegalArgumentException e) { return "Paso invalido. Opciones: " + java.util.Arrays.toString(Step.values()); }
        if (!locked && st.step() != Step.NONE) return "El estado es valido (" + st.step() + "): no hace falta recuperar.";
        if (target == Step.INSIDE) target = Step.ENTRY;                           // the interior may not exist: ENTRY builds it and brings everybody in
        FinaleState n = new FinaleState();
        while (n.step() != target) {                                              // only legal transitions, with the side data a real run would have (strict loader must accept the result)
            Step cur = n.step();
            if (cur == Step.EYE) n.setEye(FinaleState.EYE_ASSISTED);
            if (cur == Step.EXIT) n.grantWedge();
            if (cur == Step.TREE) { n.placeWedge(); continue; }
            n.advance(Step.values()[cur.ordinal() + 1]);
        }
        st = n; locked = false; age = 0; fixturesOk = false; dismantled = false;
        if (srv != null) for (ServerPlayer p : srv.getPlayerList().getPlayers()) n.addMember(p.getUUID());
        n.markDirty(); save();
        System.out.println("[mzcheckpoint] final de la Ballena recuperado a mano en el paso " + target);
        return "Final de la Ballena restaurado en el paso " + target + " (los archivos corruptos siguen guardados como *.corrupt-N).";
    }

    /** Test aid: resolves the current interactive step. */
    static boolean skip() {
        if (st == null || srv == null) return false;
        ServerLevel sl = srv.overworld(); LeviathanEntity w = whale(sl);
        switch (st.step()) {
            case EYE -> { if (w != null) { age = EYE_OPEN; resolveEye(w, FinaleState.EYE_ASSISTED); return true; } return false; }
            case INSIDE -> { for (int i = 0; i < FinaleState.CORE_HITS + FinaleState.VALVES * FinaleState.VALVE_HITS; i++) { for (int v = 0; v < 3; v++) st.hitValve(v); st.hitCore(); } if (w != null) w.setHealth(w.getMaxHealth() * FinaleState.HP_FINAL); return true; }
            case TREE -> { if (st.placeWedge()) { age = IGNITE_SCENE; purgeWedges(sl); return true; } return false; }
            case OVERLOAD -> { age = IGNITE_SCENE + OVERLOAD_LEN; return true; }
            default -> { return false; }
        }
    }

    // ---- read-only accessors for tests / other classes
    public static Step step() { return st == null ? Step.NONE : st.step(); }

    // ------------------------------------------------------------------------------------------ base trunk (spec 10)
    /** A real trunk block of the tree's base: in map worlds a block the manifest says belongs to the tree (a log a player placed never counts); otherwise any log within 8 blocks of the axis. */
    static boolean isBaseTrunk(ServerLevel sl, BlockPos pos) {
        var bs = sl.getBlockState(pos);
        if (RezeroMap.active()) {
            if (!bs.is(Blocks.OAK_WOOD) || !MapTree.inBox(pos.getX(), pos.getY(), pos.getZ()) || pos.getY() > MapTree.BASE_Y + 24) return false;
            var man = com.mzcheckpoint.map.TreeManifest.get();
            return man != null && man.isWood(pos.getX(), pos.getY(), pos.getZ());
        }
        return bs.is(net.minecraft.tags.BlockTags.LOGS) && nearBase(pos);
    }

    // ------------------------------------------------------------------------------------------ admin API (/zerowhale)
    static List<String> infoLines(ServerLevel sl) {
        List<String> r = new ArrayList<>();
        LeviathanEntity w = whale(sl);
        r.add("Fase del final: " + (st == null ? "sin datos" : st.step()) + (locked ? " (MODO SEGURO)" : "") + " | victoria persistente: " + LifausService.encounterOver());
        if (w == null) r.add("Ballena: no existe en esta dimension (derrotada o sin aparecer)");
        else r.add(String.format("Ballena: vida %.0f/%.0f (%.0f%%), etapa %d, estado %s, pos %.0f %.0f %.0f", w.getHealth(), w.getMaxHealth(), 100.0 * w.getHealth() / w.getMaxHealth(), w.stage(), w.combatState(), w.getX(), w.getY(), w.getZ()));
        int clones = sl.getEntities(LeviathanEntities.LEVIATHAN, x -> x.isClone() && !x.isRemoved()).size();
        r.add("Clones: " + clones + (LeviathanClones.original() != null ? " | fase de clones activa, ataques " + (LeviathanClones.attacksEnabled() ? "si" : "no") : ""));
        if (st != null) {
            String ex = st.step() == Step.TREE ? " | raíces " + st.rootsDone() + "/" + FinaleState.ROOTS + " " + java.util.stream.IntStream.range(0, FinaleState.ROOTS).mapToObj(i -> st.rootDone(i) ? "[x]" : "[ ]").collect(java.util.stream.Collectors.joining())
                : st.step() == Step.OVERLOAD ? " | sobrecarga: " + Math.max(0, (OVERLOAD_LEN + IGNITE_SCENE - age) / 20) + " s para la explosión" : "";
            r.add("Cuña: " + (st.wedge() == FinaleState.WEDGE_NONE ? "no entregada" : st.wedge() == FinaleState.WEDGE_GIVEN ? "entregada" : "colocada") + ex + " | ojo=" + st.eyeMethod() + " válvulas=" + st.valvesDead() + "/3 núcleo=" + st.coreHits() + "/" + FinaleState.CORE_HITS);
        }
        r.addAll(treeLines());
        return r;
    }

    static List<String> treeLines() {
        List<String> r = new ArrayList<>();
        LifausData d = LifausService.data();
        String s = d == null ? "sin datos" : d.isFallen() ? "DERRIBADO" : d.state() == LifausData.State.FALLING || MapTreeFall.isFalling() ? "EN PROCESO DE CAIDA" : MapTreeFall.isRestoring() ? "RESTAURANDOSE" : "INTACTO";
        r.add("Arbol de la Bruma: " + s + (MapTreeFall.isFalling() ? String.format(" (%.0f%% restante)", 100 * MapTreeFall.remainingFraction()) : "") + " | manifiesto " + (MapTreeFall.available() ? "ok" : "AUSENTE"));
        return r;
    }

    /** Test aid: plays the tree-fall cinematic and starts the collapse without touching the finale state. */
    static String treeFallTest(ServerLevel sl) {
        if (!RezeroMap.active()) return "Solo en mundos de mapa.";
        if (MapTreeFall.isFalling() || (LifausService.data() != null && LifausService.data().isFallen())) return "El arbol ya cae o ya cayo (/zerowhale reset lo restaura).";
        if (!MapTreeFall.start(sl.getServer())) return "No se pudo iniciar la caida (manifiesto ausente).";
        final double tx = axisX() + 0.5, ty = treeBaseY(), tz = axisZ() + 0.5, top = treeTopY();
        LeviathanEntity w = whale(sl);
        final Vec3 wp = w == null ? new Vec3(tx + 30, top + 16, tz) : w.position();
        List<ServerPlayer> ps = new ArrayList<>(); for (ServerPlayer p : sl.players()) if (p.isAlive() && Math.hypot(p.getX() - tx, p.getZ() - tz) < 300) ps.add(p);
        WhaleScenes.play(ps, pl -> { var pe = pl.getEyePosition(); return SceneBuilder.treeFall(tx, ty, tz, top, wp.x, wp.y, wp.z, pe.x, pe.y, pe.z); }, true);
        return "Caida del arbol iniciada (prueba, sin avanzar el final).";
    }

    /**
     * Full encounter reset: finale state, whale (health/phase/combat), clones, rides, wedges, interior, tree (rebuilt from the manifest into AIR cells only),
     * fog/rain flags and the intro flag (so a dead whale can be summoned again with /zeroleviathan intro). Never touches foreign blocks.
     */
    static String resetEncounter(ServerLevel sl) {
        if (st == null || dir == null) return "Sin servidor.";
        LeviathanClones.clear(); LeviathanRide.clearAll(); WhaleScenes.stop(sl.players());                  // running cameras end too
        if (st.built() || !dismantled) { int guard = 0; dismantled = false; while (st.built() && !dismantled && guard++ < 5000) dismantle(sl); }
        force(sl, false); purgeWedges(sl);
        FinaleState n = new FinaleState();
        st = n; locked = false; age = 0; buildSlice = 0; dismantleSlice = 0; rootPts = null; placeFx.clear(); impactDone = false; siteBlocked = false; dismantled = false; fixturesOk = false; forcedChunks = false; hitCd.clear();
        n.markDirty(); save();
        for (LeviathanEntity e : new ArrayList<>(sl.getEntities(LeviathanEntities.LEVIATHAN, x -> x.isClone() || x.isCine()))) e.discard();      // temporary entities of the encounter only
        LeviathanEntity w = whale(sl);
        if (w != null) { if (w.isCorpse()) w.discard(); else w.resetEncounter(); }
        WhaleAftermath.rearm();
        LeviathanIntro.restoreWeather(sl);
        try { java.nio.file.Files.deleteIfExists(sl.getServer().getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("lifaus").resolve("intro.done")); } catch (Exception ignored) { }
        String tree = "arbol sin cambios";
        if (RezeroMap.active()) {
            LifausData d = LifausService.data();
            if (d != null && (d.isFallen() || d.state() == LifausData.State.FALLING)) { LifausService.resetTree(); }
            tree = MapTreeFall.restore(sl.getServer()) ? "arbol: restaurando capa a capa (solo celdas de aire)" : "arbol: no se pudo restaurar (cayendo o sin manifiesto)";
        }
        LifausService.resetFogNow(null);
        return "Encuentro reiniciado: final=NONE, " + (w == null ? "no hay Ballena (usa /zeroleviathan intro para invocarla de nuevo)" : "Ballena restaurada a la fase 1 con vida completa") + ", clones/raíces/interior/cuñas limpiados, " + tree + ".";
    }
}
