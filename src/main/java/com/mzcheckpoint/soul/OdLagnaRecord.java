package com.mzcheckpoint.soul;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What Od Lagna holds in this world (pure Java, server side) and which player is the protagonist.
 *
 * What it knows and what it does not:
 *  - it records the departures and events of this world;
 *  - it never records the protagonist, ordinary mabeasts, spirits or bodiless souls;
 *  - a record can be DISTORTED (the White Whale's mist, a Witch Factor set loose, the Great Tree) but is never erased by it: the original data
 *    stays and only what can be read from it changes;
 *  - it is part of the world, so Return by Death takes back everything after the checkpoint ({@link #rewind}), entries and distortions alike.
 * Bounded: the oldest entries fall off.
 */
public final class OdLagnaRecord {
    public static final int MAX_ENTRIES = 500;

    public enum Kind { DEPARTURE, FACTOR_RELEASE, BEAST_FALL, BOND_SEVERED, ANOMALY }

    /** BLURRED: unclear. FRAGMENTED: the place no longer matches. NAMELESS: whose it was is missing. CONTRADICTED: it denies itself. */
    public enum Distortion { BLURRED, FRAGMENTED, NAMELESS, CONTRADICTED }

    public static final class Entry {
        private final long gameTime;
        private final UUID soul;
        private final SoulModel.Nature nature;
        private final Kind kind;
        private final String dim;
        private final int x, y, z;
        /** When each distortion happened (game time), 0 = not distorted that way. */
        private final long[] since = new long[Distortion.values().length];

        public Entry(long gameTime, UUID soul, SoulModel.Nature nature, Kind kind, String dim, int x, int y, int z) {
            this.gameTime = gameTime; this.soul = soul; this.nature = nature; this.kind = kind; this.dim = dim; this.x = x; this.y = y; this.z = z;
        }

        public Kind kind() { return kind; }
        public SoulModel.Nature nature() { return nature; }
        public boolean has(Distortion d) { return since[d.ordinal()] > 0; }
        public boolean distorted() { for (long t : since) if (t > 0) return true; return false; }
        /** Whose record it is, or null when Od Lagna no longer says. */
        public UUID identity() { return has(Distortion.NAMELESS) ? null : soul; }

        public boolean distort(Distortion d, long now) {
            if (has(d)) return false;
            since[d.ordinal()] = Math.max(1, now);
            return true;
        }

        private int offset(int salt) { return has(Distortion.FRAGMENTED) ? Math.floorMod(soul.hashCode() * 31 + salt, 9) - 4 : 0; }
        public int x() { return x + offset(1); }
        public int y() { return y; }
        public int z() { return z + offset(2); }

        boolean within(String d, double px, double py, double pz, double radius) {
            if (!dim.equals(d)) return false;
            double dx = x() - px, dy = y - py, dz = z() - pz;
            return dx * dx + dy * dy + dz * dz <= radius * radius;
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

    /** Distorts every record around a place. {@code d == null}: each record gets one of the four, always the same for the same record. */
    public int distort(String dim, double x, double y, double z, double radius, Distortion d, long now) {
        int changed = 0;
        for (Entry e : entries) {
            if (!e.within(dim, x, y, z, radius)) continue;
            Distortion which = d != null ? d : Distortion.values()[Math.floorMod(e.soul.hashCode() ^ Long.hashCode(e.gameTime), Distortion.values().length)];
            if (e.distort(which, now)) changed++;
        }
        if (changed > 0) dirty = true;
        return changed;
    }

    /** Return by Death: entries and distortions after the checkpoint never happened. @return how many entries were undone. */
    public int rewind(long checkpointGameTime) {
        int before = entries.size();
        if (entries.removeIf(e -> e.gameTime > checkpointGameTime)) dirty = true;
        for (Entry e : entries)
            for (int i = 0; i < e.since.length; i++)
                if (e.since[i] > checkpointGameTime) { e.since[i] = 0; dirty = true; }
        return before - entries.size();
    }

    /** The newest record (other than a severed bond) within {@code radius} blocks, or null. */
    public Entry traceNear(String dim, double x, double y, double z, double radius) {
        Entry found = null;
        for (Entry e : entries) if (e.kind != Kind.BOND_SEVERED && e.within(dim, x, y, z, radius)) found = e;
        return found;
    }

    public boolean hasNear(String dim, double x, double y, double z, double radius, Kind kind) {
        for (Entry e : entries) if (e.kind == kind && e.within(dim, x, y, z, radius)) return true;
        return false;
    }

    public List<Entry> entries() { return new ArrayList<>(entries); }
    public int size() { return entries.size(); }
    public int distortedCount() { int n = 0; for (Entry e : entries) if (e.distorted()) n++; return n; }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    public String write() {
        StringBuilder sb = new StringBuilder();
        if (protagonist != null) sb.append("p ").append(protagonist).append('\n');
        for (Entry e : entries) {
            sb.append("r ").append(e.gameTime).append(' ').append(e.soul).append(' ').append(e.nature.name()).append(' ').append(e.kind.name())
              .append(' ').append(e.dim).append(' ').append(e.x).append(' ').append(e.y).append(' ').append(e.z);
            for (long t : e.since) sb.append(' ').append(t);
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Reads the current lines ("r") and the ones written by the previous version ("e", with a single blurred flag). */
    public static OdLagnaRecord read(String text) {
        OdLagnaRecord r = new OdLagnaRecord();
        for (String line : text.split("\n")) {
            String[] f = line.trim().split(" ");
            try {
                if (f.length == 2 && f[0].equals("p")) r.protagonist = UUID.fromString(f[1]);
                else if (f.length == 13 && f[0].equals("r")) {
                    Entry e = new Entry(Long.parseLong(f[1]), UUID.fromString(f[2]), SoulModel.Nature.valueOf(f[3]), Kind.valueOf(f[4]), f[5],
                            Integer.parseInt(f[6]), Integer.parseInt(f[7]), Integer.parseInt(f[8]));
                    for (int i = 0; i < e.since.length; i++) e.since[i] = Long.parseLong(f[9 + i]);
                    r.entries.addLast(e);
                } else if (f.length == 10 && f[0].equals("e")) {
                    Entry e = new Entry(Long.parseLong(f[1]), UUID.fromString(f[2]), SoulModel.Nature.valueOf(f[3]), Kind.valueOf(f[4]), f[6],
                            Integer.parseInt(f[7]), Integer.parseInt(f[8]), Integer.parseInt(f[9]));
                    if (f[5].equals("1")) e.distort(Distortion.BLURRED, e.gameTime);
                    r.entries.addLast(e);
                }
            } catch (IllegalArgumentException ignored) { }
        }
        while (r.entries.size() > MAX_ENTRIES) r.entries.pollFirst();
        return r;
    }
}
