package com.mzcheckpoint.mabeast;

import java.util.Collection;
import java.util.UUID;

/**
 * Pure rules of the Wolgarm pack hunt (PACK_HUNT) and of the pack leader's three-state brain (no Minecraft imports; tested by PackSim).
 * Every number below is a configuration constant (the project has no config file yet; change them here).
 */
public final class PackLogic {
    private PackLogic() {}

    // ---- leader look
    public static final double LEADER_SCALE_BONUS = 0.45;        // minecraft:scale 1.0 -> 1.45 (hitbox and render)
    public static final double LEADER_HEALTH_BONUS = 0.35;       // +35% max health (never "just more health": the behaviour is what makes him dangerous)
    // ---- reinforcements
    public static final int REINFORCE_INTERVAL = 25 * 20;        // ticks between calls
    public static final int REINFORCE_BATCH = 2;                 // wolves per call
    public static final int MAX_REINFORCEMENTS = 8;              // alive extra wolves per hunt
    public static final int NEAR_CAP = MabeastRules.POP_WOLGARM + MAX_REINFORCEMENTS;   // Wolgarm allowed within POP_RADIUS of the player (natural cap + hunt)
    public static final int SPAWN_MIN = 18, SPAWN_MAX = 28, SPAWN_ATTEMPTS = 14, SPAWN_PLAYER_CLEARANCE = 14;
    public static final int ENGAGE_DISTANCE = 16;                // a pack member this close to the player, hunting him = real hostility
    public static final int HUNT_IDLE_END = 30 * 20;             // nobody of the pack has a target for this long: the hunt ends
    // ---- leader brain
    public enum LeaderState { OBSERVE, FLEE, DESPERATE }
    public static final double FLEE_TRIGGER = 10, FLEE_MIN = 25, FLEE_MAX = 30, SAFE_DISTANCE = 18, OBSERVE_MIN = 16, OBSERVE_MAX = 26;
    public static final int CORNER_NO_ROUTE = 4;                 // consecutive failed/stuck escape attempts
    public static final int CORNER_CLOSE_TICKS = 100;            // ticks fleeing with the player still inside FLEE_TRIGGER*0.6
    public static final double FURY_DAMAGE_BONUS = 0.5;          // desperate: damage x1.5
    // ---- retreat
    public static final int RETREAT_DISTANCE = 40, RETREAT_HIDDEN_TICKS = 3 * 20, RETREAT_MAX_TICKS = 5 * 60 * 20;
    public static final int LEADER_MISSING_TICKS = 30 * 20;      // members forget a pack whose leader is not around (unloaded / despawned)

    /** One decision of the leader. {@code noRoute} = consecutive failed escape attempts, {@code close} = ticks fleeing without gaining distance. */
    public static LeaderState next(LeaderState cur, double dist, int noRoute, int close, boolean routeToSafety) {
        switch (cur) {
            case OBSERVE: return dist < FLEE_TRIGGER ? LeaderState.FLEE : LeaderState.OBSERVE;
            case FLEE:
                if (cornered(dist, noRoute, close)) return LeaderState.DESPERATE;
                return dist >= SAFE_DISTANCE ? LeaderState.OBSERVE : LeaderState.FLEE;
            default:   // DESPERATE: only a real escape (safe distance AND a free route) calms him down again; being hit or healed changes nothing
                return dist >= SAFE_DISTANCE && routeToSafety ? LeaderState.OBSERVE : LeaderState.DESPERATE;
        }
    }

    public static boolean cornered(double dist, int noRoute, int close) {
        return noRoute >= CORNER_NO_ROUTE || (dist < FLEE_TRIGGER * 0.6 && close >= CORNER_CLOSE_TICKS);
    }

    // ---- pack membership
    public enum Election { JOIN, BECOME_LEADER, WAIT }
    /** A wolf with no pack: join a living leader nearby; else, with at least one other unassigned wolf near, the lowest UUID becomes leader (exactly one candidate per group). */
    public static Election elect(UUID self, boolean leaderNearby, Collection<UUID> otherUnassigned) {
        if (leaderNearby) return Election.JOIN;
        if (otherUnassigned.isEmpty()) return Election.WAIT;
        for (UUID o : otherUnassigned) if (o.compareTo(self) < 0) return Election.WAIT;
        return Election.BECOME_LEADER;
    }
    /** Two leaders close together (chunk reload, Return by Death recreation): the one with the higher UUID abdicates. */
    public static boolean mustAbdicate(UUID self, Collection<UUID> otherLeadersNearby) {
        for (UUID o : otherLeadersNearby) if (o.compareTo(self) < 0) return true;
        return false;
    }

    // ---- reinforcements
    public static boolean reinforceDue(int ticksSinceLast, int aliveReinforcements, int wolgarmNearPlayer) {
        return ticksSinceLast >= REINFORCE_INTERVAL && aliveReinforcements < MAX_REINFORCEMENTS && wolgarmNearPlayer < NEAR_CAP;
    }
    /** How many to spawn in this call (respects both caps). */
    public static int reinforceCount(int aliveReinforcements, int wolgarmNearPlayer) {
        return Math.max(0, Math.min(REINFORCE_BATCH, Math.min(MAX_REINFORCEMENTS - aliveReinforcements, NEAR_CAP - wolgarmNearPlayer)));
    }

    // ---- retreat
    /** Controlled despawn of a fleeing wolf: far enough, and unseen for a while (never while a player can see it). */
    public static boolean mayDespawn(double nearestPlayerDist, boolean seenByAnyPlayer, int hiddenTicks) {
        return nearestPlayerDist >= RETREAT_DISTANCE && !seenByAnyPlayer && hiddenTicks >= RETREAT_HIDDEN_TICKS;
    }
}
