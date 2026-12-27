package com.mzcheckpoint.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Tomb door (west doorway of the pendant room), PER PLAYER. The world keeps the doorway open; players who have not yet come back from the Garden are shown
 * a sealed doorway (block-update packets only they receive, so they collide with it) and, as a server-side backup, are pushed back into the room.
 * {@link #grant} (called when a player leaves the Garden) opens it for that player for good (file mzcheckpoint/tomb_door.txt, untouched by Return by Death).
 * Nobody else is ever locked or unlocked. UNVERIFIED APIs: ServerPlayer#connection, ClientboundBlockUpdatePacket(BlockPos, BlockState), ServerPlayer#teleportTo(ServerLevel,double,double,double,Set,float,float,boolean).
 */
public final class TombDoor implements ModInitializer {
    private static final Set<UUID> granted = ConcurrentHashMap.newKeySet(), shownSealed = ConcurrentHashMap.newKeySet();
    private static Path file;
    /** Horizontal distance from the middle room beyond which a player counts as having left the Sanctuary. */
    static final double LEAVE_RADIUS = 96.0;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(TombDoor::load);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> shownSealed.remove(handler.getPlayer().getUUID()));   // the client forgets ghost blocks on reconnect
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { granted.clear(); shownSealed.clear(); file = null; });
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] puerta de la tumba: " + t); } });
    }

    private static void load(MinecraftServer s) {
        granted.clear();
        file = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("tomb_door.txt");
        try { if (Files.isRegularFile(file)) for (String l : Files.readAllLines(file)) { try { granted.add(UUID.fromString(l.trim())); } catch (IllegalArgumentException ignored) { } } }
        catch (IOException e) { System.out.println("[mzcheckpoint] no se pudo leer tomb_door.txt: " + e); }
    }

    public static boolean isOpenFor(UUID id) { return granted.contains(id); }

    private static void save() {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("tomb_door.tmp");
            Files.write(tmp, new HashSet<>(granted).stream().map(UUID::toString).toList());
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) { System.out.println("[mzcheckpoint] no se pudo guardar tomb_door.txt: " + e); }
    }

    /** The player left the Sanctuary after finishing the course: the cycle starts over (tomb door shut for them, Garden gate usable again). Persisted. */
    private static void revoke(ServerPlayer p) {
        if (file == null || !granted.remove(p.getUUID())) return;
        save();
    }

    /** The player came back from the Garden: the tomb door is open for them until they leave the Sanctuary (see {@link #revoke}). */
    public static void grant(ServerPlayer p) {
        if (!RezeroMap.active() || !MapFrame.sanctuaryOn() || file == null || !granted.add(p.getUUID())) return;
        save();
        show(p, false);
        p.displayClientMessage(Component.literal("La puerta de la tumba se abre."), true);
    }

    /** REAL blocks (visible and solid for everybody, no packet trick): the doorway is CLOSED by default and is opened only while a player who has the right (came back from the Garden, or spectator) is within 4 blocks of it. Ungranted players that reach the open doorway are still pushed back by the check in tick. Only chiseled deepslate is ever removed. */
    private static void realDoor(ServerLevel ow) {
        boolean open = false;
        for (ServerPlayer p : ow.players()) {
            if (!p.isAlive() || !p.level().dimension().equals(Level.OVERWORLD)) continue;
            if ((granted.contains(p.getUUID()) || p.isSpectator()) && Math.abs(p.getX() - MapSanctuary.TOMB_X) < 4.5 && Math.abs(p.getZ() - (MapSanctuary.TOMB_Z0 + 0.5)) < 4.5 && p.getY() > MapSanctuary.FLOOR_Y - 2 && p.getY() < MapSanctuary.FLOOR_Y + 6) { open = true; break; }
        }
        if (!ow.hasChunkAt(new BlockPos(MapSanctuary.TOMB_X, MapSanctuary.TOMB_Y0, MapSanctuary.TOMB_Z0))) return;   // never load or generate the room just for its door
        for (int[] c : MapSanctuary.tombDoorCells()) {
            BlockPos bp = new BlockPos(c[0], c[1], c[2]); BlockState cur = ow.getBlockState(bp);
            if (open) { if (cur.is(Blocks.CHISELED_DEEPSLATE)) com.mzcheckpoint.BlockJournal.unrecorded(() -> ow.setBlock(bp, Blocks.AIR.defaultBlockState(), 3)); }
            else if (cur.isAir() && ow.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(bp).inflate(0.2)).isEmpty())
                com.mzcheckpoint.BlockJournal.unrecorded(() -> ow.setBlock(bp, Blocks.CHISELED_DEEPSLATE.defaultBlockState(), 3));
        }
    }

    private static void show(ServerPlayer p, boolean sealed) {
        BlockState st = sealed ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (int[] c : MapSanctuary.tombDoorCells()) p.connection.send(new ClientboundBlockUpdatePacket(new BlockPos(c[0], c[1], c[2]), st));
        if (sealed) shownSealed.add(p.getUUID()); else shownSealed.remove(p.getUUID());
    }

    private static void tick(MinecraftServer s) {
        if (!RezeroMap.active() || !MapFrame.sanctuaryOn() || s.getTickCount() % 10 != 0) return;
        ServerLevel ow = s.overworld();
        double cx = (MapSanctuary.ROOM_X0 + MapSanctuary.ROOM_X1 + 1) / 2.0, cz = (MapSanctuary.ROOM_Z0 + MapSanctuary.ROOM_Z1 + 1) / 2.0;
        for (ServerPlayer p : s.getPlayerList().getPlayers())                       // leaving the Sanctuary (far away or another dimension) ends the course: re-entering starts it again
            if (granted.contains(p.getUUID()) && (!p.level().dimension().equals(Level.OVERWORLD) || Math.hypot(p.getX() - cx, p.getZ() - cz) > LEAVE_RADIUS)) revoke(p);
        realDoor(ow);
        for (ServerPlayer p : ow.players()) {
            if (!p.level().dimension().equals(Level.OVERWORLD)) continue;
            boolean near = Math.abs(p.getX() - MapSanctuary.TOMB_X) < 48 && Math.abs(p.getZ() - (MapSanctuary.TOMB_Z0 + 0.5)) < 48;
            if (granted.contains(p.getUUID()) && !p.isSpectator() && p.getX() < MapSanctuary.TOMB_X - 1.0 && p.getZ() > MapSanctuary.TOMB_Z0 - 4 && p.getZ() < MapSanctuary.TOMB_Z1 + 5
                && p.getY() >= MapSanctuary.FLOOR_Y - 1 && p.getY() < MapSanctuary.TOMB_Y1 + 4) com.mzcheckpoint.encyclopedia.Encyclopedia.giveBookOnce(p);   // inside the room that opens after the Garden: the Encyclopedia, once
            boolean free = granted.contains(p.getUUID()) || p.isSpectator();            // creative players follow the same rule as everybody (they can still break the seal by hand)
            if (!near || free) { if (shownSealed.contains(p.getUUID()) && (free || near)) show(p, false); continue; }
            show(p, true);                                                       // refreshed: chunk resends would otherwise show the open doorway
            if (p.getX() < MapSanctuary.TOMB_X + 0.6 && p.getX() > MapSanctuary.TOMB_X - 2.0 && p.getZ() > MapSanctuary.TOMB_Z0 - 0.3
                && p.getZ() < MapSanctuary.TOMB_Z1 + 1.3 && p.getY() >= MapSanctuary.FLOOR_Y && p.getY() < MapSanctuary.TOMB_Y1 + 2) {
                p.teleportTo(ow, MapSanctuary.TOMB_X + 2.5, p.getY(), p.getZ(), Set.of(), p.getYRot(), p.getXRot(), true);
                p.displayClientMessage(Component.literal("La puerta de la tumba esta sellada."), true);
            }
        }
    }
}
