package com.mzcheckpoint.soul;

import java.util.ArrayDeque;
import java.util.UUID;

/**
 * What Od Lagna holds in this world (pure Java, server side): the souls of relevant beings that have returned to it, and which player is the
 * protagonist. It is part of the world, so Return by Death takes back what happened after the checkpoint ({@link #rewind}); only the
 * returner's own soul remembers. Bounded: the oldest entries fall off.
 */
public final class OdLagnaRecord {
    public static final int MAX_ENTRIES = 500;

    public record Entry(long gameTime, UUID soul, SoulModel.Nature nature) {}

    private final ArrayDeque<Entry> entries = new ArrayDeque<>();
    private UUID protagonist;
    private boolean dirty;

    public UUID protagonist() { return protagonist; }

    public void setProtagonist(UUID id) { protagonist = id; dirty = true; }

    public void receive(long gameTime, UUID soul, SoulModel.Nature nature) {
        entries.addLast(new Entry(gameTime, soul, nature));
        while (entries.size() > MAX_ENTRIES) entries.pollFirst();
        dirty = true;
    }

    /** @return how many entries were undone. */
    public int rewind(long checkpointGameTime) {
        int before = entries.size();
        if (entries.removeIf(e -> e.gameTime() > checkpointGameTime)) dirty = true;
        return before - entries.size();
    }

    public int size() { return entries.size(); }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    public String write() {
        StringBuilder sb = new StringBuilder();
        if (protagonist != null) sb.append("p ").append(protagonist).append('\n');
        for (Entry e : entries) sb.append("s ").append(e.gameTime()).append(' ').append(e.soul()).append(' ').append(e.nature().name()).append('\n');
        return sb.toString();
    }

    public static OdLagnaRecord read(String text) {
        OdLagnaRecord r = new OdLagnaRecord();
        for (String line : text.split("\n")) {
            String[] f = line.trim().split(" ");
            try {
                if (f.length == 2 && f[0].equals("p")) r.protagonist = UUID.fromString(f[1]);
                else if (f.length == 4 && f[0].equals("s"))
                    r.entries.addLast(new Entry(Long.parseLong(f[1]), UUID.fromString(f[2]), SoulModel.Nature.valueOf(f[3])));
            } catch (IllegalArgumentException ignored) { }
        }
        while (r.entries.size() > MAX_ENTRIES) r.entries.pollFirst();
        return r;
    }
}
