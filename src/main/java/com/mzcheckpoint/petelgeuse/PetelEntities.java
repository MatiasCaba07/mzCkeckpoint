package com.mzcheckpoint.petelgeuse;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.cave.CaveModel;
import com.mzcheckpoint.cave.CaveSite;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Registro de Petelgeuse y sus manos, aparicion en la camara/arena de la cueva existente y comandos de prueba /zeropetel. */
public final class PetelEntities implements ModInitializer {
    public static EntityType<Petelgeuse> BOSS;
    public static EntityType<HandEntity> HAND;

    private int ticks, missing;

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String id, EntityType.Builder<T> b) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, b.build(key));
    }

    @Override
    public void onInitialize() {
        PetelSounds.init();
        BOSS = register("petelgeuse", EntityType.Builder.of(Petelgeuse::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10));
        HAND = register("invisible_hand", EntityType.Builder.<HandEntity>of(HandEntity::new, MobCategory.MISC).sized(0.8f, 0.8f).clientTrackingRange(10).updateInterval(1));
        FabricDefaultAttributeRegistry.register(BOSS, Petelgeuse.attributes());
        PayloadTypeRegistry.playS2C().register(PetelCinePayload.TYPE, PetelCinePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PetelBarPayload.TYPE, PetelBarPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ChasePackets.Start.TYPE, ChasePackets.Start.CODEC);
        PayloadTypeRegistry.playS2C().register(ChasePackets.Sync.TYPE, ChasePackets.Sync.CODEC);
        PayloadTypeRegistry.playS2C().register(ChasePackets.Qte.TYPE, ChasePackets.Qte.CODEC);
        PayloadTypeRegistry.playC2S().register(ChasePackets.Press.TYPE, ChasePackets.Press.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ChasePackets.Press.TYPE, (press, ctx) -> ctx.server().execute(() -> {
            for (ServerLevel l : ctx.server().getAllLevels()) for (Petelgeuse b : all(l)) b.onChasePress(ctx.player(), press.id(), press.kind());
            com.mzcheckpoint.leviathan.TreeEscape.press(ctx.player(), press.id(), press.kind());
        }));
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> Petelgeuse.forgetIntros());
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (!(e instanceof ServerPlayer p) || Escape.striking) return true;
            // en la huida los participantes pueden quedar lejos del jefe
            for (ServerLevel l : p.level().getServer().getAllLevels()) for (Petelgeuse boss : all(l)) if (boss.escaping(p)) return false;
            for (Petelgeuse boss : p.level().getEntitiesOfClass(Petelgeuse.class, p.getBoundingBox().inflate(64), Petelgeuse::inCinematic))
                if (boss.fighters().contains(p)) return false;
            return true;
        });
        // Return by Death: tras restaurar, ningun combate queda a medias ni manos sueltas
        Rewind.addListener((level, owner, time) -> {
            Petelgeuse.rememberReturn(owner);
            for (Petelgeuse boss : all(level)) if (boss.state() != Petelgeuse.DOWNED) boss.reset();
        });
        CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(Commands.literal("zeropetel")
            .requires(s -> Commands.hasPermission(Commands.LEVEL_ADMINS).test(s))
            .then(Commands.literal("invocar").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                spawn((ServerLevel) p.level(), p.blockPosition().relative(p.getDirection(), 10));
                return 1;
            }))
            .then(Commands.literal("reiniciar").executes(ctx -> {
                for (Petelgeuse b : all(ctx.getSource().getLevel())) b.reset();
                return 1;
            }))
            .then(Commands.literal("huida").executes(ctx -> {
                for (Petelgeuse b : all(ctx.getSource().getLevel())) b.debugEscape();
                return 1;
            }))
            .then(Commands.literal("fase").then(Commands.argument("n", IntegerArgumentType.integer(2, 3)).executes(ctx -> {
                for (Petelgeuse b : all(ctx.getSource().getLevel())) b.debugPhase(IntegerArgumentType.getInteger(ctx, "n"));
                return 1;
            })))));
    }

    private static List<? extends Petelgeuse> all(ServerLevel level) { return level.getEntities(BOSS, b -> true); }

    private static void spawn(ServerLevel level, BlockPos at) {
        Petelgeuse boss = BOSS.create(level, EntitySpawnReason.COMMAND);
        if (boss == null) return;
        boss.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        boss.setCenter(at);
        level.addFreshEntity(boss);
    }

    /** Uno solo en la arena de la cueva: aparece cuando hay alguien cerca y no existe ninguno (tambien tras Return by Death). */
    private void tick(MinecraftServer server) {
        if (++ticks % 40 != 0) return;
        // si el chunk del jefe se descargo en pleno combate, los checkpoints no pueden quedar bloqueados
        boolean fighting = false;
        for (ServerLevel l : server.getAllLevels())
            for (Petelgeuse b : all(l)) fighting |= b.state() != Petelgeuse.DORMANT && b.state() != Petelgeuse.DOWNED;
        if (!fighting) CheckpointLock.unlock("petelgeuse");
        CaveSite.Site site = CaveSite.get(server);
        if (site == null) return;
        for (Petelgeuse b : all(server.overworld())) if (b.state() == Petelgeuse.ESCAPE) return;   // en plena huida no aparece otro
        ServerLevel level = server.overworld();
        int lx = (int) CaveModel.ARENA.x(), lz = (int) CaveModel.ARENA.z();
        BlockPos center = site.at(lx, CaveModel.ARENA.floor() + 1, lz);
        boolean near = false;
        for (ServerPlayer p : level.players()) near |= p.blockPosition().distSqr(center) < 48 * 48;
        if (!near || !level.isPositionEntityTicking(center)) { missing = 0; return; }
        List<Petelgeuse> here = level.getEntitiesOfClass(Petelgeuse.class, new AABB(center).inflate(48));
        for (int i = 1; i < here.size(); i++) here.get(i).discard();
        if (!here.isEmpty()) { missing = 0; return; }
        if (++missing < 3) return;                                           // margen para que carguen las entidades guardadas
        missing = 0;
        spawn(level, center);
    }
}
