package com.mzcheckpoint.soul;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * What Od Lagna holds in this world (pure Java, server side) and which player is the protagonist.
 *
 * What it knows and what it does not:
 *  - it records the departures and events of this world, some clearly and some {@code blurred} (a Witch Factor, or records disturbed by one);
 *  - it never records the protagonist, ordinary mabeasts, spirits or bodiless souls;
 *  - it is part of the world, so Return by Death takes back everything after the checkpoint ({@link #rewind}); only the returner remembers.
 * Bounded: the oldest entries fall off.
 */
public final class OdLagnaRecord {
    public static final int MAX_ENTRIES = 500;

    public enum Kind { DEPARTURE, FACTOR_RELEASE, BEAST_FALL, BOND_SEVERED }

    public record Entry(long gameTime, UUID soul, SoulModel.Nature nature, Kind kind, boolean blurred, String dim, int x, int y, int z) {
        double distanceSq(String d, double px, double py, double pz) {
            if (!dim.equals(d)) return Double.MAX_VALUE;
            double dx = x - px, dy = y - py, dz = z - pz;
            return dx * dx + dy * dy + dz * dz;
        }
    }

    private final ArrayDeque<Entry> entries = new ArrayDeque<>();
    private UUID protagonist;
    private boolean dirty;

    public UUID protagonist() { return protagonist; }

    public void setProtagonist(UUID id) { protagonist = id; dirty = true; }

    public void receive(Entry e) {
        entries.addLast(e);
        while (entries.size() > MAX_ENTRIES) entries.pollFirst();
        dirty = true;
    }

    /** A disturbance (a factor set loose) blurs what was recorded around it. */
    public void blur(String dim, int x, int y, int z, int radius) {
        List<Entry> copy = new ArrayList<>(entries);
        entries.clear();
        for (Entry e : copy) {
            boolean hit = !e.blurred() && e.distanceSq(dim, x, y, z) <= (double) radius * radius;
            if (hit) dirty = true;
            entries.addLast(hit ? new Entry(e.gameTime(), e.soul(), e.nature(), e.kind(), true, e.dim(), e.x(), e.y(), e.z()) : e);
        }
    }

    /** @return how many entries were undone. */
    public int rewind(long checkpointGameTime) {
        int before = entries.size();
        if (entries.removeIf(e -> e.gameTime() > checkpointGameTime)) dirty = true;
        return before - entries.size();
    }

    /** The newest departure within {@code radius} blocks, or null. */
    public Entry departureNear(String dim, double x, double y, double z, double radius) {
        Entry found = null;
        for (Entry e : entries) if (e.kind() != Kind.BOND_SEVERED && e.distanceSq(dim, x, y, z) <= radius * radius) found = e;
        return found;
    }

    public List<Entry> entries() { return Collections.unmodifiableList(new ArrayList<>(entries)); }
    public int size() { return entries.size(); }
    public int blurredCount() { int n = 0; for (Entry e : entries) if (e.blurred()) n++; return n; }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    public String write() {
        StringBuilder sb = new StringBuilder();
        if (protagonist != null) sb.append("p ").append(protagonist).append('\n');
        for (Entry e : entries)
            sb.append("e ").append(e.gameTime()).append(' ').append(e.soul()).append(' ').append(e.nature().name()).append(' ').append(e.kind().name())
              .append(' ').append(e.blurred() ? 1 : 0).append(' ').append(e.dim()).append(' ').append(e.x()).append(' ').append(e.y()).append(' ').append(e.z()).append('\n');
        return sb.toString();
    }

    public static OdLagnaRecord read(String text) {
        OdLagnaRecord r = new OdLagnaRecord();
        for (String line : text.split("\n")) {
            String[] f = line.trim().split(" ");
            try {
                if (f.length == 2 && f[0].equals("p")) r.protagonist = UUID.fromString(f[1]);
                else if (f.length == 10 && f[0].equals("e"))
                    r.entries.addLast(new Entry(Long.parseLong(f[1]), UUID.fromString(f[2]), SoulModel.Nature.valueOf(f[3]), Kind.valueOf(f[4]),
                            f[5].equals("1"), f[6], Integer.parseInt(f[7]), Integer.parseInt(f[8]), Integer.parseInt(f[9])));
            } catch (IllegalArgumentException ignored) { }
        }
        while (r.entries.size() > MAX_ENTRIES) r.entries.pollFirst();
        return r;
    }
}
