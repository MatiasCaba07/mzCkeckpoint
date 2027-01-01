package com.mzcheckpoint.rpg;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Quita la supervivencia vanilla de la experiencia sin tocar registros ni recetas: no se tala, no se mina y no se
 * construye. No cambia el modo de juego, así los bloques propios del mod (cristales) se siguen pudiendo colocar.
 * El modo creativo no se ve afectado.
 */
public final class RpgSurvival {
    private static final String MOD = "mzcheckpoint";
    /** Lo escribe el cliente al recibir el estado, para que no muestre bloques fantasma. */
    public static volatile boolean clientEnabled;

    private RpgSurvival() {}

    private static boolean applies(Level level, Player p) {
        if (p.isCreative() || p.isSpectator()) return false;
        return level instanceof ServerLevel ? RpgService.enabled() : clientEnabled;
    }

    private static boolean ours(Block b) { return BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals(MOD); }

    static void register() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) ->
            !applies(level, player) || breakable(level, pos, state));

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!applies(level, player)) return InteractionResult.PASS;
            if (!(player.getItemInHand(hand).getItem() instanceof BlockItem item) || ours(item.getBlock())) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            // abrir puertas y cofres con un bloque en la mano sigue funcionando
            if (!player.isShiftKeyDown() && (level.getBlockEntity(pos) != null || state.is(BlockTags.DOORS)
                    || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.BUTTONS) || state.is(BlockTags.FENCE_GATES)))
                return InteractionResult.PASS;
            if (player instanceof ServerPlayer sp) sp.inventoryMenu.broadcastChanges();
            return InteractionResult.FAIL;
        });
    }

    /** Vegetación que se corta de un golpe y bloques propios del mod. */
    private static boolean breakable(Level level, BlockPos pos, BlockState state) {
        return ours(state.getBlock()) || state.getDestroySpeed(level, pos) == 0.0F;
    }
}
