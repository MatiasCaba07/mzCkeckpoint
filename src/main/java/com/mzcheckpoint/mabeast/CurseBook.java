package com.mzcheckpoint.mabeast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Wolgarm's curse (M3). Pure logic, no Minecraft classes, tested offline (tools/.../mabeast/CurseSim.java).
 *
 * CANON (sources in MABEASTS_M3.md):
 *  - a Wolgarm curses a person by contact (its bite) and later feeds on that person's mana through the curse;
 *  - the curse activates when the Wolgarm replenishes its mana, about half a day after the curse was laid;
 *  - the drain kills (Subaru died of it in his sleep);
 *  - several curses become "interwoven in a tight mess" that cannot be undone: the only way is to kill the Wolgarms
 *    that cast them (killing the caster breaks its curse);
 *  - Return by Death goes back to before the bite: a curse laid after the checkpoint does not exist any more.
 * ADAPTATION (Minecraft): "half a day" = {@link #ACTIVATION_TICKS} game ticks (half a Minecraft day); one curse per
 * caster and player; the drain is periodic magic damage (see CurseService); a caster that has not been seen for
 * {@link #LOST_CASTER_TICKS} while its curse is active is treated as gone so a lost/unloaded wolf can never leave an
 * unbreakable curse (not canon; avoids a soft-lock). Beatrice's dispel does not exist (no NPCs in this module).
 *
 * Time is the overworld game time (monotonic, saved with the world).
 */
public final class CurseBook {
    public static final long ACTIVATION_TICKS = 12_000L;
    public static final long LOST_CASTER_TICKS = 72_000L;      // 3 Minecraft days
    public static final int MAX_PER_PLAYER = 8;

    /** One curse. {@code brokenAt} = game time its caster died, or -1 (still bound). */
    public static final class Curse {
        public final UUID player, caster;
        public final long appliedAt;
        long brokenAt = -1, casterSeenAt;

        Curse(UUID player, UUID caster, long appliedAt, long brokenAt, long casterSeenAt) {
            this.player = player; this.caster = caster; this.appliedAt = appliedAt;
            this.brokenAt = brokenAt; this.casterSeenAt = casterSeenAt;
        }

        public boolean bound() { return brokenAt < 0; }
        public boolean active(long now) { return bound() && now - appliedAt >= ACTIVATION_TICKS; }
        public long brokenAt() { return brokenAt; }
        public long casterSeenAt() { return casterSeenAt; }
    }

    private final List<Curse> curses = new ArrayList<>();
    private boolean dirty;

    public boolean dirty() { return dirty; }
    public void clean() { dirty = false; }
    public List<Curse> all() { return Collections.unmodifiableList(curses); }

    /** A bite. Returns true if a NEW curse was laid (one per caster and player, at most {@link #MAX_PER_PLAYER}). */
    public boolean bite(UUID player, UUID caster, long now) {
        int count = 0;
        for (Curse c : curses) {
            if (!c.player.equals(player) || !c.bound()) continue;
            if (c.caster.equals(caster)) { c.casterSeenAt = now; return false; }
            count++;
        }
        if (count >= MAX_PER_PLAYER) return false;
        curses.add(new Curse(player, caster, now, -1, now));
        dirty = true;
        return true;
    }

    /** The caster died: every curse it cast is broken (kept as broken so Return by Death can bring it back). */
    public int casterDied(UUID caster, long now) {
        int n = 0;
        for (Curse c : curses) if (c.bound() && c.caster.equals(caster)) { c.brokenAt = now; n++; }
        if (n > 0) dirty = true;
        return n;
    }

    /** The caster is alive and loaded (called now and then). */
    public void casterSeen(UUID caster, long now) {
        for (Curse c : curses) if (c.bound() && c.caster.equals(caster)) c.casterSeenAt = now;
    }

    /** Active curses of a player (bound, activated, caster not lost). Lost ones are broken here. */
    public List<Curse> activeFor(UUID player, long now) {
        List<Curse> out = new ArrayList<>();
        for (Curse c : curses) {
            if (!c.player.equals(player) || !c.active(now)) continue;
            if (now - c.casterSeenAt >= LOST_CASTER_TICKS) { c.brokenAt = now; dirty = true; continue; }
            out.add(c);
        }
        return out;
    }

    public List<Curse> boundFor(UUID player) {
        List<Curse> out = new ArrayList<>();
        for (Curse c : curses) if (c.player.equals(player) && c.bound()) out.add(c);
        return out;
    }

    /** Does this Wolgarm hold a curse on anybody? (Casters are kept: the player must be able to find and kill them.) */
    public boolean isCaster(UUID caster) {
        for (Curse c : curses) if (c.bound() && c.caster.equals(caster)) return true;
        return false;
    }

    /**
     * Return by Death of {@code player} to a checkpoint taken at game time {@code checkpointAt}: curses laid after it
     * never happened; curses broken after it are bound again (their caster is back, the Rewind recreates it).
     * Returns {removed, restored}.
     */
    public int[] rewind(UUID player, long checkpointAt, long now) {
        int removed = 0, restored = 0;
        for (int i = curses.size() - 1; i >= 0; i--) {
            Curse c = curses.get(i);
            if (!c.player.equals(player)) continue;
            if (c.appliedAt > checkpointAt) { curses.remove(i); removed++; continue; }
            if (c.brokenAt > checkpointAt) { c.brokenAt = -1; c.casterSeenAt = now; restored++; }
        }
        if (removed + restored > 0) dirty = true;
        return new int[] {removed, restored};
    }

    /** Drops broken curses older than {@code keep} ticks (nothing can bring them back after that long). */
    /** Removes only that player's curses applied after {@code at}; older ones and their casters are left as they are. */
    public void forgetSince(UUID player, long at) {
        if (curses.removeIf(c -> c.player.equals(player) && c.appliedAt > at)) dirty = true;
    }

    public void prune(long now, long keep) {
        if (curses.removeIf(c -> !c.bound() && now - c.brokenAt > keep)) dirty = true;
    }

    public int clear(UUID player) {
        int before = curses.size();
        curses.removeIf(c -> c.player.equals(player));
        int n = before - curses.size();
        if (n > 0) dirty = true;
        return n;
    }

    // ------------------------------------------------------------------ save format "ZWC1": one curse per line

    public String write() {
        StringBuilder sb = new StringBuilder("ZWC1\n");
        for (Curse c : curses)
            sb.append(c.player).append('\t').append(c.caster).append('\t').append(c.appliedAt).append('\t')
              .append(c.brokenAt).append('\t').append(c.casterSeenAt).append('\n');
        return sb.toString();
    }

    /** Never throws: unreadable lines are skipped. */
    public static CurseBook read(String text) {
        CurseBook b = new CurseBook();
        if (text == null) return b;
        String[] lines = text.split("\n");
        if (lines.length == 0 || !lines[0].trim().equals("ZWC1")) return b;
        Map<String, Boolean> seen = new HashMap<>();
        for (int i = 1; i < lines.length; i++) {
            String[] f = lines[i].trim().split("\t");
            if (f.length < 5) continue;
            try {
                Curse c = new Curse(UUID.fromString(f[0]), UUID.fromString(f[1]), Long.parseLong(f[2]), Long.parseLong(f[3]), Long.parseLong(f[4]));
                if (seen.put(f[0] + f[1] + f[2], true) == null) b.curses.add(c);
            } catch (RuntimeException ignored) { }
        }
        return b;
    }
}
