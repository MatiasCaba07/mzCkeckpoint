package com.mzcheckpoint.structure;

import java.util.function.Consumer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.garden.GardenPendant;
import com.mzcheckpoint.realm.RealmProgress;
import com.mzcheckpoint.realm.RealmRules;
import com.mzcheckpoint.realm.RealmService;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pendant Chamber (server): the dark room at the north end of the hall (lz -17..-10) that replaced the old Garden Gate niche.
 * Dark and inert for everybody; when a player who is WORTHY (realm) AND carries the crystal pendant stands inside, the whole room lights up in four
 * steps (rune frames, pillar bands and floor inlays: GLOW 0 -> 3, 4 s), stays lit for 10 s, then goes dark again. Once fully lit, every authorised
 * player inside is handed to {@link #onEnter} (the cinematic: the pendant blazes and the player collapses). The light show is shared, the right to enter is individual.
 * Anyone else inside gets a throttled hint. No client code: the look is the blockstate. Blocks: {@link #RUNE}, {@link #GLOWFLOOR} (+ the legacy {@link #BLOCK}, no longer built).
 * UNVERIFIED APIs: PlayerBlockBreakEvents.BEFORE, SoundEvents.BEACON_ACTIVATE/RESPAWN_ANCHOR_CHARGE.
 */
public final class GardenGateService implements ModInitializer {
    /** Legacy gate block (the old niche): still registered so old worlds load, not part of the blueprint any more. */
    public static Block BLOCK;
    public static Block RUNE, GLOWFLOOR;
    /** Entry into the Garden dimension: see {@link com.mzcheckpoint.garden.GardenService#enter}. */
    public static Consumer<ServerPlayer> onEnter = com.mzcheckpoint.garden.GardenService::enter;

    private static final int T1 = 0, T2 = 30, T3 = 80, OPEN_FOR = 200;
    private static int startTick = -1;                     // -1 = idle
    private static int curGlow = 0;
    private static final Map<UUID, Long> hinted = new HashMap<>();

    private static int fadeStart = -1;                     // runes dying after a return (-1 = no)
    /** Just back from the Garden: must leave the chamber before it can answer them again. */
    private static final java.util.Set<UUID> mustStepOut = new java.util.HashSet<>();

    public static void onReturned(ServerPlayer p) {
        mustStepOut.add(p.getUUID());
        if (startTick < 0) { curGlow = -1; fadeStart = (int) p.level().getServer().getTickCount(); }
    }

    private static Block reg(String name, int[] light) {
        ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("mzcheckpoint", name));
        Block b = new GardenGateBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).sound(SoundType.DEEPSLATE_TILES)
            .lightLevel(s -> light[s.getValue(GardenGateBlock.GLOW)]).setId(bk));
        return Registry.register(BuiltInRegistries.BLOCK, bk, b);
    }

    @Override
    public void onInitialize() {
        BLOCK = reg("sanctuary_garden_gate", new int[] {2, 6, 10, 14});
        RUNE = reg("chamber_rune", new int[] {0, 5, 9, 13});
        GLOWFLOOR = reg("chamber_floor", new int[] {0, 3, 6, 9});
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> { mustStepOut.clear(); fadeStart = -1; startTick = -1; curGlow = 0; });
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> !(state.getBlock() instanceof GardenGateBlock) || player.isCreative());
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] sala del colgante: " + t); } });
    }

    private static boolean worthy(ServerPlayer p) {
        RealmProgress rp = RealmService.progressOf(p.getUUID());
        return rp != null && RealmRules.mayCross(rp);
    }

    /** Map / RezeroMap worlds: after coming back from the Garden the gate stays dead until the player leaves the Sanctuary and returns (TombDoor revokes the grant then). */
    private static boolean courseDone(ServerPlayer p) { return com.mzcheckpoint.map.RezeroMap.active() && com.mzcheckpoint.map.TombDoor.isOpenFor(p.getUUID()); }

    private static boolean authorised(ServerPlayer p) { return worthy(p) && GardenPendant.has(p) && !courseDone(p) && !mustStepOut.contains(p.getUUID()); }

    /** True from the moment the lit place is activated until the room goes dark again (the entrance door is shut meanwhile: see SanctuaryDoor). */
    public static boolean activating() { return startTick >= 0; }

    /** Inside the chamber (lz -17..-10, ax <= 5), standing on its floor. c = the back-wall anchor (lz -18). */
    private static boolean inside(ServerPlayer p, BlockPos c) {
        return Math.abs(p.getX() - (c.getX() + 0.5)) <= 5.0 && p.getZ() >= c.getZ() + 1.0 && p.getZ() <= c.getZ() + 8.9
            && p.getY() >= c.getY() - 1.0 && p.getY() <= c.getY() + 4.0;
    }

    private static void setGlow(ServerLevel lv, BlockPos c, int g) {
        if (g == curGlow) return;
        BlockPos lo = c.offset(-6, -1, 0), hi = c.offset(6, 5, 9);
        if (!lv.hasChunkAt(lo) || !lv.hasChunkAt(hi) || !lv.hasChunkAt(new BlockPos(lo.getX(), 0, hi.getZ())) || !lv.hasChunkAt(new BlockPos(hi.getX(), 0, lo.getZ()))) return;   // retry next tick
        BlockJournal.unrecorded(() -> {
            for (BlockPos p : BlockPos.betweenClosed(lo, hi)) {
                BlockState s = lv.getBlockState(p);
                if (s.getBlock() instanceof GardenGateBlock && s.getValue(GardenGateBlock.GLOW) != g) lv.setBlock(p.immutable(), s.setValue(GardenGateBlock.GLOW, g), Block.UPDATE_CLIENTS);
            }
        });
        curGlow = g;
    }

    private static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (now % 5 != 0) return;
        BlockPos c = StructureService.gardenGatePos();
        ServerLevel lv = server.overworld();
        if (c == null || !lv.hasChunkAt(c)) return;
        double x = c.getX() + 0.5, y = c.getY() + 1.5, z = c.getZ() + 5.0;           // middle of the chamber
        for (ServerPlayer p : lv.players()) if (mustStepOut.contains(p.getUUID()) && !inside(p, c)) mustStepOut.remove(p.getUUID());
        if (startTick < 0) {
            if (fadeStart >= 0) {                                                     // one step per second: 3, 2, 1, dark
                int left = 3 - ((int) now - fadeStart) / 20;
                setGlow(lv, c, Math.max(0, left));
                if (left <= 0) fadeStart = -1;
                return;
            }
            BlockPos probe = c.offset(0, -1, 6);                                      // floor spine: a room left lit by a stopped server goes dark again
            if (now % 100 == 0 && lv.getBlockState(probe).getBlock() instanceof GardenGateBlock && lv.getBlockState(probe).getValue(GardenGateBlock.GLOW) != 0) { curGlow = -1; setGlow(lv, c, 0); }
            boolean ok = false;
            for (ServerPlayer p : lv.players()) {
                if (!inside(p, c)) continue;
                if (authorised(p)) ok = true;
                else if (!courseDone(p) && !mustStepOut.contains(p.getUUID()) && now - hinted.getOrDefault(p.getUUID(), -1000L) >= 100) {
                    hinted.put(p.getUUID(), now);
                    if (worthy(p)) p.displayClientMessage(Component.translatable("message.mzcheckpoint.pendant_missing"), true);
                    else { lv.sendParticles(ParticleTypes.ASH, p.getX(), p.getY() + 1.0, p.getZ(), 14, 0.6, 0.8, 0.6, 0.0); p.displayClientMessage(Component.literal("Las marcas no responden. Todavia no eres digno."), true); }
                }
            }
            if (ok) { fadeStart = -1; startTick = (int) now; lv.getPlayers(pl -> authorised(pl) && inside(pl, c)).forEach(pl -> { if (RealmService.progressOf(pl.getUUID()) != null) RealmService.progressOf(pl.getUUID()).openGate(); }); }
            return;
        }
        int t = (int) (now - startTick);
        if (t >= T1 && t < T2) { setGlow(lv, c, 1); if (t < 5) lv.playSound(null, c, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.9F, 0.6F); }
        else if (t >= T2 && t < T3) { setGlow(lv, c, 2); lv.sendParticles(ParticleTypes.ENCHANT, x, y, z, 14, 3.0, 1.2, 3.0, 0.1);
            if (t < T2 + 5) lv.playSound(null, c, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.7F); }
        else if (t >= T3 && t < T3 + OPEN_FOR) {
            setGlow(lv, c, 3);
            if (t < T3 + 5) lv.playSound(null, c, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2F, 0.8F);
            lv.sendParticles(ParticleTypes.END_ROD, x, y, z, 4, 3.0, 1.2, 3.0, 0.01);
            for (ServerPlayer p : lv.players()) if (authorised(p) && inside(p, c)) onEnter.accept(p);
        } else if (t >= T3 + OPEN_FOR) {
            setGlow(lv, c, 0);
            lv.playSound(null, c, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 0.7F);
            startTick = -1;
        }
    }
}
