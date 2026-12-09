package com.mzcheckpoint.sanctuary;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.structure.StructureService;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Stage 5 + 6.4 (server side): the Registro de Memorias.
 *
 * The book is opened by using the lectern of the Sanctuary's archive hall ({@link StructureService#lecternPos()}).
 * The server decides everything: it checks that the clicked block is THE lectern (right position, right dimension, still a lectern),
 * that the player is close and alive, and then sends a read-only snapshot of THAT player's own MemoryBook. The client cannot
 * ask for anything else (no request packet exists) and nothing it does can change the book.
 *
 * It only READS the MemoryBook and never touches checkpoints, the cinematic, Recap or the Sanctuary progress, so dying,
 * changing dimension, restarting the game or /zerorealm reset leave the registry exactly as it was.
 *
 * Command /zerosanctuary (no argument) opens it from anywhere: single-player or admins only (debug).
 */
public final class SanctuaryService implements ModInitializer {
    private static final double REACH_SQ = 6.0 * 6.0;
    private static final int COOLDOWN_TICKS = 10;

    /** Last tick each online player opened the book (anti-spam; removed when they leave). */
    private static final Map<UUID, Integer> lastOpen = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(SanctuaryPayload.TYPE, SanctuaryPayload.CODEC);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> lastOpen.remove(handler.getPlayer().getUUID()));

        // Use the lectern -> open the book. Only the server acts; the client falls through to vanilla (an empty lectern does nothing).
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            try {
                if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp) || player.isSpectator()) return InteractionResult.PASS;
                if (!isTheLectern(level, hit.getBlockPos())) return InteractionResult.PASS;
                BlockPos lp = hit.getBlockPos();
                if (sp.distanceToSqr(lp.getX() + 0.5, lp.getY() + 0.5, lp.getZ() + 0.5) > REACH_SQ || !sp.isAlive()) return InteractionResult.SUCCESS;
                if (openFor(sp)) {
                    if (sp.level() instanceof ServerLevel lv) {
                        lv.playSound(null, lp.getX() + 0.5, lp.getY() + 0.5, lp.getZ() + 0.5, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.9F, 0.8F);
                        lv.sendParticles(ParticleTypes.ENCHANT, lp.getX() + 0.5, lp.getY() + 1.2, lp.getZ() + 0.5, 14, 0.25, 0.15, 0.25, 0.6);
                    }
                }
                return InteractionResult.SUCCESS;   // never let vanilla place a book on it
            } catch (Throwable t) {
                System.out.println("[ZeroCheckpoint] Atril: " + t);
                return InteractionResult.PASS;
            }
        });

        // The lectern is the way into the registry: it cannot be mined in survival.
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> player.isCreative() || !isTheLectern(level, pos));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerosanctuary").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                boolean allowed = ctx.getSource().getServer().isSingleplayer() || Commands.hasPermission(Commands.LEVEL_ADMINS).test(ctx.getSource());
                if (!allowed) {
                    ctx.getSource().sendFailure(Component.literal("El Registro de Memorias se consulta en el atril del Santuario."));
                    return 0;
                }
                if (!openFor(p)) {
                    ctx.getSource().sendFailure(Component.literal("No se pudo abrir el Registro de Memorias."));
                    return 0;
                }
                return 1;
            })));
    }

    /** True only for the Sanctuary's lectern: overworld, exact anchor, and the block is still a lectern. */
    private static boolean isTheLectern(Level level, BlockPos pos) {
        BlockPos lp = StructureService.lecternPos();
        if (lp == null || !lp.equals(pos) || !(level instanceof ServerLevel sl)) return false;
        return level.dimension().equals(Level.OVERWORLD) && sl.getBlockState(pos).is(Blocks.LECTERN);
    }

    /**
     * Sends {@code p} a read-only snapshot of their own memories.
     * @return true if the book was sent (or the player is merely still in the cooldown), false if it could not be.
     */
    public static boolean openFor(ServerPlayer p) {
        try {
            MemoryBook b = MemoryService.bookOf(p.getUUID());
            if (b == null || !ServerPlayNetworking.canSend(p, SanctuaryPayload.TYPE)) return false;
            int now = p.level().getServer().getTickCount();
            Integer last = lastOpen.get(p.getUUID());
            if (last != null && now - last < COOLDOWN_TICKS && now >= last) return true;
            lastOpen.put(p.getUUID(), now);
            ServerPlayNetworking.send(p, new SanctuaryPayload(SanctuaryModel.build(b).encode()));
            return true;
        } catch (Throwable t) {
            System.out.println("[ZeroCheckpoint] Santuario: " + t);
            return false;
        }
    }
}
