package com.mzcheckpoint.events;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Dynamic world events (M4): rules and memory, pure (tested by WorldEventSim). Times are game ticks of the Overworld.
 *
 * The events are not a random timer: each one needs a reason (the player's Witch scent, the hour, the biome), leaves a
 * trace (the player's history, a calm zone) and respects a budget so the world is never saturated.
 *
 * CANON used: mabeasts perceive the Witch's scent and are drawn to whoever carries it; the village was protected by a crystal
 * barrier. ADAPTATIONS (not canon, documented in EVENTOS_M4.md): the omen howls, the watching rat, the stalking pack as
 * "the forest answers the scent", their cooldowns/budgets, night bias, and the calm that follows a slain pack leader.
 */
public final class WorldEventBook {
    public enum Kind {
        /** Distant Wolgarm howl and an answering one: a pack has caught the scent. Sound only. */
        OMEN_HOWL(18_000L),
        /** A Black-Winged Rat perches far away and watches. */
        WATCHER(36_000L),
        /** A small Wolgarm pack with a leader appears out of sight and follows the scent (never spawned on top of anyone). */
        STALKING_PACK(48_000L),
        /** A shadow silhouette runs across the field of view, far away, and vanishes. Only the player sees it. Scent level 3+. */
        SHADOW_CROSSING(30_000L),
        /** A silhouette stands very far away, turned toward the player, and vanishes if looked at. Scent level 3+. */
        DISTANT_SILHOUETTE(54_000L),
        /** A presence out of view that is gone the instant it is looked at. Scent level 4, at night, very rare. */
        VANISHING_PRESENCE(120_000L);
        public final long cooldown;
        Kind(long cooldown) { this.cooldown = cooldown; }
    }

    public static final long MIN_GAP = 7_200L;            // 6 min between any two events for one player
    public static final long BUDGET_WINDOW = 48_000L;     // two Minecraft days...
    public static final int BUDGET_MAX = 4;               // ...at most 4 events
    public static final long CALM_TICKS = 24_000L;        // one day of calm around a slain pack leader
    public static final double CALM_RADIUS = 160.0;
    public static final int MAX_CALMS = 16, MAX_HISTORY = 12;
    public static final long ESCALATION_MIN = 1_200L, ESCALATION_MAX = 2_400L;   // omen -> pack, 1 to 2 minutes later

    public record Entry(Kind kind, long at) {}
    public record Calm(int x, int z, long until, long setAt) {}
    public record Ctx(int scentLevel, boolean night, boolean forest, boolean hostileNear, boolean calm, float health) {}

    private final Map<UUID, List<Entry>> history = new HashMap<>();
    private final List<Calm> calms = new ArrayList<>();
    private boolean dirty;

    // ------------------------------------------------------------------ decisions

    public Kind decide(UUID player, Ctx c, long now, Random rng) {
        if (c.scentLevel() < 2 || c.hostileNear() || c.health() < 8.0F) return null;
        List<Entry> h = history.getOrDefault(player, List.of());
        long last = Long.MIN_VALUE / 4; int inWindow = 0;
        for (Entry e : h) { last = Math.max(last, e.at()); if (now - e.at() < BUDGET_WINDOW) inWindow++; }
        if (now - last < MIN_GAP || inWindow >= BUDGET_MAX) return null;
        double nightK = c.night() ? 2.0 : 1.0, lvK = c.scentLevel() >= 3 ? 1.6 : 1.0;
        if (!c.calm() && ready(h, Kind.OMEN_HOWL, now) && rng.nextDouble() < 0.008 * nightK * lvK) return Kind.OMEN_HOWL;
        if (c.forest() && ready(h, Kind.WATCHER, now) && rng.nextDouble() < 0.003 * lvK) return Kind.WATCHER;
        // apparitions of the Witch's shadow (not tied to the forest or to the calm: they are about the scent, not about the wolves)
        if (c.scentLevel() >= 3) {
            if (ready(h, Kind.SHADOW_CROSSING, now) && rng.nextDouble() < 0.004 * (c.night() ? 1.5 : 1.0)) return Kind.SHADOW_CROSSING;
            if (ready(h, Kind.DISTANT_SILHOUETTE, now) && rng.nextDouble() < 0.002 * (c.night() ? 1.5 : 1.0)) return Kind.DISTANT_SILHOUETTE;
        }
        if (c.scentLevel() >= 4 && c.night() && ready(h, Kind.VANISHING_PRESENCE, now) && rng.nextDouble() < 0.0015) return Kind.VANISHING_PRESENCE;
        return null;
    }

    /** After an omen, maybe the pack follows (only with a strong scent, in the forest, no calm, kind off cooldown, budget left). */
    public boolean escalates(UUID player, Ctx c, long now, Random rng) {
        if (c.scentLevel() < 3 || !c.forest() || c.calm() || c.hostileNear() || c.health() < 8.0F) return false;
        List<Entry> h = history.getOrDefault(player, List.of());
        if (!ready(h, Kind.STALKING_PACK, now)) return false;
        int inWindow = 0; for (Entry e : h) if (now - e.at() < BUDGET_WINDOW) inWindow++;
        return inWindow < BUDGET_MAX && rng.nextDouble() < 0.6;
    }

    private static boolean ready(List<Entry> h, Kind k, long now) {
        for (Entry e : h) if (e.kind() == k && now - e.at() < k.cooldown) return false;
        return true;
    }

    public void record(UUID player, Kind k, long now) {
        List<Entry> h = history.computeIfAbsent(player, x -> new ArrayList<>());
        h.add(new Entry(k, now));
        while (h.size() > MAX_HISTORY) h.remove(0);
        dirty = true;
    }

    public List<Entry> historyOf(UUID player) { return List.copyOf(history.getOrDefault(player, List.of())); }

    // ------------------------------------------------------------------ calm after a slain leader (persistent consequence)

    public void calm(int x, int z, long now) {
        calms.add(new Calm(x, z, now + CALM_TICKS, now));
        while (calms.size() > MAX_CALMS) calms.remove(0);
        dirty = true;
    }

    public boolean calmAt(double x, double z, long now) {
        for (Calm c : calms) if (now < c.until() && Math.hypot(x - c.x(), z - c.z()) <= CALM_RADIUS) return true;
        return false;
    }

    public int calmCount() { return calms.size(); }

    // ------------------------------------------------------------------ Return by Death

    /** Forget what happened for this player after the checkpoint, and the calms that were set after it (the leader lives again). Returns the number of things undone. */
    public int rewind(UUID player, long checkpointAt) {
        int n = 0;
        List<Entry> h = history.get(player);
        if (h != null) for (Iterator<Entry> it = h.iterator(); it.hasNext();) if (it.next().at() > checkpointAt) { it.remove(); n++; }
        for (Iterator<Calm> it = calms.iterator(); it.hasNext();) if (it.next().setAt() > checkpointAt) { it.remove(); n++; }
        if (n > 0) dirty = true;
        return n;
    }

    public void prune(long now) {
        boolean ch = calms.removeIf(c -> now >= c.until() + CALM_TICKS);
        for (List<Entry> h : history.values()) ch |= h.removeIf(e -> now - e.at() > 4 * BUDGET_WINDOW);
        ch |= history.values().removeIf(List::isEmpty);
        if (ch) dirty = true;
    }

    public void clear(UUID player) { if (history.remove(player) != null) dirty = true; }

    // ------------------------------------------------------------------ persistence ("ZWE1", tab-separated, unknown/corrupt lines ignored)

    public boolean dirty() { return dirty; }
    public void clean() { dirty = false; }

    public String write() {
        StringBuilder sb = new StringBuilder("ZWE1\n");
        for (Map.Entry<UUID, List<Entry>> e : history.entrySet())
            for (Entry x : e.getValue()) sb.append("h\t").append(e.getKey()).append('\t').append(x.kind().name()).append('\t').append(x.at()).append('\n');
        for (Calm c : calms) sb.append("c\t").append(c.x()).append('\t').append(c.z()).append('\t').append(c.until()).append('\t').append(c.setAt()).append('\n');
        return sb.toString();
    }

    public static WorldEventBook read(String text) {
        WorldEventBook b = new WorldEventBook();
        if (text == null || !text.startsWith("ZWE1")) return b;
        for (String line : text.split("\n")) {
            String[] f = line.split("\t");
            try {
                if (f.length == 4 && f[0].equals("h")) b.history.computeIfAbsent(UUID.fromString(f[1]), x -> new ArrayList<>()).add(new Entry(Kind.valueOf(f[2]), Long.parseLong(f[3])));
                else if (f.length == 5 && f[0].equals("c")) b.calms.add(new Calm(Integer.parseInt(f[1]), Integer.parseInt(f[2]), Long.parseLong(f[3]), Long.parseLong(f[4])));
            } catch (RuntimeException ignored) { /* corrupt line */ }
        }
        return b;
    }
}
