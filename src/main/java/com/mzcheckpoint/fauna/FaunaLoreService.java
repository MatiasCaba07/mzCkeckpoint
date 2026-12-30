package com.mzcheckpoint.fauna;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mzcheckpoint.encyclopedia.Encyclopedia;
import com.mzcheckpoint.encyclopedia.FaunaLore;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Real discoveries for the fauna sheets of the Encyclopedia. Once a second, for each player, the fauna within {@link #RANGE} blocks that the player can SEE is counted
 * (watch time, kinds of behaviour seen); the other discoveries come from events in the entity (feeding by hand, a bond, an egg, the fox marking Mabeasts).
 * Only server-side, only over nearby fauna; the watch counters are in memory (lost on disconnect/restart, the unlocked tabs are not: they live in the player's attachment).
 * Tabs: encounter (bestiary entry), observe (12 s watched), behavior (3 different activities seen), feeding (saw it graze or fed it), habitat (45 s watched), special (per species, see {@link #special}).
 */
public final class FaunaLoreService {
    private FaunaLoreService() { }
    static final double RANGE = 20.0;
    static final int OBSERVE_SECS = 12, HABITAT_SECS = 45, BEHAVIOUR_KINDS = 3;

    private static final class Watch { int secs; int seen; }          // seen = bit set of activities
    private static final Map<UUID, Map<Species, Watch>> WATCH = new HashMap<>();

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTickCount() % 20 != 11) return;
            for (ServerPlayer p : s.getPlayerList().getPlayers()) { try { scan(p); } catch (RuntimeException e) { System.out.println("[mzcheckpoint] fauna/lore: " + e); } }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, srv) -> WATCH.remove(h.getPlayer().getUUID()));
    }

    /** Unlocks one aspect of a species for a player (also the first encounter, so a tab never appears before its entry). */
    public static void unlock(ServerPlayer p, Species sp, int tab) {
        Encyclopedia.discover(p, FaunaLore.key(sp.id, 0));
        if (tab > 0) Encyclopedia.discover(p, FaunaLore.key(sp.id, tab));
    }

    private static int activity(FaunaEntity f) {
        if (f.mode() == FaunaEntity.M_IDLE) return f.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4 ? 0 : 1;   // 0 = moving, 1 = standing
        return 1 + f.mode();                                                                                          // graze 2, rest 3, alert 4, sit 5
    }

    private static void scan(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return;
        List<FaunaEntity> near = p.level().getEntitiesOfClass(FaunaEntity.class, p.getBoundingBox().inflate(RANGE), f -> f.isAlive() && p.hasLineOfSight(f));
        if (near.isEmpty()) return;
        Map<Species, Watch> mine = WATCH.computeIfAbsent(p.getUUID(), k -> new EnumMap<>(Species.class));
        Map<Species, Integer> count = new EnumMap<>(Species.class);
        for (FaunaEntity f : near) count.merge(f.species, 1, Integer::sum);
        var st = Encyclopedia.state(p);
        for (Map.Entry<Species, Integer> en : count.entrySet()) {
            Species sp = en.getKey();
            Encyclopedia.discover(p, FaunaLore.key(sp.id, 0));
            boolean done = true; for (int i = 1; i < FaunaLore.ASPECTS.length; i++) done &= st.has(FaunaLore.key(sp.id, i));
            if (done) continue;
            Watch w = mine.computeIfAbsent(sp, k -> new Watch());
            w.secs++;
            FaunaEntity best = null;
            for (FaunaEntity f : near) if (f.species == sp) { w.seen |= 1 << activity(f); if (best == null || f.distanceToSqr(p) < best.distanceToSqr(p)) best = f; }
            if (w.secs >= OBSERVE_SECS) unlock(p, sp, 1);
            if (Integer.bitCount(w.seen) >= BEHAVIOUR_KINDS) unlock(p, sp, 2);
            if ((w.seen & (1 << 2)) != 0) unlock(p, sp, 3);                          // saw it graze/forage
            if (w.secs >= HABITAT_SECS) unlock(p, sp, 4);
            if (special(sp, best, en.getValue(), p)) unlock(p, sp, 5);
        }
    }

    /** Species-specific discovery that can be made just by watching. (The others come from events: partridge egg, bonded fox marking Mabeasts, a bonded dragon.) */
    private static boolean special(Species sp, FaunaEntity f, int visible, ServerPlayer p) {
        return switch (sp) {
            case FOREST_DEER -> visible >= 3;                                                          // the herd, together
            case MOSS_HARE -> f != null && f.fear > 0 && f.getDeltaMovement().horizontalDistanceSqr() > 0.005;   // seen fleeing, scared
            case GLINT_FROG -> f != null && FaunaRules.isNight(p.level().getDayTime());                // its glow, at night
            default -> false;
        };
    }

    /** Event hook: everyone within 16 blocks who can see the animal discovers that aspect (used for an egg laid, the fox marking). */
    static void witnessed(FaunaEntity f, Species sp, int tab) {
        if (!(f.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        for (ServerPlayer p : sl.players()) if (p.distanceToSqr(f) < 16 * 16 && p.hasLineOfSight(f)) unlock(p, sp, tab);
    }
}
