package com.mzcheckpoint.leviathan;

import java.util.List;

import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.fabricmc.api.ModInitializer;
import com.mzcheckpoint.lifaus.LifausService;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Stage-1 test commands (admins only, LEVEL_ADMINS): /zeroleviathan spawn | clear | info | mouth <0-100> | mouth auto.
 * These are debugging tools for the model and the basic flight; the real encounter (stage 3) will summon it. Never touches other entities.
 * UNVERIFIED APIs: Commands.hasPermission(Commands.LEVEL_ADMINS).test(src) (same as RealmService), ServerLevel#getEntities(EntityTypeTest, Predicate),
 * CommandSourceStack#getPlayerOrException, Entity#discard, ServerLevel#addFreshEntity.
 */
public final class LeviathanService implements ModInitializer {
    private static boolean admin(CommandSourceStack s) { return Commands.hasPermission(Commands.LEVEL_ADMINS).test(s); }

    private static List<LeviathanEntity> all(ServerLevel level) { List<LeviathanEntity> r = new java.util.ArrayList<>(); r.addAll(level.getEntities(LeviathanEntities.LEVIATHAN, e -> true)); return r; }

    @Override
    public void onInitialize() {
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(IntroCamPayload.TYPE, IntroCamPayload.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(LeviathanBarPayload.TYPE, LeviathanBarPayload.CODEC);
        // End of the fight: zones removed at once, encounter fog off for everybody (also when the whale unloads/vanishes), nothing left running.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(srv -> LeviathanPart.flushDeferred());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(LeviathanIntro::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(LeviathanClones::tick);
        EncounterDirector.PHASE_1_END = LeviathanClones::begin;
        EncounterDirector.PHASE_2_END = WhaleFinale::beginEye;
        EncounterDirector.PHASE_3_END = WhaleFinale::beginInside;
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(RidePackets.State.TYPE, RidePackets.State.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(RidePackets.Qte.TYPE, RidePackets.Qte.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(RidePackets.Press.TYPE, RidePackets.Press.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(RidePackets.Press.TYPE, (pl, ctx) -> ctx.server().execute(() -> { LeviathanRide.onPress(ctx.player(), pl.id()); WhaleFinale.onBranchPress(ctx.player(), pl.id()); }));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(LeviathanRide::tick);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> { if (entity instanceof LeviathanEntity w) endFight(w); });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> { if (entity instanceof LeviathanEntity w) endFight(w); });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zeroleviathan").requires(LeviathanService::admin)
                .then(Commands.literal("spawn").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerLevel level = p.level();
                    Vec3 look = p.getLookAngle();
                    double x = p.getX() + look.x * 40.0, z = p.getZ() + look.z * 40.0, y = p.getY() + 16.0;
                    LeviathanEntity e = new LeviathanEntity(LeviathanEntities.LEVIATHAN, level);
                    e.setPos(x, y, z);
                    e.setYRot(p.getYRot() + 180.0F);
                    e.yBodyRot = e.getYRot(); e.yHeadRot = e.getYRot();
                    if (!level.addFreshEntity(e)) { ctx.getSource().sendFailure(Component.literal("No se pudo crear el Leviatan.")); return 0; }
                    ctx.getSource().sendSuccess(() -> Component.literal("Leviatan creado a 40 bloques, 16 de altura."), true);
                    return 1;
                }))
                .then(Commands.literal("intro")
                    .executes(ctx -> {
                        String r = LeviathanIntro.start(ctx.getSource().getLevel(), all(ctx.getSource().getLevel()), false);
                        if (r != null) { ctx.getSource().sendFailure(Component.literal(r)); return 0; }
                        ctx.getSource().sendSuccess(() -> Component.literal("Aparicion de la Ballena Blanca iniciada (~17 s)."), true);
                        return 1;
                    })
                    .then(Commands.literal("force").executes(ctx -> {
                        String r = LeviathanIntro.start(ctx.getSource().getLevel(), all(ctx.getSource().getLevel()), true);
                        if (r != null) { ctx.getSource().sendFailure(Component.literal(r)); return 0; }
                        ctx.getSource().sendSuccess(() -> Component.literal("Aparicion forzada iniciada."), true);
                        return 1;
                    }))
                    .then(Commands.literal("reset").executes(ctx -> { LeviathanIntro.resetDone(ctx.getSource().getLevel()); ctx.getSource().sendSuccess(() -> Component.literal("Marca de aparicion borrada."), true); return 1; }))
                    .then(Commands.literal("cancel").executes(ctx -> { LeviathanIntro.cancel(); ctx.getSource().sendSuccess(() -> Component.literal("Aparicion cancelada."), true); return 1; })))
                .then(Commands.literal("combat").executes(ctx -> {
                    List<LeviathanEntity> l = all(ctx.getSource().getLevel());
                    for (LeviathanEntity e : l) e.startCombat();
                    ctx.getSource().sendSuccess(() -> Component.literal("Combate (fase 1) iniciado en " + l.size() + " ballena(s)."), true);
                    return l.size();
                }))
                .then(Commands.literal("stage6").executes(ctx -> {
                    List<LeviathanEntity> l = new java.util.ArrayList<>();
                    for (LeviathanEntity e : all(ctx.getSource().getLevel())) if (!e.isClone() && !e.isCine()) l.add(e);
                    if (l.isEmpty()) { ctx.getSource().sendFailure(Component.literal("No hay ballena original.")); return 0; }
                    LeviathanClones.clear(); l.get(0).setStage(6); l.get(0).startCombat();
                    ctx.getSource().sendSuccess(() -> Component.literal("Etapa 6 iniciada (prueba): ataques con oportunidad de subir al lomo."), true);
                    return 1;
                }))
                .then(Commands.literal("stage5").executes(ctx -> {
                    List<LeviathanEntity> l = new java.util.ArrayList<>();
                    for (LeviathanEntity e : all(ctx.getSource().getLevel())) if (!e.isClone()) l.add(e);
                    if (l.isEmpty()) { ctx.getSource().sendFailure(Component.literal("No hay ballena original.")); return 0; }
                    LeviathanEntity e = l.get(0); e.setStage(5); e.startCombat(); LeviathanClones.begin(e);
                    ctx.getSource().sendSuccess(() -> Component.literal("Etapa 5 iniciada (prueba): original arriba y dos clones."), true);
                    return 1;
                }))
                .then(Commands.literal("clear").executes(ctx -> {
                    int n = 0;
                    for (LeviathanEntity e : all(ctx.getSource().getLevel())) { e.discard(); n++; }
                    int total = n;
                    ctx.getSource().sendSuccess(() -> Component.literal("Leviatanes eliminados en esta dimension: " + total), true);
                    return n;
                }))
                .then(Commands.literal("info").executes(ctx -> {
                    List<LeviathanEntity> l = all(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.literal("Leviatanes en esta dimension: " + l.size()), false);
                    for (LeviathanEntity e : l)
                        ctx.getSource().sendSuccess(() -> Component.literal(String.format(" - (%.0f, %.0f, %.0f) velocidad %.2f b/t, boca %.2f", e.getX(), e.getY(), e.getZ(), e.speedBpt, e.mouth())), false);
                    return l.size();
                }))
                .then(Commands.literal("mouth")
                    .then(Commands.literal("auto").executes(ctx -> {
                        for (LeviathanEntity e : all(ctx.getSource().getLevel())) e.releaseMouth();
                        ctx.getSource().sendSuccess(() -> Component.literal("Mandibula en modo automatico."), false);
                        return 1;
                    }))
                    .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                        int pc = IntegerArgumentType.getInteger(ctx, "percent");
                        for (LeviathanEntity e : all(ctx.getSource().getLevel())) e.forceMouth(pc / 100.0F);
                        ctx.getSource().sendSuccess(() -> Component.literal("Mandibula forzada al " + pc + "%."), false);
                        return 1;
                    })))));
    }

    /** Cleanup shared by death and unload. Clones (stage 5) must be added here when they exist. */
    private static void endFight(LeviathanEntity w) {
        if (w.isCine()) return;      // BUG FIX: the temporary stand-ins of the clone entrance are discarded on purpose; treating that as "the fight ended" wiped the real clones, ended the encounter and replayed the entrance in a loop
        w.discardParts();
        w.stopCombat(!w.isAlive());
        if (!w.isClone()) { LeviathanClones.forget(); LeviathanClones.clear(); LeviathanRide.clearAll(); }
        if (!w.isClone()) { LifausService.endEncounter(); if (w.level() instanceof ServerLevel sl) LeviathanIntro.restoreWeather(sl); }
    }
}
