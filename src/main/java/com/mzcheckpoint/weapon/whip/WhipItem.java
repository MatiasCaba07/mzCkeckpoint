package com.mzcheckpoint.weapon.whip;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Guiltywhip. Right click hooks (handled here); left click lashes (client sends {@link WhipPackets.Crack}). */
public class WhipItem extends Item {
    public WhipItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) WhipService.grapple(sp);
        return InteractionResult.CONSUME;
    }
}
