package com.mzcheckpoint.soul;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mzcheckpoint.cult.CultRules;
import com.mzcheckpoint.cult.CultService;
import com.mzcheckpoint.cult.Cultist;
import com.mzcheckpoint.garden.GardenService;
import com.mzcheckpoint.lifaus.LifausTerrain;
import com.mzcheckpoint.mabeast.CurseService;
import com.mzcheckpoint.mabeast.Wolgarm;
import com.mzcheckpoint.memory.CycleRecord;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryKeys;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.petelgeuse.Petelgeuse;
import com.mzcheckpoint.structure.StructureService;
import com.mzcheckpoint.witch.WitchSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The sources of alteration that exist today. Each one reads another system; none of them changes it. */
final class SoulSources {
    private static final double FACTOR_RANGE = 10.0, SENSITIVE_RANGE = 16.0, SCAR_RANGE = 20.0;
    private static final long REACTION_COOLDOWN = 20L * 60, SCAR_COOLDOWN = 20L * 120;

    private final Map<UUID, Long> nextReaction = new HashMap<>();
    private final Map<UUID, Long> nextScar = new HashMap<>();
    private final Map<UUID, Boolean> cursed = new HashMap<>();
    private final Map<UUID, Integer> echoCycle = new HashMap<>();

    void register() {
        SoulService.addSource(this::factor);
        SoulService.addSource(this::curse);
        SoulService.addSource(this::relics);
        SoulService.addSource(this::places);
        SoulService.addSource(this::ownGrave);
        SoulService.addSource(this::scars);
        SoulService.addSource(this::cultStare);
    }

    void clear() { nextReaction.clear(); nextScar.clear(); cursed.clear(); echoCycle.clear(); }

    /** Forget what was being followed for one player (death) or for all of them (the world was rewound). */
    void reset(UUID player) { if (player == null) cursed.clear(); else cursed.remove(player); }

    // ------------------------------------------------------------------ Witch Factor (the Cult's champion)

    private void factor(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (p.isCreative()) return;
        double range = s.has(SoulModel.Mark.FACTOR_TOUCHED) ? SENSITIVE_RANGE : FACTOR_RANGE;   // once touched, it is felt from farther away
        if (level.getEntitiesOfClass(Cultist.class, p.getBoundingBox().inflate(range), c -> c.isAlive() && c.rank() == CultRules.Rank.CHAMPION).isEmpty()
                && level.getEntitiesOfClass(Petelgeuse.class, p.getBoundingBox().inflate(range), boss -> boss.isAlive()).isEmpty()) return;
        // the champion adds a little more than what fades on its own every tick, so it builds up while you stay
        s.add(SoulModel.Alteration.FACTOR_RESIDUE, 10);
        SoulService.observe(p, SoulObservation.FACTOR_NEAR);
        if (s.intensity(SoulModel.Alteration.FACTOR_RESIDUE) < SoulModel.STRONG) return;
        SoulService.mark(p, SoulModel.Mark.FACTOR_TOUCHED);

        long now = level.getServer().getTickCount();
        if (now < nextReaction.getOrDefault(p.getUUID(), 0L)) return;
        nextReaction.put(p.getUUID(), now + REACTION_COOLDOWN);
        if (!exceptional) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            SoulService.observe(p, SoulObservation.FACTOR_SICK);
            return;
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), WitchSounds.HEARTBEAT, SoundSource.AMBIENT, 0.8F, 0.9F);
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b != null) b.addScent(10);
        SoulService.observe(p, SoulObservation.FACTOR_ANSWERED);
    }

    // ------------------------------------------------------------------ Wolgarm curse

    private void curse(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        boolean bound = CurseService.isCursed(p.getUUID());
        Boolean before = cursed.put(p.getUUID(), bound);
        if (CurseService.isCurseActive(p.getUUID()) && !p.isCreative()) SoulService.observe(p, SoulObservation.CURSE_DRAIN);
        // only someone who has already broken a curse notices a new one before it wakes up
        if (bound && Boolean.FALSE.equals(before) && s.has(SoulModel.Mark.BOND_BROKEN)) {
            if (s.observed().contains(SoulObservation.CURSE_KNOWN.name())) p.displayClientMessage(net.minecraft.network.chat.Component.literal(SoulObservation.CURSE_KNOWN.message), false);
            else SoulService.observe(p, SoulObservation.CURSE_KNOWN);
        }
        if (!bound && Boolean.TRUE.equals(before)) {
            SoulService.record(p, p.getUUID(), SoulModel.Nature.PERSON, OdLagnaRecord.Kind.BOND_SEVERED, null);
            SoulService.mark(p, SoulModel.Mark.BOND_BROKEN);
            SoulService.observe(p, SoulObservation.BOND_SEVERED);
        }
    }

    // ------------------------------------------------------------------ relics and objects

    private void relics(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        String held = itemPath(p.getMainHandItem()), other = itemPath(p.getOffhandItem());
        if (held.startsWith("witch_gospel_") || other.startsWith("witch_gospel_")) {
            s.add(SoulModel.Alteration.WHISPER, 12);
            if (s.intensity(SoulModel.Alteration.WHISPER) >= SoulModel.STRONG) SoulService.observe(p, SoulObservation.GOSPEL_WHISPER);
        }
    }

    /** Echidna's pendant and a protection crystal carried on you soothe the soul. */
    static boolean soothed(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            String id = itemPath(inv.getItem(i));
            if (id.equals("garden_pendant") || id.equals("protection_crystal")) return true;
        }
        return false;
    }

    private static String itemPath(ItemStack stack) {
        if (stack.isEmpty()) return "";
        Identifier key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key != null && "mzcheckpoint".equals(key.getNamespace()) ? key.getPath() : "";
    }

    // ------------------------------------------------------------------ places

    private void places(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (level.dimension().equals(GardenService.DIM)) { SoulService.observe(p, SoulObservation.GARDEN_STIR); return; }
        BlockPos at = p.blockPosition();
        if (level.dimension() == Level.OVERWORLD) {
            BlockPos lectern = StructureService.lecternPos();
            if (exceptional && lectern != null && lectern.closerThan(at, 24.0)) stir(p, s, SoulObservation.SANCTUARY_STIR);
            if (CultService.siteNear(level, at, 20) != null) stir(p, s, SoulObservation.CULT_GROUND);
        }
        if (level.getBiome(at).is(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("mzcheckpoint", LifausTerrain.BIOME_ID))))
            stir(p, s, SoulObservation.MIST_STIR);
    }

    private static void stir(ServerPlayer p, SoulProfile s, SoulObservation o) {
        s.add(SoulModel.Alteration.PLACE_STIR, 8);
        SoulService.observe(p, o);
    }

    // ------------------------------------------------------------------ Return by Death: your own grave

    private void ownGrave(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (!exceptional) return;
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        CycleRecord now = b == null ? null : b.current(), dead = b == null ? null : b.previousDeath();
        if (now == null || dead == null || !dead.endDim.equals(MemoryKeys.cleanId(level.dimension().toString()))) return;
        if (Math.hypot(dead.endX - now.startX, dead.endZ - now.startZ) < 16.0) return;   // died next to the checkpoint: nothing to walk back to
        double dx = p.getX() - dead.endX, dy = p.getY() - dead.endY, dz = p.getZ() - dead.endZ;
        if (dx * dx + dy * dy + dz * dz > 36.0) return;
        Integer seen = echoCycle.put(p.getUUID(), now.id);
        if (seen != null && seen == now.id) return;
        s.add(SoulModel.Alteration.DEATH_ECHO, SoulModel.STRONG);
        SoulService.mark(p, SoulModel.Mark.OWN_GRAVE);
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
        level.playSound(null, p.getX(), p.getY(), p.getZ(), WitchSounds.HEARTBEAT, SoundSource.AMBIENT, 0.6F, 0.7F);
        SoulService.observe(p, SoulObservation.GRAVE_ECHO);
    }

    // ------------------------------------------------------------------ marks of past deaths warn you

    private void scars(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (!exceptional || p.isCreative()) return;
        long now = level.getServer().getTickCount();
        if (now < nextScar.getOrDefault(p.getUUID(), 0L)) return;
        SoulObservation o = null;
        if (s.has(SoulModel.Mark.DEVOURED) && !level.getEntitiesOfClass(Wolgarm.class, p.getBoundingBox().inflate(SCAR_RANGE), w -> w.isAlive()).isEmpty())
            o = SoulObservation.BEAST_MEMORY;
        else if (s.has(SoulModel.Mark.CULT_WOUND) && !level.getEntitiesOfClass(Cultist.class, p.getBoundingBox().inflate(SCAR_RANGE), Cultist::isAlive).isEmpty())
            o = SoulObservation.CULT_MEMORY;
        if (o == null) return;
        nextScar.put(p.getUUID(), now + SCAR_COOLDOWN);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), WitchSounds.HEARTBEAT, SoundSource.AMBIENT, 0.5F, 1.2F);
        if (s.observed().contains(o.name())) p.displayClientMessage(net.minecraft.network.chat.Component.literal(o.message), true);
        else SoulService.observe(p, o);
    }

    // ------------------------------------------------------------------ the Cult looks at him

    private void cultStare(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (!exceptional || p.isCreative()) return;
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b == null || b.scent() < 150) return;
        if (!level.getEntitiesOfClass(Cultist.class, p.getBoundingBox().inflate(10.0),
                c -> c.isAlive() && c.rank() == CultRules.Rank.LEADER && c.hasLineOfSight(p)).isEmpty())
            SoulService.observe(p, SoulObservation.LEADER_STARE);
    }
}
