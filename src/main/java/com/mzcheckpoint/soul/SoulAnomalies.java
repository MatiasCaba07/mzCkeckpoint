package com.mzcheckpoint.soul;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import com.mzcheckpoint.garden.GardenService;
import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.lifaus.LifausService;
import com.mzcheckpoint.map.MapTree;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.memory.MemoryKeys;
import com.mzcheckpoint.witch.WitchSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The anomalies that advance in steps: the Resonance Wedge (a resonance of recognition), the Great Tree (something deeper, in the records),
 * the White Whale's mist (records distorted, never erased) and the Witch of Envy, who knows and says nothing. None of them explains
 * anything, and the wedge and the tree are never connected to each other or to a name.
 */
final class SoulAnomalies {
    /** Time between two steps of the same anomaly, so a step is never followed by the next at once. */
    private static final long STEP_GAP = 20L * 60 * 5;
    private static final double TREE_RADIUS = 40.0, MIST_RADIUS = 96.0;

    private final Supplier<OdLagnaRecord> lagna;
    private final Map<String, Long> nextStep = new HashMap<>();

    SoulAnomalies(Supplier<OdLagnaRecord> lagna) { this.lagna = lagna; }

    void register() {
        SoulService.addSource(this::wedge);
        SoulService.addSource(this::tree);
        SoulService.addSource(this::mist);
        SoulService.addSource(this::envy);
    }

    void clear() { nextStep.clear(); }

    // ------------------------------------------------------------------ Resonance Wedge: recognition

    private void wedge(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (!isWedge(p.getMainHandItem()) && !isWedge(p.getOffhandItem())) return;
        if (!exceptional) { SoulService.observe(p, SoulObservation.WEDGE_PLAIN); return; }
        SoulObservation o;
        if (!seen(s, SoulObservation.WEDGE_1)) o = SoulObservation.WEDGE_1;
        else if (!seen(s, SoulObservation.WEDGE_2) && s.returns() >= 1) o = SoulObservation.WEDGE_2;
        else if (seen(s, SoulObservation.WEDGE_2) && !seen(s, SoulObservation.WEDGE_3) && SoulService.reading(p).stage() >= 2) o = SoulObservation.WEDGE_3;
        else return;
        if (!ready(p.getUUID(), "wedge", level)) return;
        SoulService.mark(p, SoulModel.Mark.WEDGE_RESONANCE);
        level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.1, p.getZ(), 12, 0.4, 0.4, 0.4, 0.02);
        sound(p, level, WitchSounds.HEARTBEAT, 0.8F, 1.4F);
        SoulService.observe(p, o);
        SoulCharacters.react(p, o);
    }

    private static boolean isWedge(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Identifier item = BuiltInRegistries.ITEM.getKey(stack.getItem()), model = stack.get(DataComponents.ITEM_MODEL);
        return wedgeId(item) || wedgeId(model);      // the finale hands out another base item wearing the wedge's model
    }

    private static boolean wedgeId(Identifier id) {
        return id != null && "mzcheckpoint".equals(id.getNamespace()) && id.getPath().startsWith("whale_wedge");
    }

    // ------------------------------------------------------------------ Great Tree: the records themselves

    /** The tree of the map world or of the Lifaus meadow; positions come from those systems. */
    private static boolean nearTree(ServerPlayer p, ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) return false;
        double x, z;
        if (RezeroMap.active()) { x = MapTree.AXIS_X + 0.5; z = MapTree.AXIS_Z + 0.5; }
        else {
            BlockPos c = LifausService.centre();
            if (c == null) return false;
            x = c.getX() + 0.5; z = c.getZ() + 0.5;
        }
        double dx = p.getX() - x, dz = p.getZ() - z;
        return dx * dx + dz * dz <= TREE_RADIUS * TREE_RADIUS;
    }

    private void tree(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (!exceptional || !nearTree(p, level)) return;
        SoulObservation o;
        if (!seen(s, SoulObservation.TREE_1)) o = SoulObservation.TREE_1;
        else if (!seen(s, SoulObservation.TREE_2) && s.returns() >= 1) o = SoulObservation.TREE_2;
        else if (seen(s, SoulObservation.TREE_2) && !seen(s, SoulObservation.TREE_3) && s.marks().size() >= 4) o = SoulObservation.TREE_3;
        else return;
        if (!ready(p.getUUID(), "tree", level)) return;
        SoulService.mark(p, SoulModel.Mark.TREE_ANOMALY);
        String dim = MemoryKeys.cleanId(level.dimension().toString());
        long now = level.getServer().overworld().getGameTime();
        // under the tree Od Lagna writes something it cannot close: no name, and it denies itself
        if (!lagna.get().hasNear(dim, p.getX(), p.getY(), p.getZ(), 16.0, OdLagnaRecord.Kind.ANOMALY))
            SoulService.record(p, p.getUUID(), SoulModel.Nature.SEALED, OdLagnaRecord.Kind.ANOMALY, OdLagnaRecord.Distortion.NAMELESS);
        lagna.get().distort(dim, p.getX(), p.getY(), p.getZ(), 16.0, OdLagnaRecord.Distortion.CONTRADICTED, now);
        level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 0.2, p.getZ(), 20, 1.5, 0.1, 1.5, 0.01);
        SoulService.observe(p, o);
        SoulCharacters.react(p, o);
    }

    // ------------------------------------------------------------------ White Whale: the mist

    private void mist(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (level.getEntitiesOfClass(LeviathanEntity.class, p.getBoundingBox().inflate(MIST_RADIUS), w -> w.isAlive() && !w.isClone()).isEmpty()) return;
        int changed = lagna.get().distort(MemoryKeys.cleanId(level.dimension().toString()), p.getX(), p.getY(), p.getZ(), MIST_RADIUS, null,
                level.getServer().overworld().getGameTime());
        if (changed == 0) return;
        SoulService.mark(p, SoulModel.Mark.MIST_TOUCHED);
        SoulService.observe(p, SoulObservation.MIST_RECORDS);
        SoulCharacters.react(p, SoulObservation.MIST_RECORDS);
    }

    // ------------------------------------------------------------------ the Witch of Envy: she knows, and only this much shows

    private void envy(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional) {
        if (!exceptional || level.dimension().equals(GardenService.DIM)) return;
        boolean first = seen(s, SoulObservation.WEDGE_1) || seen(s, SoulObservation.TREE_1);
        boolean second = seen(s, SoulObservation.WEDGE_2) || seen(s, SoulObservation.TREE_2);
        SoulObservation o;
        if (first && !seen(s, SoulObservation.ENVY_1)) o = SoulObservation.ENVY_1;
        else if (second && seen(s, SoulObservation.ENVY_1) && !seen(s, SoulObservation.ENVY_2)) o = SoulObservation.ENVY_2;
        else if (seen(s, SoulObservation.ENVY_2) && !seen(s, SoulObservation.ENVY_3) && SoulService.reading(p).choice() == 1) o = SoulObservation.ENVY_3;
        else return;
        // the first call only starts the wait: she never answers on the same instant
        String key = p.getUUID() + "envy";
        long now = level.getServer().getTickCount();
        Long due = nextStep.get(key);
        if (due == null) { nextStep.put(key, now + STEP_GAP); return; }
        if (now < due) return;
        nextStep.remove(key);
        sound(p, level, WitchSounds.SHADOW_HUSH, 0.6F, 1.0F);
        SoulService.observe(p, o);
    }

    private boolean ready(UUID player, String what, ServerLevel level) {
        String key = player + what;
        long now = level.getServer().getTickCount();
        if (now < nextStep.getOrDefault(key, 0L)) return false;
        nextStep.put(key, now + STEP_GAP);
        return true;
    }

    private static boolean seen(SoulProfile s, SoulObservation o) { return s.observed().contains(o.name()); }

    private static void sound(ServerPlayer p, ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.AMBIENT, volume, pitch);
    }
}
