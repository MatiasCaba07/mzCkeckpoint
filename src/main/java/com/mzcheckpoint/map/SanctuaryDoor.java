package com.mzcheckpoint.map;

import com.mzcheckpoint.garden.GardenPendant;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import com.mzcheckpoint.BlockJournal;

/**
 * Entrance door of the teleport room (east doorway X -476, Z -1147/-1146, Y 81..83). It closes (real blocks, shared) when a survival/adventure player who CARRIES THE PENDANT and has
 * not yet come back from the Garden (TombDoor.isOpenFor) is inside the room, and opens again as soon as nobody like that is inside. Fail-safes: it never closes on somebody standing in
 * the doorway, creative/spectator players are ignored, and it is released after RELEASE_TICKS so a player who cannot use the gate (unworthy) is never trapped; the release lasts until the room is
 * empty of such players. The seal block (chiseled deepslate) is the only block this class ever removes. The state lives in the world blocks, so a restart / death / disconnect re-evaluates it.
 */
public final class SanctuaryDoor implements ModInitializer {
    static final int RELEASE_TICKS = 20 * 90;
    /** East doorway, derived from the room each tick (it moves with the region in a RezeroMap world). */
    static int X = -476, Z0 = -1147, Z1 = -1146, Y0 = 81, Y1 = 83;
    private static long sealedAt = -1;
    private static boolean released;

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] puerta de la sala: " + t); } });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { sealedAt = -1; released = false; });
    }

    private static boolean sealBlock(ServerLevel lv, int y, int z) { return lv.getBlockState(new BlockPos(X, y, z)).is(Blocks.CHISELED_DEEPSLATE); }

    private static final java.util.Set<java.util.UUID> inside = new java.util.HashSet<>(), armed = new java.util.HashSet<>();

    /** Armed = a pendant carrier who ENTERED the room (outside -> inside edge, any previous Garden grant ignored). Somebody who appears inside (back from the Garden) is never armed, so nobody is shut in on return. */
    private static void tick(MinecraftServer s) {
        if (!RezeroMap.active() || !MapFrame.sanctuaryOn() || s.getTickCount() % 5 != 0) return;
        X = MapSanctuary.ROOM_X1 + 1; Z0 = MapSanctuary.TOMB_Z0; Z1 = MapSanctuary.TOMB_Z1; Y0 = MapSanctuary.TOMB_Y0; Y1 = MapSanctuary.TOMB_Y1;
        ServerLevel lv = s.overworld();
        if (!lv.hasChunkAt(new BlockPos(X, Y0, Z0))) return;                        // never load or generate the room just to look at its door
        java.util.Set<java.util.UUID> now = new java.util.HashSet<>();
        for (ServerPlayer p : lv.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;                                  // creative players are treated like everybody else
            if (p.getX() > MapSanctuary.ROOM_X0 && p.getX() < MapSanctuary.ROOM_X1 - 1.0 && p.getZ() > MapSanctuary.ROOM_Z0 && p.getZ() < MapSanctuary.ROOM_Z1 + 1.0
                && p.getY() >= MapSanctuary.FLOOR_Y - 0.5 && p.getY() < MapSanctuary.FLOOR_Y + 10 && GardenPendant.has(p)) now.add(p.getUUID());
        }
        for (java.util.UUID id : now) if (!inside.contains(id)) {
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p != null && p.getX() > MapSanctuary.ROOM_X1 - 6.0) armed.add(id);       // came in through the east door (not teleported to the middle of the room)
        }
        armed.retainAll(now); inside.clear(); inside.addAll(now);
        boolean want = (!armed.isEmpty() || !now.isEmpty()) && com.mzcheckpoint.structure.GardenGateService.activating();   // any pendant carrier inside while the room is activated (activation needs an authorised player inside)   // the door shuts when the lit place is ACTIVATED, not on entering
        if (!want) { released = false; sealedAt = -1; }
        else if (sealedAt >= 0 && s.getTickCount() - sealedAt > RELEASE_TICKS) released = true;
        boolean close = want && !released;
        boolean anySeal = false;
        for (int y = Y0; y <= Y1; y++) for (int z = Z0; z <= Z1; z++) anySeal |= sealBlock(lv, y, z);
        if (close && !anySeal) {
            AABB door = new AABB(X, Y0, Z0, X + 1, Y1 + 1, Z1 + 1);
            if (!lv.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, door.inflate(0.3)).isEmpty()) return;     // never seal somebody in
            BlockJournal.unrecorded(() -> { for (int y = Y0; y <= Y1; y++) for (int z = Z0; z <= Z1; z++) { BlockPos p = new BlockPos(X, y, z); if (lv.getBlockState(p).isAir()) lv.setBlock(p, Blocks.CHISELED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS); } });
            sealedAt = s.getTickCount();
            lv.playSound(null, X + 0.5, Y0 + 1, Z0 + 1.0, SoundEvents.DEEPSLATE_BRICKS_PLACE, SoundSource.BLOCKS, 3.0F, 0.5F);
            for (ServerPlayer p : lv.players()) if (p.getX() > MapSanctuary.ROOM_X0 - 2 && p.getX() < X + 2 && Math.abs(p.getZ() - (Z0 + 0.5)) < 12) p.displayClientMessage(Component.literal("La puerta se cierra a tus espaldas."), true);
        } else if (!close && anySeal) {
            BlockJournal.unrecorded(() -> { for (int y = Y0; y <= Y1; y++) for (int z = Z0; z <= Z1; z++) if (sealBlock(lv, y, z)) lv.setBlock(new BlockPos(X, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); });
            lv.playSound(null, X + 0.5, Y0 + 1, Z0 + 1.0, SoundEvents.DEEPSLATE_BRICKS_BREAK, SoundSource.BLOCKS, 3.0F, 0.6F);
        }
    }
}
